package org.scanwhirl.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Cyan Dark design tokens for the component gallery.
 *
 * This is the only Kotlin file that writes colours, type sizes, spacing,
 * radii or stroke widths as numbers. Every other file refers to a member of
 * this object.
 */
object Tokens {

    // Palette
    val COLOR_BG: Color = Color(0xFF0B171E)
    val COLOR_PANEL: Color = Color(0xFF13242D)
    val COLOR_SURFACE: Color = Color(0xFF1B303A)
    val COLOR_INK: Color = Color(0xFFF1F8F8)
    val COLOR_MUTED: Color = Color(0xFFA9C0C5)
    val COLOR_ACCENT: Color = Color(0xFF60E2EE)
    val COLOR_ON_ACCENT: Color = Color(0xFF092A31)
    val COLOR_OUTLINE: Color = Color(0xFF5B7C86)
    val COLOR_SELECTED: Color = Color(0xFF103B48)
    val COLOR_ERROR: Color = Color(0xFFFFB4AB)
    val COLOR_SCRIM: Color = Color(0xA60B1720)

    // Type scale
    val SP_MICRO = 11.sp
    val SP_CAPTION = 12.sp
    val SP_BODY = 14.sp
    val SP_ROW = 15.sp
    val SP_SHEET_TITLE = 18.sp
    val SP_TITLE = 20.sp
    val SP_DISPLAY = 24.sp

    // Spacing and sizes
    val DP_0 = 0.dp
    val DP_S1 = 4.dp
    val DP_S2 = 8.dp
    val DP_S3 = 16.dp
    val DP_S4 = 24.dp
    val DP_S5 = 32.dp
    val DP_S6 = 48.dp
    val DP_TOUCH = 48.dp

    // Radii
    val DP_R1 = 8.dp
    val DP_R2 = 12.dp
    val DP_R3 = 16.dp
    val DP_R4 = 24.dp

    // Strokes and icons
    val DP_STROKE = 2.dp
    val DP_ICON_STROKE = 1.75.dp
    val DP_ICON = 24.dp
}
