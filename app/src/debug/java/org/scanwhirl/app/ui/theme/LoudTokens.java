package org.scanwhirl.app.ui.theme;

/**
 * LEAD-OWNED DATA (locked path), DEBUG BUILDS ONLY. A deliberately garish palette used by the theme-swap gate: the app is opened in
 * this look and the gate fails if any old Cyan colour is still on the screen. It never ships (it lives in the debug source set).
 */
public final class LoudTokens {
    private LoudTokens() {}

    public static final Palette PALETTE = build();

    private static Palette build() {
        Palette.B b = new Palette.B();
        b.id = "loud"; b.dark = true;
        b.bgTop = 0xFF6A00A8; b.bgBottom = 0xFF3A0057;
        b.card = 0xFFB5F000; b.cardBorder = 0xFFFF7A00;
        b.field = 0xFFFFE600; b.fieldBorder = 0xFF0099FF;
        b.chip = 0xFFFF4DA6; b.chipBorder = 0xFF00FFA0; b.chipOn = 0xFFA060FF; b.chipOnBorder = 0xFF006B3C;
        b.navFill = 0xFFE6007A; b.navBorder = 0xFFFFB300;
        b.selected = 0xFF00CC66;
        b.ink = 0xFF000000; b.muted = 0xFF2B2B7A; b.accent = 0xFFFF2D2D;
        b.primary = 0xFFFF8A00; b.onPrimary = 0xFF000000; b.discTop = 0xFF00FFE0; b.discBottom = 0xFF0077FF;
        b.error = 0xFF8A0000;
        b.scrim = 0x99FF00FF;
        b.paper = 0xFFFFD0F0; b.onPaper = 0xFF2B2B7A;
        b.inverse = 0xFF2D2DFF; b.onInverse = 0xFFFFFF66;
        b.divider = 0xFF8A00FF;
        return b.build();
    }
}
