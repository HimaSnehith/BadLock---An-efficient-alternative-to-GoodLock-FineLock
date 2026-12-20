package com.dark.badlock.data

import androidx.annotation.DrawableRes
import com.dark.badlock.R

/**
 * Compile-time fallback icon registry keyed by package name.
 * Replaces slow reflection-based `resources.getIdentifier()` calls and stays safe under R8.
 * Installed modules automatically prefer their live icon from Android PackageManager instead.
 */
object ModuleIconRegistry {

    private val fallbackIcons: Map<String, Int> = mapOf(
        "com.samsung.android.app.homestar" to R.drawable.home_up,
        "com.samsung.systemui.lockstar" to R.drawable.lockstar,
        "com.samsung.android.multistar" to R.drawable.multistar,
        "com.samsung.android.qstuner" to R.drawable.quickstar,
        "com.samsung.systemui.navillera" to R.drawable.navstar,
        "com.samsung.android.soundassistant" to R.drawable.soundassistant,
        "com.samsung.android.keyscafe" to R.drawable.keys_cafe,
        "com.samsung.android.themedesigner" to R.drawable.theme_park,
        "com.samsung.android.app.captureplugin" to R.drawable.nice_shot,
        "com.samsung.android.wonderland.wallpaper" to R.drawable.wonderland,
        "com.samsung.android.pentastic" to R.drawable.pentastic,
        "com.samsung.android.app.clockface" to R.drawable.clockface,
        "com.samsung.android.edgelightingplus" to R.drawable.edge_lighting,
        "com.samsung.android.app.edgetouch" to R.drawable.edge_touch,
        "com.samsung.android.displayassistant" to R.drawable.display_assistant,
        "com.samsung.android.app.routineplus" to R.drawable.routines,
        "com.samsung.systemui.notilus" to R.drawable.notistar,
        "com.samsung.android.app.galaxyregistry" to R.drawable.registar,
        "com.samsung.android.app.cameraassistant" to R.drawable.camera_assistant,
        "com.samsung.android.app.goodcatch" to R.drawable.nice_catch,
        "com.samsung.android.goodlock" to R.drawable.good_lock,
        "com.samsung.android.statsd" to R.drawable.battery_guardian,
        "com.android.samsung.icebox" to R.drawable.file_guardian,
        "com.samsung.android.memoryguardian" to R.drawable.memory_guardian,
        "com.samsung.android.appbooster" to R.drawable.app_booster,
        "com.samsung.android.thermalguardian" to R.drawable.thermal_guardian,
        "com.samsung.android.mediaguardian" to R.drawable.media_file_guardian,
        "com.samsung.android.sidegesturepad" to R.drawable.one_hand_operation,
        "com.samsung.android.gallery.assistant.app" to R.drawable.gallery_assistant,
        "com.android.samsung.batteryusage" to R.drawable.battery_tracker,
    )

    @DrawableRes
    fun fallbackIconFor(packageName: String): Int? = fallbackIcons[packageName]
}
