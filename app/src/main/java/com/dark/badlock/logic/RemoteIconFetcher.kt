package com.dark.badlock.logic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Automatically fetches the official app icon for uninstalled Good Lock modules
 * from their APKMirror page and caches compact PNGs on disk so zero manual icon
 * assets need to be bundled in the repo.
 */
object RemoteIconFetcher {

    private const val TAG = "BadlockIcons"
    private const val ICON_DIR = "module_icons"
    private const val URL_PREFS = "badlock_icon_urls"
    private const val MAX_ICON_PX = 128
    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36"

    private val fetchSemaphore = Semaphore(3)
    private val failedThisSession = ConcurrentHashMap.newKeySet<String>()

    private fun iconFile(context: Context, packageName: String): File {
        val dir = File(context.applicationContext.cacheDir, ICON_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.png")
    }

    /** Fast local disk cache read. Returns null if not cached yet. */
    fun loadCachedBitmap(context: Context, packageName: String): Bitmap? {
        val file = iconFile(context, packageName)
        if (!file.exists() || file.length() <= 0L) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            runCatching { file.delete() }
            null
        }
    }

    /** Fetches, downscales, persists to disk, and returns the real icon Bitmap. */
    suspend fun fetchAndCacheIcon(
        context: Context,
        packageName: String,
        apkMirrorMainPage: String,
    ): Bitmap? = withContext(Dispatchers.IO) {
        loadCachedBitmap(context, packageName)?.let { return@withContext it }
        if (failedThisSession.contains(packageName)) return@withContext null

        fetchSemaphore.withPermit {
            // Double-check after acquiring permit
            loadCachedBitmap(context, packageName)?.let { return@withPermit it }

            try {
                val appContext = context.applicationContext
                val prefs = appContext.getSharedPreferences(URL_PREFS, Context.MODE_PRIVATE)
                var iconUrl = prefs.getString(packageName, null)

                if (iconUrl.isNullOrBlank()) {
                    iconUrl = scrapeIconUrl(apkMirrorMainPage)
                    if (!iconUrl.isNullOrBlank()) {
                        prefs.edit().putString(packageName, iconUrl).apply()
                    }
                }

                if (iconUrl.isNullOrBlank()) {
                    failedThisSession.add(packageName)
                    return@withPermit null
                }

                val bitmap = downloadBitmap(iconUrl)
                if (bitmap != null) {
                    val compact = if (bitmap.width > MAX_ICON_PX || bitmap.height > MAX_ICON_PX) {
                        Bitmap.createScaledBitmap(bitmap, MAX_ICON_PX, MAX_ICON_PX, true).also {
                            if (it !== bitmap) bitmap.recycle()
                        }
                    } else {
                        bitmap
                    }
                    saveBitmap(iconFile(appContext, packageName), compact)
                    compact
                } else {
                    // Clear stale URL so a future session can retry scraping
                    prefs.edit().remove(packageName).apply()
                    failedThisSession.add(packageName)
                    null
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed fetching icon for $packageName", e)
                failedThisSession.add(packageName)
                null
            }
        }
    }

    fun clearCache(context: Context) {
        failedThisSession.clear()
        val appContext = context.applicationContext
        runCatching { File(appContext.cacheDir, ICON_DIR).deleteRecursively() }
        appContext.getSharedPreferences(URL_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun scrapeIconUrl(pageUrl: String): String? {
        val doc = Jsoup.connect(pageUrl)
            .userAgent(BROWSER_UA)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .timeout(8000)
            .get()

        // Prefer APKMirror's header app icon over generic social previews
        val candidates = listOfNotNull(
            doc.selectFirst("div.icon img")?.absUrl("src"),
            doc.selectFirst("img.ellipsisText")?.absUrl("src"),
            doc.selectFirst("div.app-header img")?.absUrl("src"),
            doc.selectFirst("meta[property=og:image]")?.absUrl("content"),
            doc.selectFirst("meta[name=twitter:image]")?.absUrl("content"),
        )

        return candidates.firstOrNull { url ->
            url.startsWith("https://") &&
                !url.contains("apkmirror-logo", ignoreCase = true) &&
                !url.contains("default-icon", ignoreCase = true) &&
                !url.contains("og-image", ignoreCase = true)
        } ?: candidates.firstOrNull { it.startsWith("https://") }
    }

    private fun downloadBitmap(urlStr: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 7000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", BROWSER_UA)
                setRequestProperty("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.8")
            }
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
        } finally {
            conn?.disconnect()
        }
    }

    private fun saveBitmap(target: File, bitmap: Bitmap) {
        try {
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed saving cached icon ${target.name}", e)
        }
    }
}
