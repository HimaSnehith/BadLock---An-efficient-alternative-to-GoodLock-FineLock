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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.dark.badlock.logic.RemoteIconFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-memory LRU cache of both live PackageManager icons (installed) and
 * disk-cached APKMirror icons (uninstalled), sized compactly (128px max).
 */
private object ModuleIconCache {
    private val cache = LruCache<String, ImageBitmap>(64)

    private fun key(packageName: String, versionName: String?, isInstalled: Boolean): String =
        "$packageName:$isInstalled:${versionName.orEmpty()}"

    fun get(packageName: String, versionName: String?, isInstalled: Boolean): ImageBitmap? =
        cache.get(key(packageName, versionName, isInstalled))

    fun put(packageName: String, versionName: String?, isInstalled: Boolean, bitmap: ImageBitmap) {
        cache.put(key(packageName, versionName, isInstalled), bitmap)
    }

    fun clear() {
        cache.evictAll()
    }

    fun loadInstalled(context: Context, packageName: String, maxSizePx: Int = 128): ImageBitmap? {
        return try {
            context.packageManager.getApplicationIcon(packageName).toCompactBitmap(maxSizePx)
        } catch (_: Exception) {
            null
        }
    }
}

fun clearAllIconCaches(context: Context) {
    ModuleIconCache.clear()
    RemoteIconFetcher.clearCache(context)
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
 * Displays the REAL official icon for every module:
 * - Installed: live Android PackageManager icon (respects One UI / Theme Park icon packs).
 * - Uninstalled: auto-fetched official icon from APKMirror, cached on disk + memory LRU.
 * - While fetching / offline: clean subtle gradient badge placeholder.
 *
 * Uses hardware-accelerated RoundedCornerShape (Outline.Rounded) instead of Outline.Generic
 * so budget/mid-range GPUs scroll cleanly at 60/90/120Hz.
 */
@Composable
fun ModuleIcon(
    module: InstalledModule,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val cacheHit = remember(module.packageName, module.versionName, module.isInstalled) {
        ModuleIconCache.get(module.packageName, module.versionName, module.isInstalled)
    }

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = cacheHit,
        key1 = module.packageName,
        key2 = module.versionName,
        key3 = module.isInstalled,
    ) {
        if (value != null) return@produceState
        val loaded = if (module.isInstalled) {
            withContext(Dispatchers.IO) {
                ModuleIconCache.loadInstalled(context.applicationContext, module.packageName)
            }
        } else {
            RemoteIconFetcher.fetchAndCacheIcon(
                context = context.applicationContext,
                packageName = module.packageName,
                apkMirrorMainPage = module.apkMirrorMainPage,
            )?.asImageBitmap()
        }
        if (loaded != null) {
            ModuleIconCache.put(module.packageName, module.versionName, module.isInstalled, loaded)
        }
        value = loaded
    }

    if (iconBitmap != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .border(GLASS_EDGE_WIDTH, glassEdgeColor(), shape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = iconBitmap!!,
                contentDescription = module.name,
                contentScale = ContentScale.Crop,
                alpha = if (module.isInstalled) 1f else 0.90f,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        val badge = remember(module.packageName, module.category) {
            ModuleIconRegistry.badgeFor(module.packageName, module.category)
        }
        val brush = remember(badge.startColor, badge.endColor) {
            Brush.linearGradient(colors = listOf(badge.startColor, badge.endColor))
        }
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(brush)
                .border(GLASS_EDGE_WIDTH, Color.White.copy(alpha = 0.16f), shape),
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
