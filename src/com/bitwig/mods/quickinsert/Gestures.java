package com.bitwig.mods.quickinsert;

/**
 * The clicks a cell understands besides the plain ones: which mouse button, with which modifiers
 * held. Learning a key and forgetting a binding are gestures of their own, and which they are is a
 * setting — Shift and Ctrl were only ever the first two guesses.
 *
 * <p>A gesture is addressed by its index into {@link #NAMES}, because that is what a settings file
 * can hold: the names are for the settings control and the probes.
 */
final class Gestures {

    /** The right button: Bitwig's menu button, the one a cell is cleared with. */
    static final int RIGHT = 0;

    /** The middle button, which no cell uses for anything else. */
    static final int MIDDLE = 1;

    /** Modifier bits as Bitwig carries them on a click: Shift, Ctrl, Alt, Win. */
    private static final int SHIFT = 1;
    private static final int CTRL = 2;
    private static final int ALT = 4;

    private static final String[] NAMES = {
        "Shift + Right-click",
        "Ctrl + Right-click",
        "Alt + Right-click",
        "Right-click",
        "Shift + Middle-click",
        "Ctrl + Middle-click",
        "Middle-click",
    };

    private static final int[] MODIFIERS = {SHIFT, CTRL, ALT, 0, SHIFT, CTRL, 0};

    private static final int[] BUTTONS = {RIGHT, RIGHT, RIGHT, RIGHT, MIDDLE, MIDDLE, MIDDLE};

    private Gestures() {
    }

    static int count() {
        return NAMES.length;
    }

    /** The name of a gesture, as the settings show it and the probes print it. */
    static String name(int gesture) {
        return NAMES[clamp(gesture)];
    }

    /** The modifiers a gesture needs held: all of them, and nothing else. */
    static int modifiers(int gesture) {
        return MODIFIERS[clamp(gesture)];
    }

    /** Whether a gesture is made with the middle button rather than the right one. */
    static boolean middle(int gesture) {
        return BUTTONS[clamp(gesture)] == MIDDLE;
    }

    static String[] names() {
        return NAMES.clone();
    }

    private static int clamp(int gesture) {
        return Math.max(0, Math.min(NAMES.length - 1, gesture));
    }
}
