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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.dark.badlock.data.GlassQuality
import com.dark.badlock.ui.components.backdrop.Backdrop
import com.dark.badlock.ui.components.backdrop.drawBackdrop
import com.dark.badlock.ui.components.backdrop.effects.blur
import com.dark.badlock.ui.components.backdrop.effects.colorControls
import com.dark.badlock.ui.components.backdrop.effects.lens
import com.dark.badlock.ui.components.backdrop.highlight.Highlight

/** The backdrop content layer sampled by liquid glass controls. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Active visual quality preset tuned for budget vs flagship chipsets. */
val LocalGlassQuality = staticCompositionLocalOf { GlassQuality.FROSTED }

/** Whether the device supports real-time RenderEffect blur (Android 12+). */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

// Crisp, BitChord-matched blur settings:
// Frosted (default): light 6dp blur at 0.30x scale — clear, crisp frosted glass, zero AGSL lens overhead.
private const val FROST_RESOLUTION_SCALE = 0.30f
private const val FROST_BLUR_RADIUS_DP = 6f

// Full Lens (opt-in): crisp 4.5dp blur at 0.33x scale + gentle refraction (never over-blurred!).
private const val LENS_RESOLUTION_SCALE = 0.33f
private const val LENS_BLUR_RADIUS_DP = 4.5f
private const val LENS_HEIGHT_DP = 10f
private const val LENS_AMOUNT_DP = 12f

private const val DARK_SURFACE_OPACITY = 0.48f
private const val LIGHT_SURFACE_OPACITY = 0.62f
private const val DARK_FALLBACK_OPACITY = 0.88f
private const val LIGHT_FALLBACK_OPACITY = 0.92f

val GLASS_EDGE_WIDTH = 0.6.dp

private val DarkSpecularRim = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.20f),
        Color.White.copy(alpha = 0.06f),
        Color.White.copy(alpha = 0.04f),
    ),
)

private val LightSpecularRim = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.92f),
        Color.Black.copy(alpha = 0.06f),
        Color.Black.copy(alpha = 0.09f),
    ),
)

private val DarkCardSpecularRim = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.11f),
        Color.White.copy(alpha = 0.045f),
    ),
)

private val LightCardSpecularRim = Brush.verticalGradient(
    colors = listOf(
        Color.Black.copy(alpha = 0.05f),
        Color.Black.copy(alpha = 0.09f),
    ),
)

@Composable
fun glassEdgeColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.Black.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.11f)
    }

@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFF0A0A0D) else Color.White

@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.92f)
    } else {
        Color.White.copy(alpha = 0.16f)
    }

/**
 * Adaptive liquid glass modifier tuned for crisp clarity and locked FPS:
 * - [GlassQuality.LITE]: Zero backdrop capture, zero blur, pure translucent tint + specular rim.
 * - [GlassQuality.FROSTED] (default): Crisp 6dp downscaled RenderEffect blur (0.30x) + zero AGSL refraction.
 * - [GlassQuality.LENS]: Crisp 4.5dp blur + gentle AGSL lens refraction (no muddy smear).
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
    useLens: Boolean = true,
): Modifier {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val quality = LocalGlassQuality.current
    val backdrop = LocalAppBackdrop.current

    val useRealBackdrop = quality != GlassQuality.LITE && isGlassSupported() && backdrop != null
    if (!useRealBackdrop) {
        val fallbackTint = surfaceTint ?: if (isLight) {
            Color(0xFFF8F9FC).copy(alpha = LIGHT_FALLBACK_OPACITY)
        } else {
            Color(0xFF151821).copy(alpha = DARK_FALLBACK_OPACITY)
        }
        return clip(shape)
            .background(fallbackTint, shape)
            .border(GLASS_EDGE_WIDTH, if (isLight) LightSpecularRim else DarkSpecularRim, shape)
    }

    val isLensMode = quality == GlassQuality.LENS && useLens && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val resolutionScale = if (isLensMode) LENS_RESOLUTION_SCALE else FROST_RESOLUTION_SCALE
    val blurRadiusDp = if (isLensMode) LENS_BLUR_RADIUS_DP else FROST_BLUR_RADIUS_DP
    val tint = surfaceTint ?: if (isLight) {
        Color(0xFFF9FAFC).copy(alpha = LIGHT_SURFACE_OPACITY)
    } else {
        Color(0xFF141720).copy(alpha = DARK_SURFACE_OPACITY)
    }

    val density = LocalDensity.current
    val blurPx = remember(density, blurRadiusDp, resolutionScale) {
        with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    }
    val lensHeightPx = remember(density, resolutionScale) {
        with(density) { LENS_HEIGHT_DP.dp.toPx() } * resolutionScale
    }
    val lensAmountPx = remember(density, resolutionScale) {
        with(density) { LENS_AMOUNT_DP.dp.toPx() } * resolutionScale
    }

    return drawBackdrop(
        backdrop = backdrop!!,
        shape = { shape },
        effects = {
            if (isLensMode) {
                colorControls(saturation = 1.35f)
            }
            blur(blurPx)
            if (isLensMode) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = false,
                    chromaticAberration = false,
                )
            }
        },
        highlight = if (isLensMode) {
            {
                if (isLight) Highlight.Default.copy(alpha = 0.65f)
                else Highlight.Default.copy(alpha = 0.42f)
            }
        } else {
            null
        },
        // Shadow off by default: DrawBackdrop's offscreen shadow pass doubles GPU cost per pill.
        shadow = null,
        onDrawSurface = {
            drawRect(color = tint, size = size)
        },
        backdropScale = resolutionScale,
    ).border(
        width = GLASS_EDGE_WIDTH,
        brush = if (isLight) LightSpecularRim else DarkSpecularRim,
        shape = shape,
    )
}

/**
 * Zero-shader lightweight glass card modifier for scrolling lists.
 */
@Composable
fun Modifier.lightweightGlassCard(
    shape: CornerBasedShape,
    containerColor: Color,
    borderColor: Color? = null,
): Modifier {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val bordered = if (borderColor != null) {
        Modifier.border(GLASS_EDGE_WIDTH, borderColor, shape)
    } else {
        Modifier.border(GLASS_EDGE_WIDTH, if (isLight) LightCardSpecularRim else DarkCardSpecularRim, shape)
    }
    return clip(shape)
        .background(containerColor, shape)
        .then(bordered)
}
