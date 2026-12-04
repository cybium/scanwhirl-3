package org.scanwhirl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * Modal choice dialog. The button that commits is named for what it does and
 * the destructive one is in the error colour.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    dismissLabel: String,
    confirmLabel: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(Tokens.DP_R4))
                .background(Tokens.COLOR_PANEL)
                .padding(Tokens.DP_S4),
            verticalArrangement = Arrangement.spacedBy(Tokens.DP_S2),
        ) {
            AppText(
                text = title,
                fontSize = Tokens.SP_SHEET_TITLE,
                fontWeight = FontWeight.SemiBold,
            )
            AppText(
                text = body,
                color = Tokens.COLOR_MUTED,
                fontSize = Tokens.SP_BODY,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Tokens.DP_S2),
                horizontalArrangement = Arrangement.spacedBy(Tokens.DP_S2),
            ) {
                DialogAction(
                    label = dismissLabel,
                    color = Tokens.COLOR_INK,
                    modifier = Modifier.weight(1f),
                    onClick = onDismissRequest,
                )
                DialogAction(
                    label = confirmLabel,
                    color = Tokens.COLOR_ERROR,
                    modifier = Modifier.weight(1f),
                    onClick = onConfirm,
                )
            }
        }
    }
}

@Composable
private fun DialogAction(
    label: String,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = Tokens.DP_TOUCH)
            .clip(RoundedCornerShape(Tokens.DP_R1))
            .appClickable(onClick = onClick)
            .padding(horizontal = Tokens.DP_S2, vertical = Tokens.DP_S2),
        contentAlignment = Alignment.Center,
    ) {
        AppText(
            text = label,
            color = color,
            fontSize = Tokens.SP_BODY,
            fontWeight = FontWeight.Medium,
        )
    }
}
