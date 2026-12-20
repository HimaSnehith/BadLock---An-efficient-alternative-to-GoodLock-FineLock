package com.dark.badlock.data

import android.content.Context
import android.util.Log
import com.dark.badlock.logic.LaunchHelper
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class CacheManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("BadlockCache", Context.MODE_PRIVATE)
    private val gson = Gson()
    @Volatile
    private var lastLoadedState: ModuleState.Success? = null

    fun save(state: ModuleState.Success) {
        try {
            val json = gson.toJson(state.modules)
            prefs.edit()
                .putString("cached_modules", json)
                .putLong("last_refresh_time", System.currentTimeMillis())
                .apply()
            lastLoadedState = state
        } catch (e: Exception) {
            Log.w("BadlockCache", "Failed to save cache", e)
        }
    }

    fun load(context: Context): ModuleState.Success? {
        lastLoadedState?.let { return it }

        val json = prefs.getString("cached_modules", null) ?: return null
        return try {
            val type = object : TypeToken<Map<String, List<InstalledModule>>>() {}.type
            val modules: Map<String, List<InstalledModule>> = gson.fromJson(json, type) ?: return null

            // Rebuild launch intents cleanly without mutating stale instances; refresh fallback icons
            val modulesWithIntents = modules.mapValues { entry ->
                entry.value.map { module ->
                    val resolvedIcon = module.iconResId ?: ModuleIconRegistry.fallbackIconFor(module.packageName)
                    val resolvedIntent = if (module.isInstalled) {
                        LaunchHelper.getBestLaunchIntent(context, module.packageName, module.name)
                    } else {
                        null
                    }
                    module.copy(
                        iconResId = resolvedIcon,
                        launchIntent = resolvedIntent,
                    )
                }
            }
            ModuleState.Success(modulesWithIntents).also { lastLoadedState = it }
        } catch (e: Exception) {
            Log.w("BadlockCache", "Failed to parse cached modules; clearing stale cache", e)
            prefs.edit().remove("cached_modules").apply()
            null
        }
    }

    fun getLastRefreshTime(): Long = prefs.getLong("last_refresh_time", 0L)
}
