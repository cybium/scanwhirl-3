package org.scanwhirl.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource

/**
 * One outline icon at [Tokens.DP_ICON], painted in a token colour.
 */
@Composable
fun AppIcon(
    drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Tokens.COLOR_INK,
) {
    Image(
        painter = painterResource(drawableRes),
        contentDescription = contentDescription,
        modifier = modifier.size(Tokens.DP_ICON),
        colorFilter = ColorFilter.tint(tint),
    )
}
