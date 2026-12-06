package com.bitwig.mods.quickinsert;

import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/**
 * The mod's controls in Bitwig's Settings: one section on the shared Mods page.
 *
 * <p>How many slots are on show, how a cell is drawn, which click binds a key to it, whether a
 * click fills every selected track, and whether a right-click empties one. A slot's content is set
 * from Bitwig's browser or the device menu, where the thing being stored is at hand, and the panel
 * shows what is in each slot, so nothing here is about names: Bitwig reads an action name once, at
 * launch, and a menu cannot keep up with a slot that changes.
 */
public final class QuickInsertSettings implements PreferenceProvider {

    /** The counts worth offering: a grid of 8 x 8 at most, and the shapes in between. */
    private static final int[] COUNTS = {4, 8, 16, 32, 48, 64};

    private static final String[] LABELS = {"4", "8", "16", "32", "48", "64"};

    /** The row sizes worth offering; zero is the grid's own choice. */
    private static final int[] ROWS = {0, 2, 3, 4, 5, 6, 8, 10, 12, 16};

    private static final String[] ROW_LABELS = {"Auto", "2", "3", "4", "5", "6", "8", "10", "12", "16"};

    /** The text sizes worth offering, in percent of Bitwig's own. */
    private static final int[] ZOOMS = {80, 90, 100, 110, 125, 150, 175, 200};

    private static final String[] ZOOM_LABELS = {"80%", "90%", "100%", "110%", "125%", "150%", "175%", "200%"};

    @Override
    public void declare(Preferences preferences) {
        Page mods = preferences.page("mods", "Mods");
        Section mine = preferences.section(mods, "quick_insert", "Quick Insert");
        preferences.dropdown("quick_insert_slots_shown", "Slots shown", LABELS)
                   .in(mine)
                   .value(() -> indexOf(COUNTS, Slots.shown()),
                          index -> Slots.show(COUNTS[Math.max(0, Math.min(COUNTS.length - 1, index))]));
        preferences.dropdown("quick_insert_row", "Slots per row", ROW_LABELS)
                   .in(mine)
                   .value(() -> indexOf(ROWS, Slots.row()),
                          index -> Slots.row(ROWS[Math.max(0, Math.min(ROWS.length - 1, index))]));
        preferences.dropdown("quick_insert_zoom", "Text size", ZOOM_LABELS)
                   .in(mine)
                   .value(() -> indexOf(ZOOMS, Slots.zoom()),
                          index -> Slots.zoom(ZOOMS[Math.max(0, Math.min(ZOOMS.length - 1, index))]));
        // One question about the place a slot lands in: behind the device in hand, or where Bitwig
        // would have put it.
        preferences.checkbox("quick_insert_place", "Insert after the selected device")
                   .in(mine)
                   .value(Slots::insertsAfterSelected, Slots::insertsAfterSelected);
        preferences.checkbox("quick_insert_insert_all_selected", "Insert into all selected tracks")
                   .in(mine)
                   .value(Slots::insertsIntoAllSelected, Slots::insertsIntoAllSelected);
        preferences.checkbox("quick_insert_every_bound", "Trigger every slot bound to one control")
                   .in(mine)
                   .value(Slots::firesEveryBound, Slots::firesEveryBound);
        preferences.checkbox("quick_insert_caps_aside", "Caps Lock disables key bindings")
                   .in(mine)
                   .value(Slots::keysStandAside, Slots::keysStandAside);
        preferences.checkbox("quick_insert_key_priority", "Mapped keys override Bitwig shortcuts")
                   .in(mine)
                   .value(Slots::mappedKeysTakePriority, Slots::mappedKeysTakePriority);
        // The three clicks a cell answers to. Right-click arms a cell and the same click leaves it;
        // Ctrl + right-click empties it; Shift + right-click takes its binding away.
        preferences.dropdown("quick_insert_learn", "Mouse button to map", Gestures.names())
                   .in(mine)
                   .value(Slots::learnGesture,
                          index -> Slots.learnGesture(index));
        preferences.dropdown("quick_insert_clear", "Mouse button to clear", Gestures.names())
                   .in(mine)
                   .value(Slots::clearGesture,
                          index -> Slots.clearGesture(index));
        preferences.dropdown("quick_insert_forget", "Mouse button to unmap", Gestures.names())
                   .in(mine)
                   .value(Slots::forgetGesture,
                          index -> Slots.forgetGesture(index));
        preferences.checkbox("quick_insert_notify", "Show a notification")
                   .in(mine)
                   .value(Slots::notifies, Slots::notifies);
    }

    /** The row for a value: the one it equals, or the nearest one below it. */
    private static int indexOf(int[] values, int value) {
        int best = 0;
        for (int index = 0; index < values.length; index++) {
            if (values[index] <= value) best = index;
            if (values[index] == value) return index;
        }
        return best;
    }
}
