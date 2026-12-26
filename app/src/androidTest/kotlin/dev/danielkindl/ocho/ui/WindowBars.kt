package dev.danielkindl.ocho.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Gives [content] the system bars of a window of its own shape.
 *
 * A forced size shrinks the density but keeps the insets of the real window in pixels,
 * so the portrait bars of the phone would take half the height of a landscape window.
 */
@Composable
internal fun WithSystemBars(landscape: Boolean, content: @Composable () -> Unit) {
    val bars = if (landscape) {
        PaddingValues(top = 24.dp, end = 48.dp)
    } else {
        PaddingValues(top = 24.dp, bottom = 48.dp)
    }
    Box(Modifier.consumeWindowInsets(WindowInsets.safeDrawing).padding(bars)) { content() }
}
