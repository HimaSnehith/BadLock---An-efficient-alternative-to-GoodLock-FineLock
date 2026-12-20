package com.dark.badlock.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.dark.badlock.ui.components.backdrop.Backdrop
import com.dark.badlock.ui.components.backdrop.drawBackdrop
import com.dark.badlock.ui.components.backdrop.effects.blur
import com.dark.badlock.ui.components.backdrop.effects.colorControls
import com.dark.badlock.ui.components.backdrop.effects.lens
import com.dark.badlock.ui.components.backdrop.highlight.Highlight
import com.dark.badlock.ui.components.backdrop.highlight.HighlightElement
import com.dark.badlock.ui.components.backdrop.internal.ShapeProvider
import com.dark.badlock.ui.components.backdrop.shadow.Shadow

/** The backdrop content layer sampled by liquid glass controls. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Whether the device supports real-time RenderEffect liquid glass (Android 12+). */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

private const val VIBRANCY = 1f
private const val BLUR_RADIUS_DP = 10f
private const val LENS_HEIGHT = 0.45f
private const val LENS_AMOUNT = 0.45f
private const val LENS_MAX_DP = 44f
private const val DARK_SURFACE_OPACITY = 0.46f
private const val LIGHT_SURFACE_OPACITY = 0.56f
private const val GLASS_RESOLUTION_SCALE = 0.33f

val GLASS_EDGE_WIDTH = 0.6.dp

@Composable
fun glassEdgeColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.Black.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.12f)
    }

@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFF0A0A0D) else Color.White

@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.86f)
    } else {
        Color.White.copy(alpha = 0.15f)
    }

/**
 * Full real-time liquid glass surface sampling [LocalAppBackdrop] with vibrancy,
 * blur, AGSL lens refraction (Android 13+), directional specular rim highlight,
 * and soft shadow. Falls back gracefully to a frosted translucent surface on API < 31.
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
    useLens: Boolean = true,
): Modifier {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val defaultTint = if (isLight) {
        Color(0xFFF9FAFC).copy(alpha = LIGHT_SURFACE_OPACITY)
    } else {
        Color(0xFF14161D).copy(alpha = DARK_SURFACE_OPACITY)
    }
    val tint = surfaceTint ?: defaultTint
    val backdrop = LocalAppBackdrop.current

    if (!isGlassSupported() || backdrop == null) {
        val fallbackTint = if (isLight) {
            Color(0xFFF8F9FC).copy(alpha = 0.90f)
        } else {
            Color(0xFF161922).copy(alpha = 0.88f)
        }
        return clip(shape)
            .background(surfaceTint ?: fallbackTint, shape)
            .border(GLASS_EDGE_WIDTH, glassEdgeColor(), shape)
    }

    val density = LocalDensity.current
    val blurPx = with(density) { BLUR_RADIUS_DP.dp.toPx() } * GLASS_RESOLUTION_SCALE
    val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * GLASS_RESOLUTION_SCALE
    val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * GLASS_RESOLUTION_SCALE

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 1f + 0.45f * VIBRANCY)
            blur(blurPx)
            if (useLens && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = true,
                )
            }
        },
        highlight = {
            if (isLight) Highlight.Default.copy(alpha = 0.72f)
            else Highlight.Default.copy(alpha = 0.45f)
        },
        shadow = {
            if (isLight) Shadow.Default.copy(color = Color.Black.copy(alpha = 0.10f))
            else Shadow.Default.copy(color = Color.Black.copy(alpha = 0.40f))
        },
        onDrawSurface = {
            drawRect(color = tint, size = size)
        },
        backdropScale = GLASS_RESOLUTION_SCALE,
    )
}

/**
 * Lightweight directional glass rim + translucent fill with zero backdrop capture.
 * Great for cards inside scrolling lists where full RenderEffect blur would be wasteful.
 */
@Composable
fun Modifier.lightweightGlassCard(
    shape: CornerBasedShape,
    containerColor: Color,
    borderColor: Color = glassEdgeColor(),
): Modifier {
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    return clip(shape)
        .background(containerColor, shape)
        .then(
            if (isGlassSupported() && !isLight) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { Highlight.Default.copy(alpha = 0.20f) },
                )
            } else {
                Modifier
            },
        )
        .border(GLASS_EDGE_WIDTH, borderColor, shape)
}
