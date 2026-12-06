package com.bitwig.mods.quickinsert;

import java.io.File;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import bml.api.Bml;
import bml.api.Settings;
import bml.notifications.Notifications;
import bitwig.obf.aBW; // project window
import bitwig.obf.dve; // widget
import bitwig.obf.FAu;
import bitwig.obf.IkS;
import bitwig.obf.iCC;
import bitwig.obf.j2e;
import bitwig.obf.jsd;
import bitwig.obf.uGG;
import com.bitwig.base.async.lBQ; // the listener Bitwig's insertion really hands its outcome to
import com.bitwig.base.io.z2y;
import com.bitwig.flt.app.CHR; // the application window controller, the fallback for a notification
import com.bitwig.flt.document.core.iface.RYd;
import com.bitwig.flt.document.core.iface.pHd;
import com.bitwig.flt.document.core.iface.clipboard.device.DeviceChainInsertionPoint;
import com.bitwig.flt.document.core.iface.clipboard.device.IntelligentDeviceInsertionPoint;

/**
 * The slots themselves: what each one holds, where that comes from, and how it is inserted.
 * Shared by the actions (one per slot) and the panel (a grid of them).
 *
 * <p>Which slot holds what lives in this mod's settings, not in a folder, so a slot keeps its
 * place when a file is renamed or another file is added, and editing a slot never needs a build.
 * One content record per edited slot stores its primary path, alternate path, and label.
 * Untouched slots still read the old path/name keys and the earlier {@code slotN.preset} key.
 *
 * <p>The settings are read once and kept: a menu with sixty-four rows asks for every one of them,
 * and reading a file that often stalls the menu. Every write goes through {@link #changed()}, so
 * the copy and the panel follow at once.
 */
final class Slots {
    /** How many slots the mod offers. */
    static final int COUNT = 64;

    /** The mod, for its settings, its folder and its log. */
    static final Bml.Mod MOD = Bml.mod("quick-insert-slots");

    /** Slots with nothing of their own fall back to these: none, so a fresh install starts empty. */
    private static final String[] DEFAULT_PRESETS = {};

    /** The settings key that says the slots were filled for the first time. */
    private static final String SEEDED = "slots.seeded";

    /** The settings key that says whether a right-click on a cell empties it. */
    /** The settings key for the click that empties a cell, an index into the gestures. */
    private static final String CLEAR_GESTURE = "mouse.clear";

    /** The settings key that says whether a slot goes into every selected track. */
    private static final String INSERT_IN_ALL = "insert.all.selected";

    /** The settings key that says whether using a slot says so. */
    private static final String NOTIFY = "notify.enabled";

    /** The settings key that says whether Caps Lock hands the keys back to Bitwig's note input. */
    private static final String CAPS_ASIDE = "keys.caps.aside";
    private static final String MAPPED_KEYS_TAKE_PRIORITY = "keys.priority";

    /** The settings key that says whether one control on several slots fires all of them. */
    private static final String EVERY_BOUND = "bind.every";

    /** The settings key that says whether a slot goes after the selected device. */
    private static final String AFTER_SELECTED = "insert.after.selected";

    /** The settings key that says how many slots are on show. */
    private static final String SHOWN = "slots.count";

    /** The settings key that says how many slots a row holds; zero asks for the shape that fits. */
    private static final String ROW = "slots.row";

    /** The settings key that says how large the cells are drawn, as a percentage of Bitwig's text. */
    private static final String ZOOM = "panel.zoom";

    /** The size a fresh install draws at, in percent. */
    static final int DEFAULT_ZOOM = 100;

    /** The settings keys for the clicks that learn and forget a binding: indices into the gestures. */
    private static final String LEARN_GESTURE = "mouse.learn";
    private static final String FORGET_GESTURE = "mouse.forget";

    /** A right-click starts mapping, Ctrl + right-click empties, Shift + right-click unmaps. */
    static final int DEFAULT_LEARN_GESTURE = 3;    // Right-click: learning, and the same click leaves it
    static final int DEFAULT_CLEAR_GESTURE = 1;    // Ctrl + Right-click
    static final int DEFAULT_FORGET_GESTURE = 0;   // Shift + Right-click

    /** How many slots a fresh install shows: a 4 x 4 grid. */
    static final int DEFAULT_SHOWN = 16;

    /** How many slots the panel and the menus offer, kept here so a menu does not read settings. */
    private static volatile int shown;

    /** The slots as last read; null until the first read and after every write. */
    private static volatile Slot[] cache;

    /** What wants to know when a slot changes: the panel, so it can redraw. */
    private static final List<WeakReference<Runnable>> LISTENERS = new CopyOnWriteArrayList<>();
    private static final Map<pHd, WeakReference<jsd>> SELECTED = new WeakHashMap<>();
    private static volatile Boolean capsAside;
    record ViewOptions(int row, int zoom, int learn, int clear, int forget) {}
    private static volatile ViewOptions viewOptions;

    static ViewOptions viewOptions() {
        ViewOptions current = viewOptions;
        if (current != null) return current;
        synchronized (Slots.class) {
            if (viewOptions == null) {
                viewOptions = new ViewOptions(row(), zoom(), learnGesture(), clearGesture(), forgetGesture());
            }
            return viewOptions;
        }
    }

    private static void viewChanged() {
        synchronized (Slots.class) {
            viewOptions = null;
        }
        changed();
    }

    private Slots() {
    }

    static boolean liveWidget(dve widget) {
        return widget != null && !widget.L_(); // L_(): disposed; ZTl() is the display attachment flag
    }

    static aBW windowOf(dve widget) {
        if (!liveWidget(widget)) return null;
        if (widget instanceof aBW project) return project;
        if (widget.TMF(aBW.class) instanceof aBW project && liveWidget(project)) return project; // matching ancestor
        var descendants = widget.lYc(aBW.class).iterator(); // project views under a root widget
        aBW candidate = null;
        while (descendants.hasNext()) {
            if (!(descendants.next() instanceof aBW project) || !liveWidget(project)) continue;
            if (candidate != null) return null; // the active project must be unambiguous
            candidate = project;
        }
        return candidate;
    }

    // ------------------------------------------------------------------ counts and switches

    /** How many slots the panel and the menus offer. */
    static int shown() {
        int count = shown;
        if (count != 0) return count;
        synchronized (Slots.class) {
            if (shown == 0) shown = clamp(MOD.settings().getInt(SHOWN, DEFAULT_SHOWN));
            return shown;
        }
    }

    /**
     * Shows more or fewer slots. Only what the menus and the panel draw changes: every slot keeps
     * its settings and its action, so a slot hidden now comes back with its content and its
     * shortcut when it is shown again.
     */
    static void show(int count) {
        int clamped = clamp(count);
        MOD.settings().putInt(SHOWN, clamped);
        MOD.settings().flush();
        shown = clamped;
        changed();
        probe("SLOTS_SHOWN: " + clamped);
    }

    private static int clamp(int count) {
        return Math.max(1, Math.min(COUNT, count));
    }

    /**
     * How many slots a row holds, or zero for the shape that fits the panel best. Kept apart from
     * how many slots there are: a row of four with sixteen slots is four rows, not a grid of
     * whatever is left over.
     */
    static int row() {
        return Math.max(0, Math.min(COUNT, MOD.settings().getInt(ROW, 0)));
    }

    static void row(int count) {
        int clamped = Math.max(0, Math.min(COUNT, count));
        MOD.settings().putInt(ROW, clamped);
        MOD.settings().flush();
        viewChanged();
        probe("SLOTS_ROW: " + (clamped == 0 ? "auto" : String.valueOf(clamped)));
    }

    /** How large the panel draws its text: Bitwig's own size times this percentage. */
    static int zoom() {
        return Math.max(60, Math.min(240, MOD.settings().getInt(ZOOM, DEFAULT_ZOOM)));
    }

    static void zoom(int percent) {
        int clamped = Math.max(60, Math.min(240, percent));
        MOD.settings().putInt(ZOOM, clamped);
        MOD.settings().flush();
        viewChanged();
        probe("PANEL_ZOOM: " + clamped + "%");
    }

    static int gestureCount() {
        return Gestures.count();
    }

    static String gestureName(int gesture) {
        return Gestures.name(gesture);
    }

    /**
     * The click that starts learning a key, as an index into the gestures the panel offers. A plain
     * right-click: it is the click that does nothing else useful on a cell, and the same click again
     * leaves learning, so one hand does it all.
     */
    static int learnGesture() {
        int gesture = MOD.settings().getInt(LEARN_GESTURE, DEFAULT_LEARN_GESTURE);
        return Math.max(0, Math.min(gestureCount() - 1, gesture));
    }

    static void learnGesture(int gesture) {
        int clamped = Math.max(0, Math.min(gestureCount() - 1, gesture));
        if (gestureInUse(clamped, clearGesture(), forgetGesture())) return;
        MOD.settings().putInt(LEARN_GESTURE, clamped);
        MOD.settings().flush();
        probe("MOUSE_LEARN: " + gestureName(clamped));
        viewChanged();
    }

    /** The click that forgets a binding; the same click as learning means one click does both. */
    static int forgetGesture() {
        int gesture = MOD.settings().getInt(FORGET_GESTURE, DEFAULT_FORGET_GESTURE);
        return Math.max(0, Math.min(gestureCount() - 1, gesture));
    }

    static void forgetGesture(int gesture) {
        int clamped = Math.max(0, Math.min(gestureCount() - 1, gesture));
        if (gestureInUse(clamped, clearGesture(), learnGesture())) return;
        MOD.settings().putInt(FORGET_GESTURE, clamped);
        MOD.settings().flush();
        probe("MOUSE_FORGET: " + gestureName(clamped));
        viewChanged();
    }

    /** The click that empties a cell: Ctrl and the right button, one step away from a plain right-click. */
    static int clearGesture() {
        int gesture = MOD.settings().getInt(CLEAR_GESTURE, DEFAULT_CLEAR_GESTURE);
        return Math.max(0, Math.min(gestureCount() - 1, gesture));
    }

    static void clearGesture(int gesture) {
        int clamped = Math.max(0, Math.min(gestureCount() - 1, gesture));
        if (gestureInUse(clamped, learnGesture(), forgetGesture())) return;
        MOD.settings().putInt(CLEAR_GESTURE, clamped);
        MOD.settings().flush();
        probe("MOUSE_CLEAR: " + gestureName(clamped));
        viewChanged();
    }

    private static boolean gestureInUse(int gesture, int first, int second) {
        if (gesture != first && gesture != second) return false;
        error("Quick Insert: " + gestureName(gesture) + " is already assigned");
        return true;
    }

    /** Whether one click puts the slot into every selected track instead of the first one. */
    static boolean insertsIntoAllSelected() {
        return MOD.settings().getBoolean(INSERT_IN_ALL, true);
    }

    /** Turns "insert into all selected tracks" on or off. */
    static void insertsIntoAllSelected(boolean on) {
        MOD.settings().putBoolean(INSERT_IN_ALL, on);
        MOD.settings().flush();
        probe("INSERT_IN_ALL: " + on);
    }

    /**
     * Whether a key binding stands aside while Caps Lock is on. On, because in that mode Bitwig uses
     * the computer keyboard as a MIDI keyboard: the keys belong to the notes then, not to a slot.
     */
    static boolean keysStandAside() {
        Boolean current = capsAside;
        if (current != null) return current;
        synchronized (Slots.class) {
            if (capsAside == null) capsAside = MOD.settings().getBoolean(CAPS_ASIDE, true);
            return capsAside;
        }
    }

    static void keysStandAside(boolean on) {
        synchronized (Slots.class) {
            MOD.settings().putBoolean(CAPS_ASIDE, on);
            MOD.settings().flush();
            capsAside = on;
        }
        probe("KEYS_CAPS_ASIDE: " + on);
    }

    static boolean mappedKeysTakePriority() {
        return MOD.settings().getBoolean(MAPPED_KEYS_TAKE_PRIORITY, true);
    }

    static void mappedKeysTakePriority(boolean on) {
        MOD.settings().putBoolean(MAPPED_KEYS_TAKE_PRIORITY, on);
        MOD.settings().flush();
    }

    /**
     * Whether one control bound to several slots inserts all of them, or only the first. On, because
     * binding a pad to three cells is a way of saying "these three together".
     */
    static boolean firesEveryBound() {
        return MOD.settings().getBoolean(EVERY_BOUND, true);
    }

    static void firesEveryBound(boolean on) {
        MOD.settings().putBoolean(EVERY_BOUND, on);
        MOD.settings().flush();
        probe("BIND_EVERY: " + on);
    }

    /**
     * Whether an effect goes right after the selected device rather than at the end of the chain.
     *
     * <p>Off, and the end of the chain is where Bitwig puts an effect; an instrument goes to the
     * start of the chain either way, because that is the only place it belongs.
     */
    static boolean insertsAfterSelected() {
        return MOD.settings().getBoolean(AFTER_SELECTED, true);
    }

    static void insertsAfterSelected(boolean on) {
        MOD.settings().putBoolean(AFTER_SELECTED, on);
        MOD.settings().flush();
        probe("INSERT_AFTER_SELECTED: " + on);
    }

    /**
     * Remembers the device Bitwig has just selected, so a slot can be put next to it.
     *
     * <p>The chain widget is told this when the selection changes, and a mod has no way of asking
     * the project which device is selected: this is the one place the answer passes by.
     */
    static void rememberDevice(jsd device, jsd previous) {
        FAu chain = chainOf(device != null ? device : previous);
        if (chain == null) return;
        pHd project = chain.apV(); // project owning this chain
        if (project == null) return;
        if (device != null) SELECTED.put(project, new WeakReference<>(device));
        else {
            WeakReference<jsd> current = SELECTED.get(project);
            if (current != null && current.get() == previous) SELECTED.remove(project);
        }
    }

    /** Whether using a slot says so on screen: on, until turned off in the settings. */
    static boolean notifies() {
        return MOD.settings().getBoolean(NOTIFY, true);
    }

    /** Turns the notices on or off: someone who has learned the mod may not want to be told. */
    static void notifies(boolean on) {
        MOD.settings().putBoolean(NOTIFY, on);
        MOD.settings().flush();
        probe("NOTIFY: " + on);
        if (on) notify("Quick Insert: notices are on");
    }

    // ------------------------------------------------------------------ reading

    /** A slot: where it is, what to call it, and the bundle the browser named, if it named one. */
    static final class Slot {
        final int number;
        final String path;
        /** The exact path the browser named, when {@link #path} is the module inside it. */
        final String altPath;
        final String name;

        Slot(int number, String path, String altPath, String name) {
            this.number = number;
            this.path = path;
            this.altPath = altPath;
            this.name = name;
        }

        boolean filled() {
            return !path.isEmpty();
        }
    }

    /** The slots, in order; a slot with nothing in it has an empty path. */
    static Slot[] slots() {
        Slot[] read = cache;
        if (read != null) return read;
        synchronized (Slots.class) {
            if (cache == null) cache = readAll();
            return cache;
        }
    }

    /** One slot. */
    static Slot slot(int number) {
        if (number < 1 || number > COUNT) return new Slot(number, "", "", "");
        return slots()[number - 1];
    }

    private static Slot[] readAll() {
        seedOnce();
        Slot[] slots = new Slot[COUNT];
        for (int number = 1; number <= COUNT; number++) slots[number - 1] = read(number);
        return slots;
    }

    private static Slot read(int number) {
        Settings settings = MOD.settings();
        String[] saved;
        try {
            saved = readRecord(key(number, "content"), 3);
        } catch (IllegalArgumentException | IllegalStateException failure) {
            probe("Quick Insert: cannot read content for slot " + number + " (" + failure + ")");
            return new Slot(number, "", "", "");
        }
        String path = saved == null ? settings.get(key(number, "path"), "") : saved[0];
        if (saved == null && path.isEmpty()) path = settings.get("slot" + number + ".preset", "");
        String altPath = saved == null ? settings.get(key(number, "path.alt"), "") : saved[1];
        String name = cleanName(saved == null ? settings.get(key(number, "name"), "") : saved[2]);
        if (name.isEmpty()) name = nameOf(path);
        return new Slot(number, path, altPath, name);
    }

    /**
     * A name without the file extension Bitwig's browser appends to some results: a built-in device
     * is called {@code 8Macro Random.bwdevice} there, and a slot should say {@code 8Macro Random}.
     */
    static String cleanName(String name) {
        if (name == null) return "";
        String trimmed = name.trim();
        String lower = trimmed.toLowerCase(java.util.Locale.ROOT);
        for (String suffix : new String[] {".bwdevice", ".bwpreset", ".bwclip", ".vst3", ".clap", ".dll", ".au"}) {
            if (lower.endsWith(suffix)) return trimmed.substring(0, trimmed.length() - suffix.length()).trim();
        }
        return trimmed;
    }

    /** A slot's name: its own name, else its file's name without the folder or the extension. */
    static String nameOf(String path) {
        if (path == null || path.isEmpty()) return "";
        String name = new File(path).getName();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    /** The file Bitwig can load for a plug-in path. A VST3 on Windows is usually a folder named */
    /** {@code X.vst3} with the loadable module in {@code Contents\<arch>\X.vst3}. */
    static String moduleOf(String path) {
        if (path == null || path.isEmpty()) return path;
        File file = new File(path);
        if (!file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".vst3") || !file.isDirectory()) return path;
        File architecture = new File(file, "Contents/x86_64-win");
        File expected = new File(architecture, file.getName());
        if (expected.isFile()) return expected.getPath();
        File[] modules = architecture.listFiles(candidate ->
                candidate.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".vst3") && candidate.isFile());
        if (modules != null && modules.length == 1) return modules[0].getPath();
        return path;
    }

    private static String key(int number, String field) {
        return "slot." + number + "." + field;
    }

    /**
     * Fills the slots once: the `.bwpreset` files in the mod's `slots` folder in file-name order,
     * then the built-in defaults. Later runs leave the settings alone, so a slot the user changed
     * stays changed.
     */
    private static void seedOnce() {
        try {
            if (!MOD.settings().get(SEEDED, "").isEmpty()) return;
            List<String> files = folderPresets();
            for (int number = 1; number <= COUNT; number++) {
                String path = "";
                if (number <= files.size()) path = files.get(number - 1);
                else if (number <= DEFAULT_PRESETS.length) path = DEFAULT_PRESETS[number - 1];
                if (path.isEmpty()) continue;
                if (MOD.settings().get(key(number, "content"), null) != null
                        || !MOD.settings().get(key(number, "path"), "").isEmpty()
                        || !MOD.settings().get("slot" + number + ".preset", "").isEmpty()) continue;
                MOD.settings().put(key(number, "path"), path);
            }
            MOD.settings().put(SEEDED, "1");
            MOD.settings().flush();
            probe("SLOTS_SEEDED");
        } catch (Throwable problem) {
            probe("SLOTS_SEED_ERROR " + problem.getClass().getName() + ": " + problem.getMessage());
        }
    }

    /** The files in the mod's `slots` folder that can go into a device chain, in file-name order. */
    static List<String> folderPresets() {
        List<String> files = new ArrayList<>();
        try {
            java.nio.file.Path readme = MOD.resource("readme");
            java.nio.file.Path folder = readme != null ? readme.getParent().resolve("slots") : null;
            if (folder == null || !java.nio.file.Files.isDirectory(folder)) return files;
            List<java.nio.file.Path> sorted = new ArrayList<>();
            try (var stream = java.nio.file.Files.list(folder)) {
                stream.filter(p -> {
                    String name = p.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
                    return name.endsWith(".bwpreset") || name.endsWith(".vst3") || name.endsWith(".clap");
                }).forEach(sorted::add);
            }
            sorted.sort((a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()));
            for (java.nio.file.Path file : sorted) files.add(file.toAbsolutePath().toString());
        } catch (Throwable problem) {
            probe("SLOTS_FOLDER_ERROR " + problem.getClass().getName() + ": " + problem.getMessage());
        }
        return files;
    }

    // ------------------------------------------------------------------ writing

    /**
     * Puts an item into a slot: the file Bitwig loads, and the path the browser named when that is
     * a bundle around it. One write, one flush, one redraw.
     */
    static boolean store(int number, String path, String altPath, String name) {
        try {
            String module = moduleOf(path);
            if (!new File(module).isFile()) {
                error("Quick Insert: no loadable file for " + nameOf(path));
                return false;
            }
            String alternate = altPath == null || altPath.equals(module) ? "" : altPath;
            writeRecord(key(number, "content"), module, alternate, cleanName(name));
        } catch (Exception problem) {
            error("Quick Insert: could not save slot " + number + " (" + problem.getMessage() + ")");
            return false;
        }
        contentChanged();
        return true;
    }

    /** Empties a slot: its path, its name and what it was, so nothing of the old content stays. */
    static void clear(int number) {
        try {
            // An explicit empty record takes precedence over every legacy content key.
            writeRecord(key(number, "content"), "", "", "");
            contentChanged();
            probe("SLOT_CLEARED: slot " + number);
        } catch (Exception problem) {
            error("Quick Insert: could not clear slot " + number + " (" + problem.getMessage() + ")");
        }
    }

    static String[] readRecord(String key, int fields) {
        String record = MOD.settings().get(key, null);
        if (record == null) return null;
        String[] parts = record.split(":", -1);
        if (parts.length != fields) throw new IllegalStateException("Invalid saved record " + key);
        Base64.Decoder decoder = Base64.getUrlDecoder();
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new String(decoder.decode(parts[i]), StandardCharsets.UTF_8);
        }
        return parts;
    }

    static synchronized void writeRecord(String key, String... fields) throws IOException {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String[] parts = new String[fields.length];
        for (int i = 0; i < fields.length; i++) {
            parts[i] = encoder.encodeToString(fields[i].getBytes(StandardCharsets.UTF_8));
        }
        String record = String.join(":", parts);
        Settings settings = MOD.settings();
        String previous = settings.get(key, null); // also initializes BML's settings path
        Path file;
        try {
            // BML 0.36 exposes flush() without a result. Verify the committed value without
            // writing to its file ourselves. If this loader cannot provide a path, fail closed.
            var field = Settings.class.getDeclaredField("file");
            if (!field.trySetAccessible() || !(field.get(settings) instanceof Path path)) {
                throw new IOException("settings file is unavailable");
            }
            file = path;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            throw new IOException("cannot verify the settings file", failure);
        }
        boolean committed = false;
        try {
            settings.put(key, record);
            settings.flush();
            Properties disk = new Properties();
            try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                disk.load(reader);
            }
            if (!record.equals(disk.getProperty(key))) throw new IOException("settings were not saved");
            committed = true;
        } finally {
            if (!committed) {
                if (previous == null) settings.remove(key);
                else settings.put(key, previous);
                settings.flush();
            }
        }
    }

    /** Wants to hear about a change: the panel redraws itself. */
    static void onChanged(Runnable listener) {
        LISTENERS.removeIf(reference -> reference.get() == null);
        LISTENERS.add(new WeakReference<>(listener));
    }

    /** Stops a listener hearing about changes: called when a panel closes. */
    static void removeChanged(Runnable listener) {
        LISTENERS.removeIf(reference -> {
            Runnable current = reference.get();
            return current == null || current == listener;
        });
    }

    private static void contentChanged() {
        synchronized (Slots.class) {
            cache = null;
        }
        changed();
    }

    /** Tells the panel to draw again. A binding or view preference does not invalidate content. */
    static void changed() {
        QuickInsertHooks.onDisplay(() -> {
            LISTENERS.removeIf(reference -> reference.get() == null);
            for (WeakReference<Runnable> reference : LISTENERS) {
                Runnable listener = reference.get();
                if (listener == null) continue;
                try {
                    listener.run();
                } catch (RuntimeException | AssertionError problem) {
                    probe("SLOTS_LISTENER_ERROR: " + problem);
                }
            }
        });
    }

    // ------------------------------------------------------------------ inserting

    /** Inserts a slot into a window's project: one track, or every selected one. */
    static void insertInto(bitwig.obf.aBW window, int number) {
        if (!liveWidget(window)) {
            error("Quick Insert: select a project window first");
            return;
        }
        Slot slot = slot(number);
        if (!slot.filled()) {
            probe("SLOT_EMPTY: slot " + number + " has nothing configured");
            notify("Quick Insert: slot " + number + " is empty");
            return;
        }
        File file = insertionFile(slot);
        if (file == null) return;
        pHd project = window.mtS();
        List<RYd> tracks = selectedTracks(project);
        if (tracks.isEmpty()) {
            probe("SLOT_SKIP: no track selected");
            notify("Quick Insert: select a track first");
            return;
        }
        if (insertsIntoAllSelected()) {
            probe("SLOT_ALL: slot " + number + " into " + tracks.size() + " tracks");
            for (RYd track : tracks) attempt(track.Ucl(), slot, file);
        } else {
            attempt(tracks.get(0).Ucl(), slot, file);
        }
    }

    /** The selected tracks that have a device chain, in the order Bitwig has them. */
    static List<RYd> selectedTracks(pHd project) {
        List<RYd> tracks = new ArrayList<>();
        if (project == null) return tracks;
        iCC selection = project.wIw().E3(); // wIw(): the project's view settings; E3(): the track selection
        if (selection == null) return tracks;
        var chains = new IdentityHashMap<FAu, Boolean>();
        for (Object item : selection.FzB()) {
            if (item instanceof RYd channel) {
                FAu chain = channel.Ucl(); // track's device chain
                if (chain != null && chains.put(chain, Boolean.TRUE) == null) tracks.add(channel);
            }
        }
        return tracks;
    }

    /**
     * Inserts what a slot points at.
     *
     * <p>The file Bitwig could not open is the one case where the path the browser named is tried
     * as well: a bundle is a path Bitwig will refuse, and its module is not. A refusal is not
     * retried with a different path, because the second attempt would only be refused again (or,
     * for a bundle, fail with an error of its own).
     */
    static void insert(FAu chain, Slot slot) {
        File file = insertionFile(slot);
        if (file != null) attempt(chain, slot, file);
    }

    private static File insertionFile(Slot slot) {
        File primary = new File(moduleOf(slot.path));
        if (primary.isFile()) return primary;
        if (!slot.altPath.isEmpty()) {
            File alternate = new File(moduleOf(slot.altPath));
            if (!alternate.equals(primary) && alternate.isFile()) return alternate;
        }
        error("Quick Insert: no loadable file for " + slotLabel(slot));
        return null;
    }

    private static String slotLabel(Slot slot) {
        return slot.name.isEmpty() ? "slot " + slot.number : slot.name;
    }

    private static void attempt(FAu chain, Slot slot, File file) {
        String name = slotLabel(slot);
        try {
            if (chain == null) {
                error("Quick Insert: the track has no device chain");
                return;
            }
            queueInsertion(chain, name, file);
        } catch (RuntimeException | AssertionError failure) {
            error("Quick Insert: could not submit " + name + " (" + failure + ")");
        }
    }

    private static void queueInsertion(FAu chain, String name, File file) {
        IkS data = new IkS(List.of(new z2y(file)), java.util.Map.of());
        uGG point = insertionPoint(chain);
        j2e insertion = point.cfM(data, point.UNj(data));
        if (insertion == null && point instanceof DeviceChainInsertionPoint) {
            // Bitwig will not put it there: the end of the chain has the last word, so nothing is
            // lost by asking for a place.
            probe("SLOT_PLACEMENT_REFUSED: " + name + " does not go after the selected device");
            point = new IntelligentDeviceInsertionPoint(chain);
            insertion = point.cfM(data, point.UNj(data));
        }
        if (insertion == null) {
            error("Quick Insert: Bitwig would not insert " + name);
            return;
        }
        // The insertion runs after this call returns, and Bitwig can still fail it: a plug-in that
        // cannot be loaded fails here, after a "done" would already have been shown. So the report
        // is the insertion's own. The listener is an lBQ: Bitwig's method takes an oRV but casts it
        // to lBQ inside, so a plain oRV makes it throw a ClassCastException and nothing is inserted.
        var completed = new java.util.concurrent.atomic.AtomicBoolean();
        try {
            insertion.MRY(new lBQ() {
                @Override
                public void taskCompleted() {
                    if (completed.compareAndSet(false, true)) {
                        QuickInsertHooks.onDisplay(() -> Slots.notify("Quick Insert: inserted " + name));
                    }
                }

                @Override
                public void cfM(Exception failure) {
                    if (completed.compareAndSet(false, true)) {
                        String detail = failure != null && failure.getMessage() != null ? ": " + failure.getMessage() : "";
                        QuickInsertHooks.onDisplay(() -> error("Quick Insert: could not insert " + name + detail));
                    }
                }
            });
        } catch (RuntimeException | AssertionError problem) {
            if (completed.compareAndSet(false, true)) {
                error("Quick Insert: could not submit " + name + " (" + problem + ")");
            }
        }
    }

    /**
     * Where a slot goes.
     *
     * <p>After the selected device when one is selected and the setting asks for it, and at the end
     * of the chain otherwise. Bitwig's own rule is used when the setting is off, and it is also the
     * fallback: it is the only thing that knows what a device is, so a place Bitwig will not take
     * never costs the insertion.
     *
     * <p>The place is asked for as a plain position ("before the device at this index"), never as
     * "after the device at this index": Bitwig turns that second form into a replacement when the
     * device dropped and the one it lands behind are the same kind, which is not what a slot means.
     */
    private static uGG insertionPoint(FAu chain) {
        int count = chain.rGR();
        WeakReference<jsd> reference = SELECTED.get(chain.apV());
        jsd device = reference == null ? null : reference.get();
        int index = device != null && device.xL() == chain ? chain.cfM(device) : -1;
        boolean beside = index >= 0 && index < count;
        probe("INSERT_POINT: the chain has " + count + " devices, the selected one is "
              + (beside ? "device " + index : "elsewhere"));
        if (!insertsAfterSelected()) {
            probe("INSERT_POINT: Bitwig decides, the setting is off");
            return new IntelligentDeviceInsertionPoint(chain);
        }
        if (!beside) {
            probe("INSERT_POINT: nothing to be next to, the place is the end of the chain");
            return endOfChain(chain);
        }
        probe("INSERT_POINT: after device " + index + " of " + count);
        return new DeviceChainInsertionPoint(chain, index + 1, false, false, null);
    }

    /** The position after the last device of a chain. */
    private static uGG endOfChain(FAu chain) {
        return new DeviceChainInsertionPoint(chain, chain.rGR(), false, false, null);
    }

    /** The device chain of a device, or null when it has none. */
    static FAu chainOf(jsd device) {
        return device != null ? device.xL() : null;
    }

    // ------------------------------------------------------------------ reporting

    /** A line to the mod log, for the loader's report. */
    static void probe(String message) {
        try {
            MOD.log(message);
        } catch (Throwable ignored) {
            // Nothing left to try.
        }
    }

    /**
     * A short notice for the user, from Framework: Notifications: it is the framework's job to say
     * what happened, and it knows where the user wants to see it (a toast, or the notification
     * centre when they have turned toasts off). Bitwig's own notification is the fallback.
     */
    static void notify(String text) {
        if (!notifies()) {
            probe("NOTICE_OFF: " + text);
            return;
        }
        showNotice(text);
    }

    static void error(String text) {
        probe(text);
        showNotice(text);
    }

    private static void showNotice(String text) {
        try {
            Notifications.toast(text);
            return;
        } catch (Throwable problem) {
            probe("NOTIFY_FALLBACK: " + problem);
        }
        try {
            CHR app = CHR.Grk(); // the application window controller
            if (app != null) app.hUR(text); // show the on-screen notification
        } catch (Throwable ignored) {
            // The mod log above already has the line.
        }
    }
}
