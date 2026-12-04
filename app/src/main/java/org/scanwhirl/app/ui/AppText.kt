package org.scanwhirl.app.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit

/**
 * Every string on screen goes through here so the clip self-report can see it.
 *
 * The text is never constrained in height, never given a line limit and never
 * shortened: it wraps and its container grows.
 */
@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Tokens.COLOR_INK,
    fontSize: TextUnit = Tokens.SP_BODY,
    fontWeight: FontWeight = FontWeight.Normal,
) {
    val key = remember { ClipReport.newTextKey() }
    DisposableEffect(key) {
        onDispose { ClipReport.dropTextKey(key) }
    }
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(color = color, fontSize = fontSize, fontWeight = fontWeight),
        onTextLayout = { layout -> ClipReport.recordText(key, layout) },
    )
}
