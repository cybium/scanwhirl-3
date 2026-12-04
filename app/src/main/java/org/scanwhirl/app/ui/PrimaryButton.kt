package org.scanwhirl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
 * Full-width accent button. The disabled state loses its emphasis and always
 * carries a visible reason line underneath.
 */
@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledReason: String? = null,
) {
    val shape = RoundedCornerShape(Tokens.DP_R3)
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Tokens.DP_S6)
                .clip(shape)
                .background(if (enabled) Tokens.COLOR_ACCENT else Tokens.COLOR_SURFACE)
                .appClickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = Tokens.DP_S3, vertical = Tokens.DP_S2),
            contentAlignment = Alignment.Center,
        ) {
            AppText(
                text = label,
                color = if (enabled) Tokens.COLOR_ON_ACCENT else Tokens.COLOR_MUTED,
                fontSize = Tokens.SP_BODY,
                fontWeight = FontWeight.Medium,
            )
        }
        if (!enabled && disabledReason != null) {
            AppText(
                text = disabledReason,
                modifier = Modifier.padding(top = Tokens.DP_S1),
                color = Tokens.COLOR_MUTED,
                fontSize = Tokens.SP_CAPTION,
            )
        }
    }
}
