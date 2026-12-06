package com.bitwig.mods.quickinsert;

import bitwig.obf.CjY; // the receivers of one MIDI input port
import bitwig.obf.FV2; // the connection to the audio engine's MIDI: the computer keyboard sends through it
import bitwig.obf.HDm; // a MIDI message
import bitwig.obf.UlV; // a short MIDI message: status and two data bytes, packed into one int
import bitwig.obf.dRp; // Bitwig's shortcuts: the tree a key press is matched against
import bitwig.obf.eoO; // one key of the keyboard: its code, and what it is called
import bitwig.obf.eoR; // a key press, as Bitwig's shortcut code receives it
import bitwig.obf.eoU; // Bitwig's table of keys: a code goes in, the key comes out
import bitwig.obf.aBW; // a project window
import com.bitwig.win32_windowing_system.Win32TopLevelWindowHandle; // the window every key event enters by
import com.bitwig.flt.widget.core.device.THR; // the device chain widget: told which device is selected
import bitwig.obf.jsd; // a device, as the chain widget names it
import bitwig.obf.dpN; // Bitwig's display: its thread, and everything that runs on it
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;

/**
 * Where a MIDI message becomes a slot.
 *
 * <p>The hook runs as a message reaches a MIDI input port's receivers, so a binding works on any
 * input: a track that is not armed, a controller a script already consumes, a device Bitwig has no
 * script for. It is an entry hook, so the message goes on into Bitwig untouched; only a message
 * that is bound to a slot is acted on, and nothing is swallowed. (The other mod that reads MIDI at
 * the same place, capture-midi, replaces the call itself; two mods replacing one call is refused by
 * the loader, and an entry hook composes with it.)
 *
 * <p>The message arrives on Bitwig's MIDI reader thread, and inserting a device is not something
 * that thread may do: {@link #trigger(int)} hands the insertion to the display thread, after the
 * MIDI read has finished.
 */
public final class QuickInsertHooks {
    private QuickInsertHooks() {
    }

    /** Every short message from a MIDI input port, as Bitwig's reader hands it to the port's receivers. */
    @Hook(target = CjY.class, method = "cfM(LHDm;)V", at = At.ENTRY, id = "midi-in")
    public static void midiIn(@This CjY port, @Arg(0) HDm message) {
        try {
            if (message instanceof UlV shortMessage) received(shortMessage.cfM); // the packed bytes
        } catch (Throwable ignored) {
            // A binding never stands in the way of the MIDI.
        }
    }

    /**
     * A key of the computer keyboard, on its way to the engine as a note. Bitwig turns the key into a
     * pitch itself, so what is bound here is that note: it follows the computer keyboard's octave,
     * and the same number from a MIDI keyboard plays the same slot.
     */
    @Hook(target = FV2.class, method = "cfM(IIF)V", at = At.ENTRY, id = "computer-keyboard-in")
    public static void keyboardIn(@This FV2 engine, @Arg(0) int port, @Arg(1) int pitch,
                                  @Arg(2) float velocity) {
        try {
            if (pitch >= 0 && pitch < 128 && velocity > 0) received(0x90 | pitch << 8 | 127 << 16);
        } catch (Throwable ignored) {
            // A binding never stands in the way of the keyboard.
        }
    }

    /**
     * A key press, where the window receives it: the one place every key of the computer keyboard
     * passes through, before Bitwig decides whether it is a shortcut, a note, or text.
     *
     * <p>Bitwig's shortcut classes are not on this path: a hook where its old shortcut code turned a
     * press into a shortcut ({@code dRg.cfM(eoR)}) logged nothing at all while the keyboard was in use,
     * because 6.1.7 routes a press through a different class. The window is below all of that, and it is
     * the same on every Bitwig version that ships this class, because the class is not obfuscated.
     *
     * <p>What is bound is the key itself — its code and the modifiers held with it — not the note the
     * computer keyboard would turn it into: no octave to follow, and Ctrl or Alt can be part of a
     * binding. Bitwig's own shortcut for a bound key is then cancelled by {@link #keyShortcut}, so the
     * key belongs to the slot alone.
     *
     * <p>Every press is written to the mod's log: it is the only way to see what a keyboard actually
     * delivers on a given system.
     */
    @Hook(target = Win32TopLevelWindowHandle.class, method = "handleKeyPressedEvent(IZIIIIZIZ)V",
          at = At.ENTRY, id = "key-press")
    public static void keyPress(@This Win32TopLevelWindowHandle window, @Arg(0) int modifiers,
                                @Arg(1) boolean capsLock, @Arg(2) int third, @Arg(3) int flag,
                                @Arg(4) int code, @Arg(5) int character, @Arg(6) boolean repeat,
                                @Arg(7) int eighth, @Arg(8) boolean ninth) {
        try {
            if (repeat) return; // a key that is held is one press
            int held = modifiers & 0xF; // Ctrl, Alt, Shift and the Windows key
            Slots.probe("KEYRAW: modifiers=" + modifiers + " a=" + capsLock + " c=" + third + " d=" + flag
                        + " code=" + code + " character=" + character + " repeat=" + repeat
                        + " h=" + eighth + " i=" + ninth);
            if (capsLock && Slots.keysStandAside()) {
                // Caps Lock turns the computer keyboard into a MIDI keyboard: the keys are for notes.
                Slots.probe("KEY: standing aside, Caps Lock has the computer keyboard (code " + code + ")");
                return;
            }
            if (code <= 0) return; // a modifier on its own is not a binding
            if (cannotBind(code)) {
                // Holding Ctrl arrives as a press of its own, always before the T of Ctrl+T. A
                // modifier or a lock is what a combination is made with, never a binding by itself,
                // so the cell keeps waiting for the key that follows it.
                Slots.probe("KEY: waiting, that was " + name(code, character, held)
                            + " on its own (code " + code + ", modifiers " + held + ")");
                return;
            }
            String label = name(code, character, held);
            Slots.probe("KEY: " + label + " (code " + code + ", modifiers " + held
                        + ", learning=" + MidiBindings.learning() + ")");
            takeKey(code, held, label);
        } catch (Throwable failed) {
            Slots.probe("KEY_FAILED: " + failed);
        }
    }

    /** The slots of one press, as a probe line says them: "2, 5". */
    private static String slotList(int[] slots) {
        StringBuilder list = new StringBuilder();
        for (int slot : slots) {
            if (list.length() > 0) list.append(", ");
            list.append(slot);
        }
        return list.toString();
    }

    /**
     * Whether this key can never be a binding of its own: a modifier, or a lock.
     *
     * <p>Nobody can press Ctrl+T at the same instant — the Ctrl arrives first, as a press of its
     * own, and the T follows with Ctrl held. Waiting through the first is what makes Ctrl+T a
     * combination instead of a binding to Ctrl. Bitwig numbers its own keys, and the whole block
     * of modifiers and locks is 115 to 123 (left and right shift, control and alt, System, Caps
     * Lock, Num Lock), so the range is the first test; {@code eoO.MRY()} is Bitwig's own "this key
     * is a modifier" flag and catches anything the numbering moves.
     */
    private static boolean cannotBind(int code) {
        if (code >= 115 && code <= 123) return true;
        try {
            eoO key = eoU.cfM(code); // Bitwig's table of keys
            return key != null && key.MRY();
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** The one place a key press becomes a binding or a slot. */
    private static boolean takeKey(int code, int modifiers, String label) {
        if (MidiBindings.learning() > 0) {
            MidiBindings.bindKey(code, modifiers, label);
            return true;
        }
        int[] slots = MidiBindings.slotsForKey(code, modifiers);
        if (slots.length == 0) return false;
        trigger(slots);
        return true;
    }

    /**
     * The same press, where Bitwig decides whether it is a shortcut: a key bound to a slot comes back
     * from Bitwig's shortcut tree as no shortcut at all, so the two never run together — a slot on
     * Ctrl+Z inserts the slot, and Bitwig does not also undo.
     *
     * <p>The method wrapped is the one that turns a press into the shortcuts it matches
     * ({@code cfM(eoR, List)}): it reads the key and the modifiers off the press and hands them to
     * the shortcut tree. Only a bound key is answered with an empty list; everything else is the list
     * Bitwig built, so every other shortcut is untouched.
     */
    @Hook(target = dRp.class, method = "cfM(LeoR;Ljava/util/List;)Ljava/util/List;",
          at = At.WRAP_RETURN, id = "key-shortcut")
    public static java.util.List<?> keyShortcut(@Return java.util.List<?> found, @This dRp shortcuts,
                                               @Arg(0) eoR press) {
        try {
            // Caps Lock has the computer keyboard: the press is a note, and Bitwig keeps every
            // shortcut it found, so nothing here can take a key away from the note input.
            if (press.lYc() && Slots.keysStandAside()) return found;
            if (shortcut(press)) return java.util.List.of(); // a slot has this key
        } catch (Throwable ignored) {
            // A binding never stands in the way of a key.
        }
        return found;
    }

    /** Whether this press belongs to a slot: if it does, Bitwig finds no shortcut for it. */
    private static boolean shortcut(eoR press) {
        eoO key = press.IwV();
        if (key == null || key.MRY()) return false; // a modifier on its own is not a binding
        int code = key.cfM();
        int modifiers = press.TMF().MIO;
        int[] slots = MidiBindings.slotsForKey(code, modifiers);
        Slots.probe("SHORTCUT_KEY: " + name(code, 0, modifiers) + " (code " + code + ", modifiers " + modifiers
                    + ", slots " + slotList(slots) + ")");
        return slots.length > 0;
    }

    /** What the cell will call this key: the modifiers held, then the key's own name. */
    private static String name(int code, int character, int modifiers) {
        String base = null;
        try {
            eoO key = eoU.cfM(code); // Bitwig's own name for the key, when it knows the code
            if (key != null) base = key.IwV();
            if (base == null || base.isBlank()) base = key == null ? null : key.FzB();
        } catch (Throwable ignored) {
            // the character below, or the code, is enough
        }
        if (base == null || base.isBlank()) base = printable(character);
        if (base == null) base = "#" + code;
        StringBuilder label = new StringBuilder();
        if ((modifiers & 2) != 0) label.append("Ctrl+"); // eoV.IwV: Ctrl
        if ((modifiers & 4) != 0) label.append("Alt+"); // eoV.UNj: Alt
        if ((modifiers & 8) != 0) label.append("Win+"); // eoV.hUR: the Windows key
        if ((modifiers & 1) != 0) label.append("Shift+"); // eoV.FzB: Shift
        return label.append(base).toString();
    }

    /** A character fit to show in a cell: printable, and never a space. */
    private static String printable(int character) {
        if (character <= 0x20 || character > 0x7E) return null;
        return String.valueOf((char) character).toUpperCase(java.util.Locale.ROOT);
    }

    /** Reads the one message: learning takes it, otherwise a bound slot follows it. */
    private static void received(int bytes) {
        int status = bytes & 0xF0;
        if (status != 0x90 && status != 0xB0) return; // notes and control changes only
        int data1 = (bytes >>> 8) & 0x7F;
        int data2 = (bytes >>> 16) & 0x7F;
        if (MidiBindings.learning() > 0) {
            if (MidiBindings.learns(status, data1, data2)) MidiBindings.bind(status, data1);
            return;
        }
        int[] slots = MidiBindings.slotsFor(status, data1, data2);
        if (slots.length > 0) trigger(slots);
    }

    /** When the last trigger fired, and for what: one pad press can reach us once per port. */
    private static long firedAt;
    private static int firedSlot;

    /** Two port objects for one input would insert twice for one press; anything this close is one press. */
    private static synchronized boolean first(int slot) {
        long now = System.currentTimeMillis();
        if (slot == firedSlot && now - firedAt < 80) return false;
        firedSlot = slot;
        firedAt = now;
        return true;
    }

    /**
     * The device Bitwig has just selected, on its way to the chain widget.
     *
     * <p>Nothing a mod can ask tells it which device is selected, and a slot that should go right
     * after that device needs to know: this is the one moment the answer passes by. The chain widget
     * is told of every change of selection, including a selection that is cleared (the device is
     * null then). No subclass answers this call, so an entry hook here sees all of them.
     */
    @Hook(target = THR.class, method = "cfM(Ljsd;Ljsd;)V", at = At.ENTRY, id = "device-selected")
    public static void deviceSelected(@Arg(0) jsd next, @Arg(1) jsd previous) {
        try {
            Slots.rememberDevice(next);
        } catch (Throwable failure) {
            Slots.probe("DEVICE_SELECT_FAILED: " + failure);
        }
    }

    /**
     * Inserts the slots this message belongs to, on the thread that may insert: after this MIDI read,
     * not during it. One control can be bound to several cells, and then all of them are inserted, in
     * slot order, unless the settings say a control is one cell.
     */
    private static void trigger(int[] bound) {
        int[] slots = bound;
        if (slots.length == 0) return;
        if (!first(slots[0])) return; // the same press, heard on another port
        if (!Slots.firesEveryBound() && slots.length > 1) slots = new int[] {slots[0]};
        Slots.probe("MIDI_TRIGGER: slot(s) " + slotList(slots));
        int[] firing = slots;
        Runnable insert = () -> {
            aBW window = Slots.window();
            for (int slot : firing) {
                try {
                    Slots.insertInto(window, slot);
                } catch (Throwable failure) {
                    QuickInsertHooks.log("Quick Insert could not insert from MIDI", failure);
                    Slots.probe("MIDI_TRIGGER_FAILED: slot " + slot + ": " + failure);
                    Slots.notify("Quick Insert: open the Quick Insert panel, then press the pad again");
                    return;
                }
            }
        };
        try {
            dpN display = dpN.TVZ(); // the display every window is drawn from
            if (display != null) display.asyncExec(insert);
            else insert.run();
        } catch (Throwable failure) {
            log("Quick Insert could not hand the insertion to the display thread", failure);
            insert.run();
        }
    }

    private static void log(String message, Throwable failure) {
        Slots.probe(message + ": " + failure);
        try {
            Slots.MOD.log(message, failure);
        } catch (Throwable ignored) {
            // The line above is already in the log.
        }
    }
}
