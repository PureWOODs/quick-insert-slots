package com.bitwig.mods.quickinsert;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Owns learning and MIDI edge state on the GUI event thread. Input hooks only read snapshots. */
final class MidiBindings {
    private static final int PRESSED = 64;
    private static final int[] NONE = new int[0];
    private static final Map<Object, Map<Long, Boolean>> CONTROLS = new WeakHashMap<>();

    record Learning(int slot) {}
    private record Binding(String midi, String key, String name) {
        boolean empty() {
            return midi.isEmpty() && key.isEmpty();
        }
    }

    private record Snapshot(Map<Integer, int[]> midi, Map<Long, int[]> keys, String[] labels) {}

    private static volatile Learning learning;
    private static volatile Snapshot snapshot;

    private MidiBindings() {}

    static Learning session() {
        return learning;
    }

    static int learning() {
        Learning current = learning;
        return current == null ? 0 : current.slot();
    }

    static void learn(int slot) {
        learning = new Learning(slot);
        Slots.notify("Quick Insert: slot " + slot + " is waiting for a note, a key or a knob");
        Slots.changed();
    }

    static void cancel() {
        learning = null;
        Slots.changed();
    }

    static void bind(Learning session, int status, int data) {
        String kind = status == 0x90 ? "note" : "cc";
        finishLearning(session, new Binding(kind + "," + data, "", ""));
    }

    static void bindKey(Learning session, int code, int modifiers, String name) {
        finishLearning(session, new Binding("", code + "," + modifiers, name));
    }

    private static void finishLearning(Learning session, Binding binding) {
        if (session == null || session != learning) return;
        if (save(session.slot(), binding)) {
            learning = null;
            Slots.notify("Quick Insert: slot " + session.slot() + " follows " + describe(session.slot()));
            Slots.changed();
        }
    }

    static void forget(int slot) {
        if (read(slot).empty()) {
            Slots.notify("Quick Insert: slot " + slot + " has no control");
            return;
        }
        if (save(slot, new Binding("", "", ""))) {
            if (learning() == slot) learning = null;
            Slots.notify("Quick Insert: slot " + slot + " has no control now");
            Slots.changed();
        }
    }

    private static synchronized boolean save(int slot, Binding binding) {
        try {
            Slots.writeRecord(bindingKey(slot), binding.midi(), binding.key(), binding.name());
            snapshot = buildSnapshot();
            return true;
        } catch (Exception failure) {
            Slots.error("Quick Insert: could not save binding for slot " + slot + " (" + failure.getMessage() + ")");
            return false;
        }
    }

    static String describe(int slot) {
        return snapshot().labels()[slot - 1];
    }

    static boolean interestedInMidi(int status, int data) {
        Snapshot current = snapshot;
        return learning != null || current == null || current.midi().containsKey(midiKey(status, data));
    }

    static boolean interestedInKey(int code, int modifiers) {
        Snapshot current = snapshot;
        return learning != null || current == null || current.keys().containsKey(keyId(code, modifiers));
    }

    static boolean pressed(Object source, int stream, int status, int data, int velocity) {
        if (status == 0x90) return velocity > 0;
        var state = CONTROLS.computeIfAbsent(source, ignored -> new HashMap<>());
        long control = ((long) stream << 7) | data;
        if (velocity < PRESSED) {
            state.remove(control);
            return false;
        }
        return state.putIfAbsent(control, Boolean.TRUE) == null;
    }

    static int[] slotsFor(int status, int data) {
        return snapshot().midi().getOrDefault(midiKey(status, data), NONE);
    }

    static int[] slotsForKey(int code, int modifiers) {
        return snapshot().keys().getOrDefault(keyId(code, modifiers), NONE);
    }

    private static int midiKey(int status, int data) {
        return status == 0x90 ? data : 128 + data;
    }

    private static long keyId(int code, int modifiers) {
        return ((long) code << 32) | (modifiers & 0xFL);
    }

    private static Snapshot snapshot() {
        Snapshot current = snapshot;
        if (current != null) return current;
        synchronized (MidiBindings.class) {
            if (snapshot == null) snapshot = buildSnapshot();
            return snapshot;
        }
    }

    private static Snapshot buildSnapshot() {
        Map<Integer, List<Integer>> notes = new HashMap<>();
        Map<Long, List<Integer>> keys = new HashMap<>();
        String[] labels = new String[Slots.COUNT];
        for (int slot = 1; slot <= Slots.COUNT; slot++) {
            Binding binding = read(slot);
            String label = "";
            int comma = binding.midi().indexOf(',');
            if (comma > 0) {
                String kind = binding.midi().substring(0, comma);
                int number = number(binding.midi().substring(comma + 1));
                if (number >= 0 && number <= 127 && ("note".equals(kind) || "cc".equals(kind))) {
                    int id = midiKey("note".equals(kind) ? 0x90 : 0xB0, number);
                    notes.computeIfAbsent(id, ignored -> new ArrayList<>()).add(slot);
                    label = kind + " " + number;
                }
            }

            comma = binding.key().indexOf(',');
            if (comma > 0) {
                int code = number(binding.key().substring(0, comma));
                int modifiers = number(binding.key().substring(comma + 1));
                if (code > 0 && modifiers >= 0) {
                    keys.computeIfAbsent(keyId(code, modifiers), ignored -> new ArrayList<>()).add(slot);
                    String keyLabel = binding.name().isEmpty() ? "#" + code : binding.name();
                    label = label.isEmpty() ? keyLabel : keyLabel + " / " + label;
                }
            }
            labels[slot - 1] = label;
        }
        return new Snapshot(inOrder(notes), inOrder(keys), labels);
    }

    private static <K> Map<K, int[]> inOrder(Map<K, List<Integer>> source) {
        Map<K, int[]> result = new HashMap<>();
        source.forEach((key, slots) -> result.put(key, slots.stream().mapToInt(Integer::intValue).toArray()));
        return Map.copyOf(result);
    }

    private static String bindingKey(int slot) {
        return "slot." + slot + ".control";
    }

    private static Binding read(int slot) {
        try {
            String[] record = Slots.readRecord(bindingKey(slot), 3);
            if (record != null) return new Binding(record[0], record[1], record[2]);
            var settings = Slots.MOD.settings();
            String base = "slot." + slot;
            return new Binding(settings.get(base + ".midi", "").trim(),
                               settings.get(base + ".key", "").trim(),
                               settings.get(base + ".keyname", "").trim());
        } catch (IllegalArgumentException | IllegalStateException failure) {
            Slots.probe("Quick Insert: cannot read binding for slot " + slot + " (" + failure + ")");
            return new Binding("", "", "");
        }
    }

    private static int number(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException invalid) {
            return -1;
        }
    }
}
