package com.dark.badlock.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class ModuleBadgeStyle(
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
)

/**
 * Zero-asset vector badge styles for uninstalled modules (replaces 30 manual JPG/PNG drawables).
 * Installed modules always display their real live icon directly from Android PackageManager.
 */
object ModuleIconRegistry {

    private val defaultMakeUp = ModuleBadgeStyle(Icons.Rounded.Palette, Color(0xFF4F46E5), Color(0xFF0EA5E9))
    private val defaultLifeUp = ModuleBadgeStyle(Icons.Rounded.Widgets, Color(0xFF0284C7), Color(0xFF10B981))

    private val badges: Map<String, ModuleBadgeStyle> = mapOf(
        // Make up
        "com.samsung.android.app.homestar" to ModuleBadgeStyle(Icons.Rounded.Home, Color(0xFF2563EB), Color(0xFF38BDF8)),
        "com.samsung.systemui.lockstar" to ModuleBadgeStyle(Icons.Rounded.Lock, Color(0xFF6366F1), Color(0xFF8B5CF6)),
        "com.samsung.android.multistar" to ModuleBadgeStyle(Icons.Rounded.Dashboard, Color(0xFFEC4899), Color(0xFFF43F5E)),
        "com.samsung.android.qstuner" to ModuleBadgeStyle(Icons.Rounded.Tune, Color(0xFF0EA5E9), Color(0xFF06B6D4)),
        "com.samsung.systemui.navillera" to ModuleBadgeStyle(Icons.Rounded.Swipe, Color(0xFF3B82F6), Color(0xFF6366F1)),
        "com.samsung.android.soundassistant" to ModuleBadgeStyle(Icons.Rounded.VolumeUp, Color(0xFF7C3AED), Color(0xFFC084FC)),
        "com.samsung.android.keyscafe" to ModuleBadgeStyle(Icons.Rounded.Keyboard, Color(0xFF14B8A6), Color(0xFF22D3EE)),
        "com.samsung.android.themedesigner" to ModuleBadgeStyle(Icons.Rounded.Palette, Color(0xFFF59E0B), Color(0xFFEF4444)),
        "com.samsung.android.app.captureplugin" to ModuleBadgeStyle(Icons.Rounded.Screenshot, Color(0xFF64748B), Color(0xFF94A3B8)),
        "com.samsung.android.wonderland.wallpaper" to ModuleBadgeStyle(Icons.Rounded.Wallpaper, Color(0xFF8B5CF6), Color(0xFFEC4899)),
        "com.samsung.android.pentastic" to ModuleBadgeStyle(Icons.Rounded.Edit, Color(0xFF06B6D4), Color(0xFF3B82F6)),
        "com.samsung.android.app.clockface" to ModuleBadgeStyle(Icons.Rounded.Schedule, Color(0xFFF97316), Color(0xFFFACC15)),
        "com.samsung.android.edgelightingplus" to ModuleBadgeStyle(Icons.Rounded.FlashOn, Color(0xFFA855F7), Color(0xFF3B82F6)),
        "com.samsung.android.app.edgetouch" to ModuleBadgeStyle(Icons.Rounded.TouchApp, Color(0xFF0284C7), Color(0xFF38BDF8)),
        "com.samsung.android.displayassistant" to ModuleBadgeStyle(Icons.Rounded.Brightness6, Color(0xFFEAB308), Color(0xFFF97316)),
        "com.samsung.android.gallery.assistant.app" to ModuleBadgeStyle(Icons.Rounded.PhotoLibrary, Color(0xFFE11D48), Color(0xFFFB7185)),
        // Life up
        "com.samsung.android.app.routineplus" to ModuleBadgeStyle(Icons.Rounded.AutoAwesome, Color(0xFF10B981), Color(0xFF34D399)),
        "com.samsung.systemui.notilus" to ModuleBadgeStyle(Icons.Rounded.Notifications, Color(0xFF3B82F6), Color(0xFF06B6D4)),
        "com.samsung.android.app.galaxyregistry" to ModuleBadgeStyle(Icons.Rounded.Settings, Color(0xFF475569), Color(0xFF64748B)),
        "com.samsung.android.app.cameraassistant" to ModuleBadgeStyle(Icons.Rounded.PhotoCamera, Color(0xFF0F766E), Color(0xFF2DD4BF)),
        "com.samsung.android.app.goodcatch" to ModuleBadgeStyle(Icons.Rounded.History, Color(0xFF6366F1), Color(0xFF38BDF8)),
        "com.samsung.android.goodlock" to ModuleBadgeStyle(Icons.Rounded.Apps, Color(0xFF0381FE), Color(0xFF60A5FA)),
        "com.samsung.android.statsd" to ModuleBadgeStyle(Icons.Rounded.BatterySaver, Color(0xFF16A34A), Color(0xFF4ADE80)),
        "com.android.samsung.icebox" to ModuleBadgeStyle(Icons.Rounded.Folder, Color(0xFFD97706), Color(0xFFFBBF24)),
        "com.samsung.android.memoryguardian" to ModuleBadgeStyle(Icons.Rounded.Memory, Color(0xFF2563EB), Color(0xFF60A5FA)),
        "com.samsung.android.appbooster" to ModuleBadgeStyle(Icons.Rounded.Speed, Color(0xFFDC2626), Color(0xFFF97316)),
        "com.samsung.android.thermalguardian" to ModuleBadgeStyle(Icons.Rounded.Thermostat, Color(0xFFEF4444), Color(0xFFFB923C)),
        "com.samsung.android.mediaguardian" to ModuleBadgeStyle(Icons.Rounded.PermMedia, Color(0xFF9333EA), Color(0xFFE879F9)),
        "com.samsung.android.sidegesturepad" to ModuleBadgeStyle(Icons.Rounded.Swipe, Color(0xFF0284C7), Color(0xFF22D3EE)),
        "com.android.samsung.batteryusage" to ModuleBadgeStyle(Icons.Rounded.BatteryChargingFull, Color(0xFF059669), Color(0xFF34D399)),
    )

    fun badgeFor(packageName: String, category: String): ModuleBadgeStyle =
        badges[packageName] ?: if (category == "Make up") defaultMakeUp else defaultLifeUp
}
