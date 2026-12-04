package org.scanwhirl.app.ui.theme;

import android.content.Context;
import android.util.TypedValue;

/**
 * LEAD-OWNED DATA (locked path). Every size, text size and radius in the app. Source: 05_DESIGN_TOKENS.md.
 * Nothing outside the theme folder may contain a dp or sp number: it asks for a name from here.
 * Grid: 8 dp, with 4 dp only between an icon and its label. Side inset 16 dp. Every tap target at least 48 dp.
 */
public final class Tokens {
    private Tokens() {}

    // ---- spacing (dp) ----
    public static final float DP_SPACE_HALF = 4;   // icon-to-label gaps only
    public static final float DP_SPACE_1 = 8;
    public static final float DP_SPACE_1_5 = 12;   // padding inside a card, gap between a thumbnail and its text
    public static final float DP_SPACE_2 = 16;
    public static final float DP_SPACE_3 = 24;
    public static final float DP_SPACE_4 = 32;
    public static final float DP_SPACE_5 = 48;
    public static final float DP_INSET = 16;       // left and right edge of every screen

    // ---- touch and icon sizes (dp) ----
    public static final float DP_TARGET = 48;      // minimum tap target, width and height
    public static final float DP_ICON = 24;
    public static final float DP_LOGO = 32;        // in-app logo height
    public static final float DP_THUMB_W = 48;     // document thumbnail on a list card
    public static final float DP_THUMB_H = 64;
    public static final float DP_CARD_MIN = 72;    // list card minimum height (it grows with the text)
    public static final float DP_DISC = 64;        // Scan disc diameter
    public static final float DP_NAV = 64;         // floating bottom bar height
    public static final float DP_DISC_LIFT = 16;   // how far the Scan disc rises above the top edge of the bar
    public static final float DP_PREVIEW_MIN = 288; // document preview stage: minimum height (it grows)
    public static final float DP_TILE_H = 144;      // before/after comparison picture
    public static final float DP_HANDLE_W = 32;    // sheet grab handle
    public static final float DP_HANDLE_H = 4;

    // ---- lines (dp) ----
    public static final float DP_HAIRLINE = 1;     // soft borders and dividers
    public static final float DP_FOCUS = 2;        // focus ring and selected outline
    public static final float DP_ICON_STROKE = 1.75f;

    // ---- corner radius (dp) ----
    public static final float DP_R1 = 8;
    public static final float DP_R2 = 12;          // cards, rows
    public static final float DP_R3 = 16;          // buttons
    public static final float DP_R4 = 24;          // sheet top corners
    public static final float DP_R_FULL = 96;      // pills and discs: larger than half any height, so it always rounds fully

    // ---- text (sp): the only sizes allowed ----
    public static final float SP_DISPLAY = 24;     // big numbers, empty-state hero
    public static final float SP_TITLE = 20;       // screen title in the top bar
    public static final float SP_SHEET_TITLE = 18; // sheet and section titles
    public static final float SP_BODY_STRONG = 15; // document name, row titles
    public static final float SP_BODY = 14;        // buttons, body copy, field text
    public static final float SP_CAPTION = 12;     // meta lines, chips
    public static final float SP_MICRO = 11;       // nav labels, badges

    // ---- typeface: Roboto only (system) ----
    public static final String FONT_REGULAR = "sans-serif";
    public static final String FONT_MEDIUM = "sans-serif-medium";

    // ---- not a theme colour: the white a PDF page is drawn on when a picture is turned into a page ----
    public static final int PAGE_WHITE = 0xFFFFFFFF;

    // ---- state strength ----
    public static final float ALPHA_DISABLED = 0.38f;
    public static final float ALPHA_PRESSED = 0.12f;

    /** dp to pixels for this screen. The only place in the app that does density maths. */
    public static int px(Context c, float dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, c.getResources().getDisplayMetrics()));
    }
}
