package org.scanwhirl.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity

/**
 * The only way a control becomes clickable.
 *
 * It records the size the element actually measured, in dp, so the 48 dp
 * self-report can flag real shortfalls. No extra minimum-size padding is added
 * here: the number that is reported is the number that is laid out.
 */
@Composable
fun Modifier.appClickable(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val key = remember { ClipReport.newTargetKey() }
    val density = LocalDensity.current
    DisposableEffect(key) {
        onDispose { ClipReport.dropTargetKey(key) }
    }
    return this
        .onSizeChanged { size ->
            ClipReport.recordTarget(
                key = key,
                width = with(density) { size.width.toDp() },
                height = with(density) { size.height.toDp() },
            )
        }
        .clickable(enabled = enabled, onClick = onClick)
}
