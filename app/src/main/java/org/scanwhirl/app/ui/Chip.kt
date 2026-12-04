package org.scanwhirl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import org.scanwhirl.app.R

/**
 * Selectable chip. The selected state is fill plus accent outline plus a check
 * icon, so it never relies on colour alone.
 */
@Composable
fun Chip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Tokens.DP_R1)
    val isSelected = selected
    Row(
        modifier = modifier
            .widthIn(min = Tokens.DP_TOUCH)
            .heightIn(min = Tokens.DP_S6)
            .clip(shape)
            .background(if (isSelected) Tokens.COLOR_SELECTED else Tokens.COLOR_PANEL)
            .then(
                if (isSelected) Modifier.border(Tokens.DP_STROKE, Tokens.COLOR_ACCENT, shape) else Modifier
            )
            .semantics { this.selected = isSelected }
            .appClickable(onClick = onClick)
            .padding(horizontal = Tokens.DP_S3, vertical = Tokens.DP_S2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSelected) {
            AppIcon(
                drawableRes = R.drawable.check,
                contentDescription = null,
                modifier = Modifier.padding(end = Tokens.DP_S1),
                tint = Tokens.COLOR_ACCENT,
            )
        }
        AppText(
            text = label,
            color = if (isSelected) Tokens.COLOR_INK else Tokens.COLOR_MUTED,
            fontSize = Tokens.SP_CAPTION,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}
