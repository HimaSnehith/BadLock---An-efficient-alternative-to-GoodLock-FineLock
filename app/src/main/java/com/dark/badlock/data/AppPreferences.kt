package com.dark.badlock.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
}

enum class GlassQuality(val label: String, val description: String) {
    LITE("Lite", "Zero blur · Max FPS & battery"),
    FROSTED("Frosted", "Smooth blur · Best balance"),
    LENS("Full Lens", "Refraction · Best on flagships"),
}

object AppPreferences {
    private const val PREFS_NAME = "badlock_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_GLASS_QUALITY = "glass_quality"

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _glassQuality = MutableStateFlow(GlassQuality.FROSTED)
    val glassQuality: StateFlow<GlassQuality> = _glassQuality.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedTheme = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val savedGlass = prefs.getString(KEY_GLASS_QUALITY, GlassQuality.FROSTED.name)
        _themeMode.value = runCatching { ThemeMode.valueOf(savedTheme.orEmpty()) }.getOrDefault(ThemeMode.SYSTEM)
        _glassQuality.value = runCatching { GlassQuality.valueOf(savedGlass.orEmpty()) }.getOrDefault(GlassQuality.FROSTED)
        initialized = true
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        _themeMode.value = mode
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun setGlassQuality(context: Context, quality: GlassQuality) {
        _glassQuality.value = quality
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_GLASS_QUALITY, quality.name).apply()
    }
}
