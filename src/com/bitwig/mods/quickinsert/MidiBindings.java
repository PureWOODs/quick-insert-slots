package com.bitwig.mods.quickinsert;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The control bound to each slot: a note or a control change from any MIDI input, or a key of the
 * keyboard together with its modifiers.
 *
 * <p>A binding is one settings key per slot, so it survives a restart and needs no dialog:
 *
 * <pre>
 * slot.17.midi=note,36      a note, whatever channel it comes on
 * slot.3.midi=cc,74         a control change
 * slot.4.key=83,2           a key: key code, and the modifiers held with it
 * slot.4.keyname=Ctrl+S     what to call it on the cell
 * </pre>
 *
 * <p>The message is read where Bitwig's engine reads it, before any controller script sees it
 * (see {@link QuickInsertHooks}), so a pad works whatever the track's input, whether the track is
 * armed, and whether a controller script is installed for the device. A key is read where Bitwig's
 * own shortcuts are read, so it needs no octave and no shortcut entry in the settings.
 *
 * <p>Bindings are the mod's, not the project's: they are the same in every project, which is what
 * makes them a one-time setup rather than something to redo when a project is opened.
 */
final class MidiBindings {
    private static final String NOTE_ON = "note";
    private static final String CONTROL_CHANGE = "cc";

    /** The two kinds of message a slot can follow, as the first half of a binding's key. */
    private static final int NOTE = 0;
    private static final int CONTROL = 1;

    /** The value a control change must reach to count as pressed, and the one below it as released. */
    private static final int PRESSED = 64;

    /** The slot waiting for a message: 0 when none is. */
    private static volatile int learning;

    /** The stored bindings as {@code kind * 128 + data} to slot: null until read, and after every write. */
    private static volatile Map<Integer, int[]> index;

    /** The key bindings as {@code keyCode << 32 | modifiers} to slot: null until read, and after every write. */
    private static volatile Map<Long, int[]> keyIndex;

    /** The last value of each control change, so a knob fires once when it turns up, not along the way. */
    private static final int[] LAST_CONTROL = new int[128];

    private MidiBindings() {
    }

    // ------------------------------------------------------------------ learning

    /** Waits for the next message or key press, and binds it to this slot. */
    static void learn(int slot) {
        learning = slot;
        Slots.probe("MIDI_LEARN: slot " + slot + " is waiting for a message");
        Slots.notify("Quick Insert: slot " + twoDigits(slot) + " is waiting for a note, a key or a knob");
        Slots.changed();
    }

    /** The slot waiting for a message, or 0. */
    static int learning() {
        return learning;
    }

    /** Stops waiting for a message: the same click that started learning leaves it. */
    static void cancel() {
        if (learning == 0) return;
        Slots.probe("MIDI_LEARN_CANCELLED: slot " + learning);
        learning = 0;
        Slots.changed();
    }

    /** Stores the message that just came in as the learning slot's control. */
    static void bind(int status, int data) {
        int slot = learning;
        if (slot <= 0) return;
        String value = ((status & 0xF0) == 0x90 ? NOTE_ON : CONTROL_CHANGE) + "," + data;
        Slots.MOD.settings().put(key(slot), value);
        Slots.MOD.settings().flush();
        learning = 0;
        index = null;
        Slots.probe("MIDI_BOUND: slot " + slot + " follows " + describe(slot));
        Slots.notify("Quick Insert: slot " + twoDigits(slot) + " follows " + describe(slot));
        Slots.changed();
    }

    /** Stores a key press, with the modifiers that were held, as the learning slot's control. */
    static void bindKey(int code, int modifiers, String name) {
        int slot = learning;
        if (slot <= 0) return;
        Slots.MOD.settings().put(keySetting(slot), code + "," + modifiers);
        Slots.MOD.settings().put(keyNameSetting(slot), name);
        Slots.MOD.settings().flush();
        learning = 0;
        index = null;
        keyIndex = null;
        Slots.probe("KEY_BOUND: slot " + slot + " follows " + describe(slot)
                    + " (code " + code + ", modifiers " + modifiers + ")");
        Slots.notify("Quick Insert: slot " + twoDigits(slot) + " follows " + describe(slot));
        Slots.changed();
    }

    /** Forgets a slot's control. The slot keeps what it holds. */
    static void forget(int slot) {
        if (!bound(slot)) {
            Slots.notify("Quick Insert: slot " + twoDigits(slot) + " has no control");
            return;
        }
        Slots.MOD.settings().remove(key(slot));
        Slots.MOD.settings().remove(keySetting(slot));
        Slots.MOD.settings().remove(keyNameSetting(slot));
        Slots.MOD.settings().flush();
        index = null;
        keyIndex = null;
        Slots.probe("MIDI_FORGOTTEN: slot " + slot);
        Slots.notify("Quick Insert: slot " + twoDigits(slot) + " has no control now");
        Slots.changed();
    }

    /** Whether a slot follows a control. */
    static boolean bound(int slot) {
        return !value(slot).isEmpty() || !keyValue(slot).isEmpty();
    }

    /** What a slot follows, for the panel: "note 36", "cc 74", "Ctrl+S", or empty. */
    static String describe(int slot) {
        String named = keyName(slot);
        if (!named.isEmpty()) return named;
        String value = value(slot);
        if (value.isEmpty()) return "";
        int comma = value.indexOf(',');
        if (comma <= 0) return "";
        String kind = value.substring(0, comma);
        int data = number(value.substring(comma + 1));
        if (data < 0) return "";
        return (NOTE_ON.equals(kind) ? "note " : "cc ") + data;
    }

    // ------------------------------------------------------------------ following a message

    /**
     * The slot that follows this message, or 0. A note counts on its note-on; a control change
     * counts once, when it first reaches {@link #PRESSED}, so turning a knob does not insert a
     * device on every step.
     */
    static int slotFor(int status, int data1, int data2) {
        int[] slots = slotsFor(status, data1, data2);
        return slots.length == 0 ? 0 : slots[0];
    }

    /**
     * Every slot that follows this message, in slot order, or an empty array. One pad can be bound to
     * several cells on purpose: a press then inserts all of them, in the order they are numbered.
     */
    static int[] slotsFor(int status, int data1, int data2) {
        int kind = (status & 0xF0) == 0x90 ? NOTE : CONTROL;
        if (kind == NOTE && data2 == 0) return NONE; // a note-on with no velocity is a note-off
        if (kind == CONTROL) {
            int last = LAST_CONTROL[data1];
            LAST_CONTROL[data1] = data2;
            if (data2 < PRESSED || last >= PRESSED) return NONE;
        }
        int[] slots = bindings().get(kind * 128 + data1);
        return slots == null ? NONE : slots;
    }

    /** No slot at all, kept as one array so the callers never hand out a new empty one. */
    private static final int[] NONE = new int[0];

    /** Whether this message is worth learning from at all. */
    static boolean learns(int status, int data1, int data2) {
        return (status & 0xF0) == 0x90 && data2 > 0 || (status & 0xF0) == 0xB0;
    }

    // ------------------------------------------------------------------ following a key press

    /** The slot that follows this key press, or 0. The modifiers must match exactly. */
    static int slotForKey(int code, int modifiers) {
        int[] slots = slotsForKey(code, modifiers);
        return slots.length == 0 ? 0 : slots[0];
    }

    /** Every slot that follows this key press, in slot order, or an empty array. */
    static int[] slotsForKey(int code, int modifiers) {
        int[] slots = keyBindings().get((long) code << 32 | (modifiers & 0xFFFFFFFFL));
        return slots == null ? NONE : slots;
    }

    // ------------------------------------------------------------------ the settings

    private static Map<Integer, int[]> bindings() {
        Map<Integer, int[]> current = index;
        if (current != null) return current;
        Map<Integer, List<Integer>> made = new HashMap<>();
        for (int slot = 1; slot <= Slots.COUNT; slot++) {
            String value = value(slot);
            int comma = value.indexOf(',');
            if (comma <= 0) continue;
            boolean note = NOTE_ON.equals(value.substring(0, comma));
            boolean control = CONTROL_CHANGE.equals(value.substring(0, comma));
            if (!note && !control) continue;
            int data = number(value.substring(comma + 1));
            if (data < 0 || data > 127) continue;
            made.computeIfAbsent((note ? NOTE : CONTROL) * 128 + data, key -> new ArrayList<>()).add(slot);
        }
        index = inOrder(made);
        return index;
    }

    private static Map<Long, int[]> keyBindings() {
        Map<Long, int[]> current = keyIndex;
        if (current != null) return current;
        Map<Long, List<Integer>> made = new HashMap<>();
        for (int slot = 1; slot <= Slots.COUNT; slot++) {
            String value = keyValue(slot);
            int comma = value.indexOf(',');
            if (comma <= 0) continue;
            int code = number(value.substring(0, comma));
            int modifiers = number(value.substring(comma + 1));
            if (code < 0 || modifiers < 0) continue;
            made.computeIfAbsent((long) code << 32 | (modifiers & 0xFFFFFFFFL), key -> new ArrayList<>())
                .add(slot);
        }
        keyIndex = inOrder(made);
        return keyIndex;
    }

    /** The slots of each control, as sorted arrays: read in slot order, so a pad inserts 2 before 5. */
    private static <K> Map<K, int[]> inOrder(Map<K, List<Integer>> made) {
        Map<K, int[]> ordered = new HashMap<>();
        for (Map.Entry<K, List<Integer>> entry : made.entrySet()) {
            List<Integer> slots = entry.getValue();
            int[] array = new int[slots.size()];
            for (int i = 0; i < array.length; i++) array[i] = slots.get(i);
            ordered.put(entry.getKey(), array);
        }
        return ordered;
    }

    private static String value(int slot) {
        return Slots.MOD.settings().get(key(slot), "").trim();
    }

    private static String keyValue(int slot) {
        return Slots.MOD.settings().get(keySetting(slot), "").trim();
    }

    /** What the cell calls the key, so the panel never has to name a key code itself. */
    private static String keyName(int slot) {
        return Slots.MOD.settings().get(keyNameSetting(slot), "").trim();
    }

    private static String key(int slot) {
        return "slot." + slot + ".midi";
    }

    private static String keySetting(int slot) {
        return "slot." + slot + ".key";
    }

    private static String keyNameSetting(int slot) {
        return "slot." + slot + ".keyname";
    }

    private static int number(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException notANumber) {
            return -1;
        }
    }

    private static String twoDigits(int slot) {
        return slot < 10 ? "0" + slot : String.valueOf(slot);
    }
}
