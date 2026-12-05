package org.scanwhirl.app.ui.theme;

/**
 * LEAD-OWNED DATA (locked path). Cyan Light: from the ".app.light" styles of the design file (sea glass).
 * The main button keeps the same bright cyan as Dark with dark text on it; links and selected labels use the deeper teal (6:1 on the background).
 */
public final class CyanLightTokens {
    private CyanLightTokens() {}

    public static final Palette PALETTE = build();

    private static Palette build() {
        Palette.B b = new Palette.B();
        b.id = "cyan-light"; b.dark = false;
        b.bgTop = 0xFFF2F8F8; b.bgBottom = 0xFFF2F8F8;
        b.card = 0xFFFFFFFF; b.cardBorder = 0xFFCFDDDF;
        b.field = 0xFFE4EEEE; b.fieldBorder = 0xFF718B90;
        b.chip = 0xFFE4EEEE; b.chipBorder = 0xFFCFDDDF; b.chipOn = 0xFFC8E9EC; b.chipOnBorder = 0xFF006770;
        b.navFill = 0xFFF7FCFC; b.navBorder = 0xFF8CB1B5;
        b.selected = 0xFFC8E9EC;
        b.ink = 0xFF13292D; b.muted = 0xFF455F65; b.accent = 0xFF006770;
        b.primary = 0xFF00D7E6; b.onPrimary = 0xFF081517; b.discTop = 0xFF2EECF8; b.discBottom = 0xFF01CCDA;
        b.error = 0xFFA22B24;
        b.scrim = 0x7225332F;
        b.paper = 0xFFF5FAF8; b.onPaper = 0xFF455F65;
        b.inverse = 0xFF13292D; b.onInverse = 0xFFF2F8F8;
        b.divider = 0xFFCFDDDF;
        return b.build();
    }
}
