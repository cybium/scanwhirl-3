package org.scanwhirl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight

/**
 * One icon + label row inside [BottomSheet].
 */
data class SheetItem(
    val iconRes: Int,
    val label: String,
)

/**
 * Modal bottom sheet with a scrim, a drag handle and a token-styled container.
 * There is no close glyph and no dismiss button: the scrim tap and system Back
 * dismiss it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    title: String,
    items: List<SheetItem>,
    onItemClick: (SheetItem) -> Unit,
    onDismissRequest: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Tokens.COLOR_PANEL,
        contentColor = Tokens.COLOR_INK,
        scrimColor = Tokens.COLOR_SCRIM,
        shape = RoundedCornerShape(topStart = Tokens.DP_R4, topEnd = Tokens.DP_R4),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = Tokens.DP_S2, bottom = Tokens.DP_S2)
                    .size(width = Tokens.DP_S6, height = Tokens.DP_S1)
                    .clip(RoundedCornerShape(Tokens.DP_R1))
                    .background(Tokens.COLOR_OUTLINE),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Tokens.DP_S3)
                .padding(bottom = Tokens.DP_S4),
            verticalArrangement = Arrangement.spacedBy(Tokens.DP_S1),
        ) {
            AppText(
                text = title,
                modifier = Modifier.padding(bottom = Tokens.DP_S2),
                fontSize = Tokens.SP_SHEET_TITLE,
                fontWeight = FontWeight.SemiBold,
            )
            items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Tokens.DP_S6)
                        .clip(RoundedCornerShape(Tokens.DP_R2))
                        .appClickable(onClick = { onItemClick(item) })
                        .padding(horizontal = Tokens.DP_S2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(
                        drawableRes = item.iconRes,
                        contentDescription = null,
                        tint = Tokens.COLOR_ACCENT,
                    )
                    AppText(
                        text = item.label,
                        modifier = Modifier.padding(start = Tokens.DP_S3),
                        fontSize = Tokens.SP_BODY,
                    )
                }
            }
        }
    }
}
