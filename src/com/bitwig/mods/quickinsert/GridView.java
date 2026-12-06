package com.bitwig.mods.quickinsert;

import bitwig.obf.aBW;
import bitwig.obf.dJH;
import bitwig.obf.dJI;
import bitwig.obf.dJM;
import bitwig.obf.dns;
import bitwig.obf.dpN;
import bitwig.obf.drX;
import bitwig.obf.drv;
import bitwig.obf.dve;
import bitwig.obf.duG;
import bitwig.obf.eeY;
import bitwig.obf.efu;
import bitwig.obf.eoV;
import bitwig.obf.eoW;
import bitwig.obf.iok;
import bml.panels.ViewContext;
import com.bitwig.base.geom.tfK;
import com.bitwig.graphics.Hpk;
import com.bitwig.graphics.TextExtents;
import com.bitwig.graphics.SYo;

/**
 * The Quick Insert grid: every slot a cell, eight to a row. A click inserts that slot's preset
 * into the first selected track of the window's project. A cell with no preset is drawn dimmer
 * and does nothing.
 *
 * <p>What each slot holds comes from the mod's settings, one set of {@code slot.N.*} keys; see
 * {@link Slots}.
 */
final class GridView extends dve implements drv {
    private static final int COLUMNS = 8;

    // Sizes in Bitwig's layout units (scaled with the UI).
    private static final long PAD = 10;
    private static final long HEADER = 30;      // one line: the title, and the clicks on its right
    private static final long HEADER_TWO = 46;  // two lines: when the clicks cannot fit beside it
    private static final long GAP = 6;

    /** The widest a cell may be, in proportion to its height: a name reads well at about 2:1. */
    private static final double CELL_SHAPE = 2.0;

    private ViewContext context;
    private aBW window;

    /** The count last drawn, so the log says when the grid changed shape and nothing else. */
    private int cachedShown = -1;

    /** How many lines the header needed last time it was drawn: one, or two when it had to wrap. */
    private int headerLines = 1;

    /** Redraws when a slot changes: something may have been stored, emptied or renamed elsewhere. */
    private final Runnable onSlotsChanged = this::jbi;

    private GridView() {
    }

    static GridView create(ViewContext context) {
        GridView view = new GridView();
        view.context = context;
        view.window = context.window() instanceof aBW project ? project : null;
        Slots.rememberWindow(view.window); // a pad arrives on another thread: it needs a window too
        view.H_(); // Bitwig's initialisation
        Slots.onChanged(view.onSlotsChanged); // the slots are shared: follow them from here
        return view;
    }

    @Override
    public tfK mL_() {
        return tfK.cfM(); // zero: no minimum
    }

    @Override
    public tfK nj_() {
        return tfK.MRY(); // unbounded
    }

    @Override
    public dve MJ() {
        return this;
    }

    @Override
    public dns UZr() {
        return this;
    }

    @Override
    public void iy_() {
        Slots.removeChanged(onSlotsChanged); // the panel is going: stop drawing for it
        super.iy_();
    }

    @Override
    public void cfM(duG window) {
        jbi(); // the UI scale changed: repaint
    }

    @Override
    public void cfM(SYo g) {
        try {
            paint(g);
        } catch (Throwable failure) {
            QuickInsertPanels.MOD.log("Quick Insert could not draw", failure);
        }
    }

    private void paint(SYo g) {
        Hpk font = font();
        iok text = e3y().cfM(this);
        double ascent = font.cfM().cfM();
        g.qoU(); // save
        g.cfM(font);
        eeY background = jl_().BAa().cfM("Grey 1");
        if (background != null) {
            g.MRY(0, 0, Sxo(), yiX());
            g.Hnt(background.cfM(this));
            g.wGc();
        }
        int shown = Slots.shown();
        // The header is one line when the clicks fit to the right of the title, two when they do
        // not; the grid below starts after whichever it turned out to be.
        headerLines = 2;
        if (fitsBeside(font, shown, layout(shown))) {
            headerLines = 1;
            // The grid gets a little taller with one line, which can make the title wider: a shape
            // that no longer fits goes back to two lines rather than running into the clicks.
            if (!fitsBeside(font, shown, layout(shown))) headerLines = 2;
        }
        Layout layout = layout(shown);
        if (shown != cachedShown) {
            cachedShown = shown;
            Slots.probe("panel painted with " + shown + " slots, " + layout.columns + "x" + layout.rows
                        + ", size " + Sxo() + "x" + yiX());
        }
        Slots.Slot[] slots = Slots.slots();
        drawHeader(g, font, text, shown, layout);
        for (int index = 0; index < shown; index++) {
            int column = index % layout.columns;
            int row = index / layout.columns;
            double x = eLY(PAD) + column * layout.cellWidth;
            double y = eLY(PAD) + header() + row * layout.cellHeight;
            double width = Math.max(1, layout.cellWidth - eLY(GAP));
            double height = Math.max(1, layout.cellHeight - eLY(GAP));
            Slots.Slot slot = slots[index];
            boolean filled = slot.filled();
            g.MRY(x, y, width, height);
            g.Hnt(text.cfM(filled ? 0.16F : 0.07F));
            g.wGc();
            g.MRY(x, y, width, height);
            g.Hnt(text.cfM(filled ? 0.35F : 0.18F));
            g.IwV(1);
            g.hbP();
            g.cfM(x + eLY(8), y + ascent + eLY(5), String.format("%02d", index + 1),
                  text.cfM(filled ? 1F : 0.35F));
            boolean learning = MidiBindings.learning() == index + 1;
            String label = learning ? "map\u2026" : MidiBindings.describe(index + 1);
            if (!label.isEmpty()) {
                // Against the cell's right edge: the binding belongs to the cell, not to the name on
                // the line below it, and a short dim string on the right reads that way.
                double right = x + width - eLY(6);
                double left = right - drawnWidth(font, label, ascent);
                if (left > x + eLY(30)) { // clear of the slot number in the corner
                    g.cfM(left, y + ascent + eLY(5), label, text.cfM(learning ? 0.95F : 0.45F));
                }
            }
            if (!slot.name.isEmpty() && height > ascent + eLY(28)) {
                g.cfM(x + eLY(8), y + ascent + eLY(24), fit(slot.name, 16), text.cfM(filled ? 0.7F : 0.3F));
            }
        }
        g.ucQ(); // restore
    }

    /**
     * The panel's text: Bitwig's own font for a widget of this size, at the size the settings ask
     * for. A larger font is a style of its own — the family and weight carried over, the size scaled
     * — so the zoom never touches Bitwig's shared font.
     */
    private Hpk font() {
        Hpk base = kI_().cfM(MrC(), this);
        int zoom = Slots.zoom();
        if (zoom == Slots.DEFAULT_ZOOM) return base;
        try {
            efu style = MrC();
            float size = style.ODA() * zoom / 100F;
            Hpk scaled = kI_().cfM(efu.cfM(style.Ucl(), style.lYc(), size), this);
            double wanted = base.cfM().cfM() * zoom / 100.0;
            double got = scaled.cfM().cfM();
            // Trust it only when the ascent followed: a style that ignored the size draws no bigger.
            if (got > 0.75 * wanted && got < 1.3 * wanted) return scaled;
        } catch (Throwable ignored) {
            // the size Bitwig gave is still readable
        }
        return base;
    }

    /** How wide a string is drawn: the font's own measure, unless it says nothing believable. */
    private static double drawnWidth(Hpk font, String text, double ascent) {
        double estimate = 0.62 * ascent * text.length();
        try {
            TextExtents extents = font.cfM(text);
            if (extents != null) {
                double measured = extents.cfM();
                if (measured > 0.4 * estimate && measured < 1.6 * estimate) return measured;
            }
        } catch (Throwable ignored) {
            // the estimate is close enough
        }
        return estimate;
    }

    /** How the grid fills the panel: as few columns as keep the cells a sensible shape. */
    private static final class Layout {
        int columns;
        int rows;
        double cellWidth;
        double cellHeight;
    }

    private Layout layout(int shown) {
        Layout layout = new Layout();
        double width = Math.max(1, Sxo() - 2 * eLY(PAD));
        double height = Math.max(1, yiX() - eLY(PAD) - header() - eLY(PAD));
        int chosen = Slots.row(); // a row of the size the settings name, or the shape that fits
        if (chosen > 0) {
            layout.columns = Math.max(1, Math.min(chosen, shown));
            layout.rows = (shown + layout.columns - 1) / layout.columns;
            layout.cellWidth = width / layout.columns;
            layout.cellHeight = height / layout.rows;
            return layout;
        }
        int limit = Math.max(1, Math.min(COLUMNS, shown));
        int best = 1;
        double bestCost = Double.MAX_VALUE;
        // Fill the panel both ways, and pick the column count whose cells come closest to the
        // shape a slot wants: wide enough for a name, tall enough to hit. Columns are tried from
        // one up, so a tie goes to the fewer columns, which means the larger cells.
        for (int columns = 1; columns <= limit; columns++) {
            int rows = (shown + columns - 1) / columns;
            double cellWidth = width / columns;
            double cellHeight = height / rows;
            double cost = Math.abs(Math.log((cellWidth / cellHeight) / CELL_SHAPE));
            if (cost < bestCost - 1e-9) {
                bestCost = cost;
                best = columns;
            }
        }
        layout.columns = best;
        layout.rows = (shown + best - 1) / best;
        layout.cellWidth = width / best;
        layout.cellHeight = height / layout.rows;
        return layout;
    }

    /** The line above the grid: how many slots are on show, and in what shape. */
    private void drawHeader(SYo g, Hpk font, iok text, int shown, Layout layout) {
        double ascent = font.cfM().cfM();
        double baseline = eLY(PAD) + ascent + eLY(2);
        double room = Sxo() - eLY(2 * PAD);
        g.cfM(eLY(PAD), baseline, title(shown, layout), text.cfM(0.85F));
        String clicks = clicks();
        if (headerLines == 1) {
            // Against the right edge, level with the title: the panel is wider than it is tall, and
            // the empty half of the header is the one place the clicks cost no room at all.
            g.cfM(eLY(PAD) + room - drawnWidth(font, clicks, ascent), baseline, clicks, text.cfM(0.5F));
        } else {
            g.cfM(eLY(PAD), baseline + ascent + eLY(4), fits(font, clicks, ascent, room), text.cfM(0.45F));
        }
    }

    /** What the panel is, in one line. */
    private static String title(int shown, Layout layout) {
        return "Quick Insert · " + shown + " slots · " + layout.columns + " × " + layout.rows;
    }

    /**
     * Which click does what, as it is set right now: the three gestures are a setting, and a setting
     * nobody can see is a setting nobody uses.
     */
    private static String clicks() {
        return "Map: " + Slots.gestureName(Slots.learnGesture())
               + "   Clear: " + Slots.gestureName(Slots.clearGesture())
               + "   Unmap: " + Slots.gestureName(Slots.forgetGesture());
    }

    /** Whether the clicks fit on the title's line, with a gap between them. */
    private boolean fitsBeside(Hpk font, int shown, Layout layout) {
        double ascent = font.cfM().cfM();
        double room = Sxo() - eLY(2 * PAD);
        return drawnWidth(font, title(shown, layout), ascent) + eLY(24)
               + drawnWidth(font, clicks(), ascent) <= room;
    }

    /** The room the header takes: one line, or two when the clicks had to wrap. */
    private double header() {
        return eLY(headerLines == 1 ? HEADER : HEADER_TWO);
    }

    /** Cuts text down to what a width holds, with an ellipsis: the header never runs off the panel. */
    private static String fits(Hpk font, String text, double ascent, double width) {
        if (width <= 0 || drawnWidth(font, text, ascent) <= width) return text;
        int cut = text.length();
        while (cut > 1 && drawnWidth(font, text.substring(0, cut) + "…", ascent) > width) cut -= 2;
        return text.substring(0, Math.max(1, cut)) + "…";
    }
    private static String fit(String name, int length) {
        return name.length() <= length ? name : name.substring(0, length - 1) + "\u2026";
    }

    @Override
    public drX MRY(eoW button, double x, double y, eoV mods, int clicks) {
        try {
            int slot = slotAt(x, y);
            if (slot <= 0) return null;
            // A pad is bound where the cell is, so learning happens where the cell is too: which
            // click that is comes from the settings, not from Bitwig's habits.
            if (matches(gestureFor(Click.Action.LEARN), button, mods)) {
                // The same click that starts learning leaves it, so a cell can be armed and left
                // without reaching for another way out.
                return new Click(slot, MidiBindings.learning() == slot ? Click.Action.CANCEL
                                                                       : Click.Action.LEARN);
            }
            if (matches(gestureFor(Click.Action.CLEAR), button, mods)) {
                return new Click(slot, Click.Action.CLEAR);
            }
            if (matches(gestureFor(Click.Action.FORGET), button, mods)) {
                return new Click(slot, Click.Action.FORGET);
            }
            if (button == eoW.cfM) return new Click(slot, Click.Action.INSERT); // eoW.cfM: the main button
            return null; // nothing else on a cell: no click is spent on a guess
        } catch (Throwable failure) {
            QuickInsertPanels.MOD.log("Quick Insert could not handle a click", failure);
            return null;
        }
    }

    /**
     * The click that does this on a cell, as the settings have it. Learn is tested first, so if two
     * roles were given the same click, learning wins — the one the other two are useless without.
     */
    private static int gestureFor(Click.Action action) {
        return switch (action) {
            case CLEAR -> Slots.clearGesture();
            case FORGET -> Slots.forgetGesture();
            default -> Slots.learnGesture();
        };
    }

    /** The modifier bits a click can carry that a gesture may ask for. */
    private static final int MODIFIER_BITS = 1 | 2 | 4 | 8; // Shift, Ctrl, Alt, Win

    /** Whether a click is this gesture: the same button, with exactly these modifiers held. */
    private static boolean matches(int gesture, eoW button, eoV mods) {
        if (button == null) return false;
        int held = mods == null ? 0 : mods.MIO & MODIFIER_BITS;
        if (held != Gestures.modifiers(gesture)) return false;
        return button == (Gestures.middle(gesture) ? eoW.MRY : eoW.Hnt);
    }

    /** The slot a point is in, or 0 outside the grid. */
    private int slotAt(double x, double y) {
        int shown = Slots.shown();
        Layout layout = layout(shown);
        double across = x - eLY(PAD);
        double down = y - eLY(PAD) - header();
        if (across < 0 || down < 0) return 0;
        int column = (int) Math.floor(across / layout.cellWidth);
        int row = (int) Math.floor(down / layout.cellHeight);
        if (column < 0 || column >= layout.columns || row < 0) return 0;
        int slot = row * layout.columns + column + 1;
        return slot <= shown ? slot : 0;
    }

    /**
     * A press on a cell: shows the cell as pressed, and inserts the slot when the mouse is
     * released. Inserting on the press stalls Bitwig: the mouse is still held, so the insertion
     * waits for a drag session that only ends with the release.
     */
    private final class Click extends drX {
        /** What a click is for: the four things a cell can be asked to do. */
        enum Action { INSERT, CLEAR, LEARN, CANCEL, FORGET }

        private final int slot;
        private final Action action;
        private boolean pressed;
        private boolean done;

        Click(int slot, Action action) {
            this.slot = slot;
            this.action = action;
        }

        @Override
        public void cfM(dJH press) {
            if (action != Action.INSERT) {
                // On the press, not on the release: emptying and binding have nothing to preview,
                // and waiting for the release made them feel unresponsive.
                actNow();
                return;
            }
            pressed = true;
            jbi(); // repaint: the cell is held
        }

        /** Empties the cell, or arms it, or takes its binding away, straight away. */
        private void actNow() {
            if (done) return;
            done = true;
            Slots.probe("panel " + action.name().toLowerCase(java.util.Locale.ROOT) + ": slot " + slot);
            try {
                switch (action) {
                    case CLEAR -> Slots.clear(slot);
                    case LEARN -> MidiBindings.learn(slot);
                    case CANCEL -> MidiBindings.cancel();
                    case FORGET -> MidiBindings.forget(slot);
                    case INSERT -> { }
                }
            } catch (Throwable failure) {
                QuickInsertPanels.MOD.log("Quick Insert could not " + action.name().toLowerCase(java.util.Locale.ROOT)
                                          + " slot " + slot, failure);
            }
            Slots.changed(); // the cells show the slots: forget the copy and redraw
            jbi();
        }

        @Override
        public void cfM(dJM move) {
            // A click, not a drag.
        }

        @Override
        public void cfM(dJI release) {
            pressed = false;
            jbi();
            // Bitwig's own release ends the mouse gesture. Without it the gesture stays active
            // until Bitwig gives up on it, and the window ignores the mouse meanwhile.
            super.cfM(release);
            if (action != Action.INSERT) return; // already done on the press
            if (done) return;
            done = true;
            Slots.probe("panel click: slot " + slot);
            Runnable insert = () -> {
                long started = System.nanoTime();
                try {
                    Slots.insertInto(window, slot);
                    Slots.probe("panel insert done: slot " + slot + " in "
                                + (System.nanoTime() - started) / 1_000_000 + " ms");
                } catch (Throwable failure) {
                    QuickInsertPanels.MOD.log("Quick Insert could not insert slot " + slot, failure);
                    Slots.probe("panel insert failed: slot " + slot + " after "
                                + (System.nanoTime() - started) / 1_000_000 + " ms: " + failure);
                }
            };
            try {
                // After this mouse event, not inside it: inserting while Bitwig still handles the
                // click stalls the UI until the click's gesture has timed out.
                if (dpN.cfM != null) dpN.cfM.runAtTheVeryEndOfCurrentEvent(insert);
                else insert.run();
            } catch (Throwable failure) {
                QuickInsertPanels.MOD.log("Quick Insert could not schedule slot " + slot, failure);
                insert.run();
            }
        }
        /** A cancel (Escape, or Bitwig ending the gesture): ends the gesture too. */
        @Override
        public void FzB() {
            pressed = false;
            jbi();
            super.FzB();
        }
    }
}

