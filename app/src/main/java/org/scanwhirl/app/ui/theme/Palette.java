package org.scanwhirl.app.ui.theme;

/**
 * LEAD-OWNED DATA (locked path). One Palette = one set of colours for one look (for example Cyan Dark).
 * A look is pure data: a file such as CyanDarkTokens.java fills this in, and nothing else in the app contains a colour.
 * Colours are ARGB ints. Role names say what the colour is FOR, never what it looks like.
 */
public final class Palette {
    public final String id;
    public final boolean dark;
    /** Screen background: a vertical gradient from bgTop to bgBottom (equal values = flat). */
    public final int bgTop, bgBottom;
    /** Cards, list rows, sheets and dialogs: fill and the soft border. */
    public final int card, cardBorder;
    /** Text inputs ONLY: fill and the stronger outline (3:1 against the background). */
    public final int field, fieldBorder;
    /** Filter chips and pills: normal and selected. */
    public final int chip, chipBorder, chipOn, chipOnBorder;
    /** Floating bottom bar. */
    public final int navFill, navBorder;
    /** Selected row, selected nav item, pressed highlight base. */
    public final int selected;
    /** Text: main, secondary, and text/icons that carry the brand colour (links, selected labels, focus ring). */
    public final int ink, muted, accent;
    /** Fill of the main button, and the text/icon on it. The Scan disc is a vertical gradient from discTop to discBottom. */
    public final int primary, onPrimary, discTop, discBottom;
    /** Error text and error outlines. */
    public final int error;
    /** Dim layer behind sheets and dialogs. */
    public final int scrim;
    /** Page stage in the document viewer (the paper colour around a page image). */
    public final int paper;
    /** Glyphs drawn ON the paper colour (the placeholder page icon on a thumbnail): must be dark on a light paper. */
    public final int onPaper;
    /** Snackbar: fill and text. */
    public final int inverse, onInverse;
    /** Hairline dividers inside a card or sheet. */
    public final int divider;

    private Palette(B b) {
        id = b.id; dark = b.dark; bgTop = b.bgTop; bgBottom = b.bgBottom; card = b.card; cardBorder = b.cardBorder;
        field = b.field; fieldBorder = b.fieldBorder; chip = b.chip; chipBorder = b.chipBorder; chipOn = b.chipOn; chipOnBorder = b.chipOnBorder;
        navFill = b.navFill; navBorder = b.navBorder; selected = b.selected; ink = b.ink; muted = b.muted; accent = b.accent;
        primary = b.primary; onPrimary = b.onPrimary; discTop = b.discTop; discBottom = b.discBottom; error = b.error; scrim = b.scrim;
        paper = b.paper; onPaper = b.onPaper; inverse = b.inverse; onInverse = b.onInverse; divider = b.divider;
    }

    /** Filled in by the token files. */
    public static final class B {
        public String id;
        public boolean dark;
        public int bgTop, bgBottom, card, cardBorder, field, fieldBorder, chip, chipBorder, chipOn, chipOnBorder, navFill, navBorder, selected;
        public int ink, muted, accent, primary, onPrimary, discTop, discBottom, error, scrim, paper, onPaper, inverse, onInverse, divider;

        public Palette build() {
            return new Palette(this);
        }
    }
}
