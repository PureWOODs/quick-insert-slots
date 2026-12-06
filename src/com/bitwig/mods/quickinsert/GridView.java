package com.bitwig.mods.quickinsert;

import java.text.BreakIterator;
import java.util.Locale;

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

    private static final String[] NUMBERS = new String[Slots.COUNT];

    static {
        for (int i = 0; i < NUMBERS.length; i++) NUMBERS[i] = String.format(Locale.ROOT, "%02d", i + 1);
    }

    private aBW window;

    /** The count last drawn, so the log says when the grid changed shape and nothing else. */
    private int cachedShown = -1;

    private volatile PanelLayout panelLayout;
    private record PanelLayout(long width, long height, Hpk baseFont, Hpk font, Slots.ViewOptions options, int shown,
                               Layout cells, int headerLines, double header, String title, String clicks,
                               double clicksX) {}
    private record CellText(PanelLayout panel, String label, String name, double labelWidth, String fittedName) {}
    private final CellText[] cellText = new CellText[Slots.COUNT];

    /** Redraws when a slot changes: something may have been stored, emptied or renamed elsewhere. */
    private final Runnable onSlotsChanged = this::jbi;

    private GridView() {
    }

    static GridView create(ViewContext context) {
        GridView view = new GridView();
        view.window = context.window() instanceof aBW project ? project : null;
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
        window = null;
        super.iy_();
    }

    @Override
    public void cfM(duG window) {
        panelLayout = null;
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
        PanelLayout panel = panelLayout();
        Hpk font = panel.font();
        iok text = e3y().cfM(this);
        double ascent = font.cfM().cfM();
        g.qoU(); // save
        try {
            paintCells(g, panel, text, ascent);
        } finally {
            g.ucQ(); // restore even if a widget or setting throws during painting
        }
    }

    private void paintCells(SYo g, PanelLayout panel, iok text, double ascent) {
        Hpk font = panel.font();
        g.cfM(font);
        eeY background = jl_().BAa().cfM("Grey 1");
        if (background != null) {
            g.MRY(0, 0, Sxo(), yiX());
            g.Hnt(background.cfM(this));
            g.wGc();
        }
        int shown = panel.shown();
        Layout layout = panel.cells();
        if (shown != cachedShown) {
            cachedShown = shown;
            Slots.probe("panel painted with " + shown + " slots, " + layout.columns + "x" + layout.rows
                        + ", size " + Sxo() + "x" + yiX());
        }
        Slots.Slot[] slots = Slots.slots();
        double baseline = eLY(PAD) + ascent + eLY(2);
        g.cfM(eLY(PAD), baseline, panel.title(), text.cfM(0.85F));
        if (panel.headerLines() == 2) baseline += ascent + eLY(4);
        g.cfM(panel.clicksX(), baseline, panel.clicks(), text.cfM(0.5F));
        int learningSlot = MidiBindings.learning();
        for (int index = 0; index < shown; index++) {
            int column = index % layout.columns;
            int row = index / layout.columns;
            double x = eLY(PAD) + column * layout.cellWidth;
            double y = eLY(PAD) + panel.header() + row * layout.cellHeight;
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
            g.cfM(x + eLY(8), y + ascent + eLY(5), NUMBERS[index],
                  text.cfM(filled ? 1F : 0.35F));
            boolean learning = learningSlot == index + 1;
            String label = learning ? "map\u2026" : MidiBindings.describe(index + 1);
            CellText measured = cellText[index];
            if (measured == null || measured.panel() != panel || !measured.label().equals(label)
                    || !measured.name().equals(slot.name)) {
                measured = new CellText(panel, label, slot.name,
                        label.isEmpty() ? 0 : drawnWidth(font, label, ascent),
                        fits(font, slot.name, ascent, width - eLY(16)));
                cellText[index] = measured;
            }
            if (!label.isEmpty()) {
                // Against the cell's right edge: the binding belongs to the cell, not to the name on
                // the line below it, and a short dim string on the right reads that way.
                double right = x + width - eLY(6);
                double left = right - measured.labelWidth();
                if (left > x + eLY(30)) { // clear of the slot number in the corner
                    g.cfM(left, y + ascent + eLY(5), label, text.cfM(learning ? 0.95F : 0.45F));
                }
            }
            if (!slot.name.isEmpty() && height > ascent + eLY(28)) {
                g.cfM(x + eLY(8), y + ascent + eLY(24),
                      measured.fittedName(), text.cfM(filled ? 0.7F : 0.3F));
            }
        }
    }

    /**
     * The panel's text: Bitwig's own font for a widget of this size, at the size the settings ask
     * for. A larger font is a style of its own — the family and weight carried over, the size scaled
     * — so the zoom never touches Bitwig's shared font.
     */
    private Hpk font(Hpk base, int zoom) {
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

    private Layout layout(int shown, int chosen, double header) {
        Layout layout = new Layout();
        double width = Math.max(1, Sxo() - 2 * eLY(PAD));
        double height = Math.max(1, yiX() - eLY(PAD) - header - eLY(PAD));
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

    private PanelLayout panelLayout() {
        long width = Sxo();
        long height = yiX();
        int shown = Slots.shown();
        Slots.ViewOptions options = Slots.viewOptions();
        Hpk base = kI_().cfM(MrC(), this);
        PanelLayout existing = panelLayout;
        if (existing != null && existing.width() == width && existing.height() == height
                && existing.shown() == shown && existing.options() == options && existing.baseFont() == base) {
            return existing;
        }
        Hpk font = font(base, options.zoom());
        double ascent = font.cfM().cfM();
        double room = Sxo() - eLY(2 * PAD);
        String clicks = "Map: " + Slots.gestureName(options.learn())
                + "   Clear: " + Slots.gestureName(options.clear())
                + "   Unmap: " + Slots.gestureName(options.forget());
        double clicksWidth = drawnWidth(font, clicks, ascent);
        double header = eLY(HEADER);
        Layout cells = layout(shown, options.row(), header);
        String title = title(shown, cells);
        int lines = 1;
        double clicksX = eLY(PAD) + room - clicksWidth;
        if (drawnWidth(font, title, ascent) + eLY(24) + clicksWidth > room) {
            lines = 2;
            header = eLY(HEADER_TWO);
            cells = layout(shown, options.row(), header);
            title = title(shown, cells);
            clicks = fits(font, clicks, ascent, room);
            clicksX = eLY(PAD);
        }
        PanelLayout updated = new PanelLayout(width, height, base, font, options, shown,
                cells, lines, header, fits(font, title, ascent, room), clicks, clicksX);
        panelLayout = updated;
        return updated;
    }

    /** What the panel is, in one line. */
    private static String title(int shown, Layout layout) {
        return "Quick Insert · " + shown + " slots · " + layout.columns + " × " + layout.rows;
    }

    /** Fit measured text at grapheme boundaries. Measurement is cached until the text or layout changes. */
    private static String fits(Hpk font, String text, double ascent, double width) {
        if (width <= 0 || text.isEmpty()) return "";
        if (drawnWidth(font, text, ascent) <= width) return text;
        if (drawnWidth(font, "…", ascent) > width) return "";
        BreakIterator boundaries = BreakIterator.getCharacterInstance(Locale.ROOT);
        boundaries.setText(text);
        int low = 0;
        int high = text.length();
        while (high - low > 1) {
            int mid = boundaries.preceding((low + high) / 2 + 1);
            if (mid <= low) mid = boundaries.following(low);
            if (mid >= high || mid == BreakIterator.DONE) break;
            if (drawnWidth(font, text.substring(0, mid) + "…", ascent) <= width) low = mid;
            else high = mid;
        }
        return text.substring(0, low) + "…";
    }

    @Override
    public drX MRY(eoW button, double x, double y, eoV mods, int clicks) {
        try {
            PanelLayout panel = panelLayout();
            int slot = slotAt(panel, x, y);
            if (slot <= 0) return null;
            // A pad is bound where the cell is, so learning happens where the cell is too: which
            // click that is comes from the settings, not from Bitwig's habits.
            if (matches(panel.options().learn(), button, mods)) {
                // The same click that starts learning leaves it, so a cell can be armed and left
                // without reaching for another way out.
                return new Click(slot, MidiBindings.learning() == slot ? Click.Action.CANCEL
                                                                       : Click.Action.LEARN);
            }
            if (matches(panel.options().clear(), button, mods)) {
                return new Click(slot, Click.Action.CLEAR);
            }
            if (matches(panel.options().forget(), button, mods)) {
                return new Click(slot, Click.Action.FORGET);
            }
            if (button == eoW.cfM) return new Click(slot, Click.Action.INSERT); // eoW.cfM: the main button
            return null; // nothing else on a cell: no click is spent on a guess
        } catch (RuntimeException | AssertionError failure) {
            QuickInsertPanels.MOD.log("Quick Insert could not handle a click", failure);
            Slots.error("Quick Insert: could not handle this click");
            return null;
        }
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
    private int slotAt(PanelLayout panel, double x, double y) {
        Layout layout = panel.cells();
        double across = x - eLY(PAD);
        double down = y - eLY(PAD) - panel.header();
        if (across < 0 || down < 0) return 0;
        int column = (int) Math.floor(across / layout.cellWidth);
        int row = (int) Math.floor(down / layout.cellHeight);
        if (column >= layout.columns || row >= layout.rows) return 0;
        if (across - column * layout.cellWidth >= Math.max(1, layout.cellWidth - eLY(GAP))
                || down - row * layout.cellHeight >= Math.max(1, layout.cellHeight - eLY(GAP))) return 0;
        int slot = row * layout.columns + column + 1;
        return slot <= panel.shown() ? slot : 0;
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
            } catch (RuntimeException | AssertionError failure) {
                Slots.error("Quick Insert: could not " + action.name().toLowerCase(Locale.ROOT)
                            + " slot " + slot + " (" + failure + ")");
            }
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
            aBW target = window;
            Runnable insert = () -> {
                try {
                    Slots.insertInto(target, slot);
                } catch (RuntimeException | AssertionError failure) {
                    Slots.error("Quick Insert: slot " + slot + " failed (" + failure + ")");
                }
            };
            try {
                // After this mouse event, not inside it: inserting while Bitwig still handles the
                // click stalls the UI until the click's gesture has timed out.
                if (dpN.cfM != null) dpN.cfM.runAtTheVeryEndOfCurrentEvent(insert); // GUI dispatcher
                else Slots.error("Quick Insert: the project window is shutting down");
            } catch (RuntimeException | AssertionError failure) {
                Slots.error("Quick Insert: could not schedule slot " + slot + " (" + failure + ")");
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

