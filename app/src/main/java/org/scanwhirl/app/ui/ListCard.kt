package org.scanwhirl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
 * A document row: thumbnail placeholder, wrapping name, muted meta line and a
 * 48 dp overflow button. The card grows with the name.
 */
@Composable
fun ListCard(
    name: String,
    meta: String,
    onOverflow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Tokens.DP_R2)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Tokens.COLOR_PANEL)
            .border(Tokens.DP_STROKE, Tokens.COLOR_OUTLINE, shape)
            .padding(Tokens.DP_S2),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(Tokens.DP_S6)
                .clip(RoundedCornerShape(Tokens.DP_R1))
                .background(Tokens.COLOR_SURFACE),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Tokens.DP_S2),
        ) {
            AppText(
                text = name,
                fontSize = Tokens.SP_ROW,
                fontWeight = FontWeight.SemiBold,
            )
            AppText(
                text = meta,
                modifier = Modifier.padding(top = Tokens.DP_S1),
                color = Tokens.COLOR_MUTED,
                fontSize = Tokens.SP_CAPTION,
            )
        }
        Box(
            modifier = Modifier
                .size(Tokens.DP_TOUCH)
                .clip(RoundedCornerShape(Tokens.DP_R1))
                .appClickable(onClick = onOverflow),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                drawableRes = R.drawable.more_vert,
                contentDescription = stringResource(R.string.more_actions),
                tint = Tokens.COLOR_MUTED,
            )
        }
    }
}
