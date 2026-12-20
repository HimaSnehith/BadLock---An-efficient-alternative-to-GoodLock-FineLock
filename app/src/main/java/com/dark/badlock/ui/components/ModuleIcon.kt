package com.dark.badlock.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.dark.badlock.data.InstalledModule
import com.dark.badlock.data.ModuleIconRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-memory LRU cache of live PackageManager icons sized compactly (128px max)
 * so mid-range devices stay smooth and memory-light during fast flings.
 */
private object LiveIconCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    private fun key(packageName: String, versionName: String?): String =
        "$packageName:${versionName.orEmpty()}"

    fun get(packageName: String, versionName: String?): ImageBitmap? =
        cache.get(key(packageName, versionName))

    fun put(packageName: String, versionName: String?, bitmap: ImageBitmap) {
        cache.put(key(packageName, versionName), bitmap)
    }

    fun load(context: Context, packageName: String, maxSizePx: Int = 128): ImageBitmap? {
        return try {
            context.packageManager.getApplicationIcon(packageName).toCompactBitmap(maxSizePx)
        } catch (_: Exception) {
            null
        }
    }
}

private fun Drawable.toCompactBitmap(maxSizePx: Int): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
        val scaled = if (bitmap.width > maxSizePx || bitmap.height > maxSizePx) {
            Bitmap.createScaledBitmap(bitmap, maxSizePx, maxSizePx, true)
        } else {
            bitmap
        }
        return scaled.asImageBitmap()
    }
    val w = intrinsicWidth.coerceIn(1, maxSizePx)
    val h = intrinsicHeight.coerceIn(1, maxSizePx)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, w, h)
    draw(canvas)
    return bitmap.asImageBitmap()
}

/**
 * Renders the real live icon from Android PackageManager for installed modules
 * (automatically reflecting One UI / Theme Park icon packs and Samsung updates),
 * and a crisp zero-asset gradient vector squircle for uninstalled modules.
 */
@Composable
fun ModuleIcon(
    module: InstalledModule,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = remember(cornerRadius) { ContinuousCornerShape(cornerRadius) }
    val cacheHit = remember(module.packageName, module.versionName, module.isInstalled) {
        if (module.isInstalled) LiveIconCache.get(module.packageName, module.versionName) else null
    }

    val liveIcon by produceState<ImageBitmap?>(
        initialValue = cacheHit,
        key1 = module.packageName,
        key2 = module.versionName,
        key3 = module.isInstalled,
    ) {
        if (!module.isInstalled) {
            value = null
            return@produceState
        }
        if (value != null) return@produceState
        val loaded = withContext(Dispatchers.IO) {
            LiveIconCache.load(context.applicationContext, module.packageName)
        }
        if (loaded != null) {
            LiveIconCache.put(module.packageName, module.versionName, loaded)
        }
        value = loaded
    }

    val badge = remember(module.packageName, module.category) {
        ModuleIconRegistry.badgeFor(module.packageName, module.category)
    }

    if (liveIcon != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .border(GLASS_EDGE_WIDTH, glassEdgeColor(), shape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = liveIcon!!,
                contentDescription = module.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        val brush = remember(badge.startColor, badge.endColor) {
            Brush.linearGradient(colors = listOf(badge.startColor, badge.endColor))
        }
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(brush)
                .border(GLASS_EDGE_WIDTH, Color.White.copy(alpha = 0.20f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = badge.icon,
                contentDescription = module.name,
                tint = Color.White,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.25f),
            )
        }
    }
}
