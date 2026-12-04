package org.scanwhirl.app.ui;

import android.content.Context;
import android.util.TypedValue;
import android.widget.TextView;

/**
 * The single token file for the ADR-01 toolkit gallery (toolkit A, Java + views).
 * Every colour, size, spacing and radius used by any other file comes from here.
 */
public final class Tokens {

    private Tokens() {
    }

    // Palette: Cyan Dark.
    public static final int COLOR_BG = 0xFF0B171E;
    public static final int COLOR_PANEL = 0xFF13242D;
    public static final int COLOR_SURFACE = 0xFF1B303A;
    public static final int COLOR_INK = 0xFFF1F8F8;
    public static final int COLOR_MUTED = 0xFFA9C0C5;
    public static final int COLOR_ACCENT = 0xFF60E2EE;
    public static final int COLOR_ON_ACCENT = 0xFF092A31;
    public static final int COLOR_OUTLINE = 0xFF5B7C86;
    public static final int COLOR_SELECTED = 0xFF103B48;
    public static final int COLOR_ERROR = 0xFFFFB4AB;
    public static final int COLOR_SCRIM = 0xA60B1720;
    public static final int COLOR_TRANSPARENT = 0x00000000;

    // Type scale in sp.
    public static final float SP_MICRO = 11f;
    public static final float SP_CAPTION = 12f;
    public static final float SP_BODY = 14f;
    public static final float SP_ROW = 15f;
    public static final float SP_SHEET_TITLE = 18f;
    public static final float SP_TITLE = 20f;
    public static final float SP_DISPLAY = 24f;

    // Spacing, touch target, radii and strokes in dp.
    public static final float DP_0 = 0f;
    public static final float DP_S1 = 4f;
    public static final float DP_S2 = 8f;
    public static final float DP_S3 = 16f;
    public static final float DP_S4 = 24f;
    public static final float DP_S5 = 32f;
    public static final float DP_S6 = 48f;
    public static final float DP_TOUCH = 48f;
    public static final float DP_R1 = 8f;
    public static final float DP_R2 = 12f;
    public static final float DP_R3 = 16f;
    public static final float DP_R4 = 24f;
    public static final float DP_STROKE = 2f;
    public static final float DP_ICON_STROKE = 1.75f;
    public static final float DP_ICON = 24f;

    /** The one place in the app that converts a dp token into pixels. */
    public static int dpPx(Context context, float dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    /** Applies an SP token to a text view; never a raw number. */
    public static void applyTextSize(TextView view, float sp) {
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }
}
