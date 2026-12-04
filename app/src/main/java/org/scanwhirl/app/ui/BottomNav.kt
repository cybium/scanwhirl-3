package org.scanwhirl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import org.scanwhirl.app.R

/**
 * Static bottom navigation: three text items and the round Scan button. Every
 * item is at least 48 dp by 48 dp.
 */
@Composable
fun BottomNav(
    onLibrary: () -> Unit,
    onTools: () -> Unit,
    onScan: () -> Unit,
    onMe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Tokens.DP_R2))
            .background(Tokens.COLOR_PANEL)
            .padding(horizontal = Tokens.DP_S1, vertical = Tokens.DP_S1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavLabel(
            label = stringResource(R.string.nav_library),
            modifier = Modifier.weight(1f),
            onClick = onLibrary,
        )
        NavLabel(
            label = stringResource(R.string.nav_tools),
            modifier = Modifier.weight(1f),
            onClick = onTools,
        )
        Box(
            modifier = Modifier
                .padding(horizontal = Tokens.DP_S1)
                .size(Tokens.DP_S6)
                .clip(CircleShape)
                .background(Tokens.COLOR_ACCENT)
                .appClickable(onClick = onScan),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                drawableRes = R.drawable.scan,
                contentDescription = stringResource(R.string.nav_scan),
                tint = Tokens.COLOR_ON_ACCENT,
            )
        }
        NavLabel(
            label = stringResource(R.string.nav_me),
            modifier = Modifier.weight(1f),
            onClick = onMe,
        )
    }
}

@Composable
private fun NavLabel(
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = Tokens.DP_TOUCH)
            .clip(RoundedCornerShape(Tokens.DP_R1))
            .appClickable(onClick = onClick)
            .padding(horizontal = Tokens.DP_S1),
        contentAlignment = Alignment.Center,
    ) {
        AppText(
            text = label,
            fontSize = Tokens.SP_MICRO,
            fontWeight = FontWeight.Medium,
        )
    }
}
