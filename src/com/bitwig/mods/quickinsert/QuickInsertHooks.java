package com.bitwig.mods.quickinsert;

import java.util.List;

import bitwig.obf.CjY; // receivers of one MIDI input port
import bitwig.obf.FV2; // computer-keyboard MIDI output
import bitwig.obf.HDm; // MIDI message
import bitwig.obf.UlV; // short MIDI message with packed bytes
import bitwig.obf.aBW; // project window
import bitwig.obf.aCp; // a main application window
import bitwig.obf.dRp; // shortcut matcher
import bitwig.obf.dpN; // GUI event dispatcher
import bitwig.obf.duG; // widget associated with a native window
import bitwig.obf.eoO; // key definition
import bitwig.obf.eoR; // key press as received by shortcut matcher
import bitwig.obf.eoU; // key definitions by code
import bitwig.obf.jsd; // device
import com.bitwig.flt.app.CHR; // application and focused widget
import com.bitwig.win32_windowing_system.Win32TopLevelWindowHandle;
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;

/** The mod's five hook bridges. Host input is never edited by the MIDI bridges. */
public final class QuickInsertHooks {
    private QuickInsertHooks() {}

    public static void midiIn(@This CjY port, @Arg(0) HDm message) {
        if (message instanceof UlV shortMessage) {
            int bytes = shortMessage.cfM; // packed MIDI bytes
            received(port, bytes & 0xF, bytes & 0xF0, (bytes >>> 8) & 0x7F, (bytes >>> 16) & 0x7F);
        }
    }

    public static void keyboardIn(@This FV2 engine, @Arg(0) int port, @Arg(1) int pitch,
                                  @Arg(2) float velocity) {
        if (pitch >= 0 && pitch < 128 && velocity > 0) received(engine, port, 0x90, pitch, 127);
    }

    private static void received(Object source, int stream, int status, int data, int velocity) {
        try {
            if ((status != 0x90 && status != 0xB0) || (status == 0x90 && velocity == 0)) return;
            MidiBindings.Learning session = MidiBindings.session();
            if (session == null && !MidiBindings.interestedInMidi(status, data)) return;
            onDisplay(() -> {
                boolean pressed = MidiBindings.pressed(source, stream, status, data, velocity);
                if (session != MidiBindings.session()) return; // cancelled, replaced, or already learned
                if (session != null) {
                    // A CC may first move below the threshold while the user is learning it.
                    MidiBindings.bind(session, status, data);
                } else if (pressed) {
                    int[] slots = MidiBindings.slotsFor(status, data);
                    if (slots.length != 0) fire(activeWindow(), slots);
                }
            });
        } catch (RuntimeException | LinkageError failure) {
            Slots.probe("Quick Insert: could not receive MIDI (" + failure + ")");
        }
    }

    public static void keyPress(@This Win32TopLevelWindowHandle window, @Arg(0) int modifiers,
                                @Arg(1) boolean capsLock, @Arg(2) int third, @Arg(3) int flag,
                                @Arg(4) int code, @Arg(5) int character, @Arg(6) boolean repeat,
                                @Arg(7) int eighth, @Arg(8) boolean ninth) {
        try {
            if (repeat || code <= 0 || (code >= 115 && code <= 123)) return; // modifier and lock block
            if (capsLock && Slots.keysStandAside()) return;
            eoO key = eoU.cfM(code); // Bitwig's physical key lookup
            if (key != null && key.MRY()) return; // modifier
            int keyCode = key == null ? code : key.cfM(); // canonical key code
            MidiBindings.Learning session = MidiBindings.session();
            if (session == null && !MidiBindings.interestedInKey(keyCode, modifiers)) return;
            onDisplay(() -> {
                if (session != MidiBindings.session()) return;
                if (session != null) {
                    MidiBindings.bindKey(session, keyCode, modifiers & 0xF, name(key, keyCode, character, modifiers));
                } else {
                    int[] slots = MidiBindings.slotsForKey(keyCode, modifiers);
                    if (slots.length != 0) fire(projectWindow(window), slots);
                }
            });
        } catch (RuntimeException | LinkageError failure) {
            Slots.probe("Quick Insert: could not read key (" + failure + ")");
        }
    }

    public static List<?> keyShortcut(@Return List<?> found, @This dRp shortcuts, @Arg(0) eoR press) {
        if (found == null || found.isEmpty() || press == null) return found;
        try {
            if (MidiBindings.session() != null || press.fJR()) return found; // auto-repeat
            if (press.lYc() && Slots.keysStandAside()) return found; // Caps Lock
            if (!(press.ODA() instanceof Win32TopLevelWindowHandle window)) return found; // native event handle
            eoO key = press.wGc(); // physical key assembled by the Win32 event handler
            if (key == null || key.MRY() || press.TMF() == null) return found; // modifier state
            int[] slots = MidiBindings.slotsForKey(key.cfM(), press.TMF().MIO); // code and modifier bits
            if (slots.length == 0) return found;
            aBW target = projectWindow(window);
            if (target == null || Slots.selectedTracks(target.mtS()).isEmpty()) return found;
            int limit = Slots.firesEveryBound() ? slots.length : 1;
            for (int i = 0; i < limit; i++) {
                if (Slots.slot(slots[i]).filled()) return List.of();
            }
        } catch (RuntimeException | AssertionError | LinkageError failure) {
            Slots.probe("Quick Insert: could not check shortcut (" + failure + ")");
        }
        return found;
    }

    private static String name(eoO key, int code, int character, int modifiers) {
        String label = key == null ? "" : key.IwV(); // localized key name
        if (label == null || label.isBlank()) {
            label = Character.isValidCodePoint(character) && !Character.isISOControl(character) && character > 0x20
                    ? Character.toString(character) : "#" + code;
        }
        StringBuilder result = new StringBuilder();
        if ((modifiers & 2) != 0) result.append("Ctrl+");
        if ((modifiers & 4) != 0) result.append("Alt+");
        if ((modifiers & 8) != 0) result.append("Win+");
        if ((modifiers & 1) != 0) result.append("Shift+");
        return result.append(label).toString();
    }

    public static void deviceSelected(@Arg(0) jsd next, @Arg(1) jsd previous) {
        onDisplay(() -> Slots.rememberDevice(next, previous));
    }

    static aBW activeWindow() {
        CHR app = CHR.Grk(); // main application
        if (app == null || !app.isEventDispatchThread()) return null;
        aBW focused = Slots.windowOf(app.zxZ()); // the app's focused project context widget
        if (focused != null) return focused;
        aCp active = app.E1b().LaE(); // the window manager's active main window
        if (active == null || active.ZTl()) return null; // disposed
        aBW project = Slots.windowOf(active.FAD()); // focused widget inside the main window
        return project == null ? Slots.windowOf(active) : project;
    }

    private static aBW projectWindow(Win32TopLevelWindowHandle window) {
        dpN display = dpN.TVZ(); // GUI event dispatcher
        if (window == null || display == null || !display.isEventDispatchThread()) return null;
        duG widget = display.cfM(window); // registered widget for this native handle
        if (widget == null || widget.ZTl()) return null; // disposed
        aBW project = Slots.windowOf(widget.FCz()); // current focus within the window
        return project == null ? Slots.windowOf(widget) : project;
    }

    private static void fire(aBW window, int[] slots) {
        if (window == null || window.ZTl()) { // disposed window
            Slots.error("Quick Insert: select a project window first");
            return;
        }
        int limit = Slots.firesEveryBound() ? slots.length : 1;
        for (int i = 0; i < limit; i++) {
            try {
                Slots.insertInto(window, slots[i]);
            } catch (RuntimeException | AssertionError failure) {
                Slots.error("Quick Insert: slot " + slots[i] + " failed (" + failure + ")");
            }
        }
    }

    static void onDisplay(Runnable action) {
        try {
            dpN display = dpN.TVZ(); // GUI event dispatcher
            if (display == null) {
                Slots.probe("Quick Insert: GUI dispatcher is unavailable");
                return;
            }
            Runnable guarded = () -> {
                try {
                    action.run();
                } catch (RuntimeException | AssertionError | LinkageError failure) {
                    Slots.error("Quick Insert: operation failed (" + failure + ")");
                }
            };
            if (display.isEventDispatchThread()) guarded.run();
            else display.asyncExec(guarded);
        } catch (RuntimeException | AssertionError | LinkageError failure) {
            Slots.probe("Quick Insert: could not schedule operation (" + failure + ")");
        }
    }
}
