package com.dark.badlock.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dark.badlock.data.InstalledModule
import com.dark.badlock.data.ModuleIconRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-memory cache of rendered PackageManager app icons so scrolling stays locked at 120Hz.
 * Keyed by packageName + installed versionName so app updates refresh automatically.
 */
private object LiveIconCache {
    private val cache = LruCache<String, ImageBitmap>(64)

    fun key(packageName: String, versionName: String?): String = "$packageName:${versionName.orEmpty()}"

    fun get(packageName: String, versionName: String?): ImageBitmap? =
        cache.get(key(packageName, versionName))

    fun put(packageName: String, versionName: String?, bitmap: ImageBitmap) {
        cache.put(key(packageName, versionName), bitmap)
    }

    fun load(context: Context, packageName: String, sizePx: Int): ImageBitmap? {
        return try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toImageBitmap(sizePx)
        } catch (_: Exception) {
            null
        }
    }
}

private fun Drawable.toImageBitmap(sizePx: Int): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
        val scaled = if (bitmap.width > sizePx * 2) {
            Bitmap.createScaledBitmap(bitmap, sizePx, sizePx, true)
        } else {
            bitmap
        }
        return scaled.asImageBitmap()
    }
    val w = if (intrinsicWidth in 1..sizePx * 2) intrinsicWidth else sizePx
    val h = if (intrinsicHeight in 1..sizePx * 2) intrinsicHeight else sizePx
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    // Preserve full bleed for AdaptiveIconDrawable so our ContinuousCornerShape masks cleanly
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && this is AdaptiveIconDrawable) {
        setBounds(0, 0, w, h)
        draw(canvas)
    } else {
        setBounds(0, 0, w, h)
        draw(canvas)
    }
    return bitmap.asImageBitmap()
}

/**
 * Displays the live installed icon from Android PackageManager (respecting One UI / Theme Park
 * icon packs and Samsung app updates) and gracefully falls back to the compile-time bundled icon
 * or a clean category vector when not installed.
 */
@Composable
fun ModuleIcon(
    module: InstalledModule,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = ContinuousCornerShape(cornerRadius)
    val cacheHit = if (module.isInstalled) LiveIconCache.get(module.packageName, module.versionName) else null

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
            LiveIconCache.load(context.applicationContext, module.packageName, 168)
        }
        if (loaded != null) {
            LiveIconCache.put(module.packageName, module.versionName, loaded)
        }
        value = loaded
    }

    val fallbackRes = module.iconResId ?: ModuleIconRegistry.fallbackIconFor(module.packageName)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(GLASS_EDGE_WIDTH, glassEdgeColor(), shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            liveIcon != null -> Image(
                bitmap = liveIcon!!,
                contentDescription = module.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            fallbackRes != null -> Image(
                painter = painterResource(id = fallbackRes),
                contentDescription = module.name,
                contentScale = ContentScale.Crop,
                alpha = if (module.isInstalled) 1f else 0.72f,
                modifier = Modifier.fillMaxSize(),
            )
            else -> Icon(
                imageVector = if (module.category == "Make up") Icons.Rounded.Palette else Icons.Rounded.Widgets,
                contentDescription = module.name,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.24f),
            )
        }

        // Subtle desaturation veil for uninstalled modules so installed ones visually pop
        if (!module.isInstalled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.16f)),
            )
        }
    }
}
