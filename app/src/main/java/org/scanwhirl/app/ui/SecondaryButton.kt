package org.scanwhirl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight

/**
 * Outlined button with the same size and shape as [PrimaryButton].
 */
@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Tokens.DP_R3)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Tokens.DP_S6)
            .clip(shape)
            .background(Tokens.COLOR_BG)
            .border(Tokens.DP_STROKE, Tokens.COLOR_OUTLINE, shape)
            .appClickable(onClick = onClick)
            .padding(horizontal = Tokens.DP_S3, vertical = Tokens.DP_S2),
        contentAlignment = Alignment.Center,
    ) {
        AppText(
            text = label,
            color = Tokens.COLOR_INK,
            fontSize = Tokens.SP_BODY,
            fontWeight = FontWeight.Medium,
        )
    }
}
