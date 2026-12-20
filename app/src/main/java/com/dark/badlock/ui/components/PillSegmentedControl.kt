package com.dark.badlock.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dark.badlock.ui.theme.BadlockThemeTokens
import kotlin.math.roundToInt

private val TrackShape = RoundedCornerShape(percent = 50)
private val PillShape = RoundedCornerShape(percent = 50)
private val TRACK_PADDING = 3.5.dp
private val LABEL_VERTICAL_PADDING = 7.dp

/**
 * BitChord-style segmented control with a continuous squircle track and a spring-animated
 * lifted pill indicator.
 */
@Composable
fun PillSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = BadlockThemeTokens.colors
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val trackColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.06f)
    }
    val pillColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.White
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(TrackShape)
            .background(trackColor)
            .border(GLASS_EDGE_WIDTH, colors.borderSubtle, TrackShape)
            .padding(TRACK_PADDING),
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat()
        val segmentWidthPx = totalWidthPx / options.size
        val segmentWidthDp = with(density) { segmentWidthPx.toDp() }
        val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)

        val pillOffsetPx by animateFloatAsState(
            targetValue = safeSelected * segmentWidthPx,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "segmentedPillOffset",
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            // Animated sliding pill read during layout so zero recompositions happen per frame
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, innerConstraints ->
                        val w = segmentWidthPx.roundToInt().coerceAtLeast(1)
                        val placeable = measurable.measure(Constraints.fixed(w, innerConstraints.maxHeight))
                        layout(innerConstraints.maxWidth, innerConstraints.maxHeight) {
                            placeable.place(IntOffset(pillOffsetPx.roundToInt(), 0))
                        }
                    }
                    .clip(PillShape)
                    .background(pillColor)
                    .border(
                        GLASS_EDGE_WIDTH,
                        if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f),
                        PillShape,
                    ),
            )

            options.forEachIndexed { index, label ->
                val isSelected = index == safeSelected
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                placeable.place((index * segmentWidthPx).roundToInt(), 0)
                            }
                        }
                        .width(segmentWidthDp)
                        .clip(PillShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                        ) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            }
                        }
                        .padding(vertical = LABEL_VERTICAL_PADDING),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
