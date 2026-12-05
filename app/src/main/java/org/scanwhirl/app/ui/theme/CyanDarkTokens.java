package org.scanwhirl.app.ui.theme;

/**
 * LEAD-OWNED DATA (locked path). Cyan Dark: sampled from the 1.3.0 dark frames the owner approved
 * (calm dark teal, soft teal card borders, neutral grey card fill, bright cyan accent). Cyan accent matches the design file.
 */
public final class CyanDarkTokens {
    private CyanDarkTokens() {}

    public static final Palette PALETTE = build();

    private static Palette build() {
        Palette.B b = new Palette.B();
        b.id = "cyan-dark"; b.dark = true;
        b.bgTop = 0xFF0D2226; b.bgBottom = 0xFF0E1417;
        b.card = 0xFF171E22; b.cardBorder = 0xFF15393F;
        b.field = 0xFF161E21; b.fieldBorder = 0xFF5B7C86;
        b.chip = 0xFF161E21; b.chipBorder = 0xFF232C30; b.chipOn = 0xFF0B383E; b.chipOnBorder = 0xFF09626A;
        b.navFill = 0xFF161D20; b.navBorder = 0xFF123A3E;
        b.selected = 0xFF0B383E;
        b.ink = 0xFFF1F8F8; b.muted = 0xFFA3ADB5; b.accent = 0xFF00D7E6;
        b.primary = 0xFF00D7E6; b.onPrimary = 0xFF081517; b.discTop = 0xFF2EECF8; b.discBottom = 0xFF01CCDA;
        b.error = 0xFFFFB4AB;
        b.scrim = 0xA60B1720;
        b.paper = 0xFFEBF4F5; b.onPaper = 0xFF476B76;
        b.inverse = 0xFFF1F8F8; b.onInverse = 0xFF0D2226;
        b.divider = 0xFF15393F;
        return b.build();
    }
}
