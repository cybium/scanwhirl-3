package org.scanwhirl.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import org.scanwhirl.app.R

/**
 * Back arrow with a 48 dp hit area and the screen title. The back arrow leaves
 * the screen; there is no close glyph.
 */
@Composable
fun TopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(Tokens.DP_TOUCH)
                .clip(RoundedCornerShape(Tokens.DP_R1))
                .appClickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                drawableRes = R.drawable.arrow_back,
                contentDescription = stringResource(R.string.back),
                tint = Tokens.COLOR_INK,
            )
        }
        AppText(
            text = title,
            modifier = Modifier
                .weight(1f)
                .padding(start = Tokens.DP_S2),
            fontSize = Tokens.SP_TITLE,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
