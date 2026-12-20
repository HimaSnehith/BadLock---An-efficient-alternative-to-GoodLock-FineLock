package com.dark.badlock.ui.components

import androidx.compose.animation.core.EaseInCubic
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private const val FADE_STOPS = 16
private val BOTTOM_FADE_HEIGHT = 128.dp
private val GESTURE_BAR_FLOOR = 14.dp

/** Safe bottom inset for floating glass bars even when the gesture hint is hidden. */
val floatingBarInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.union(WindowInsets(bottom = GESTURE_BAR_FLOOR))

/**
 * 16-stop eased cubic fade scrim anchored behind the floating liquid glass dock,
 * adapted from BitChord. Eliminates gradient banding and keeps GPU cost negligible.
 */
@Composable
fun BottomFadeScrim(
    pageColor: Color,
    modifier: Modifier = Modifier,
) {
    val bottomInset = floatingBarInsets.asPaddingValues().calculateBottomPadding()
    val brush = remember(pageColor) {
        Brush.verticalGradient(
            colorStops = Array(FADE_STOPS) { i ->
                val t = i / (FADE_STOPS - 1f)
                t to pageColor.copy(alpha = EaseInCubic.transform(t))
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bottomInset + BOTTOM_FADE_HEIGHT)
            .background(brush),
    )
}
