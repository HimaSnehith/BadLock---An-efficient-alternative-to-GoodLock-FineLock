package com.dark.badlock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.dark.badlock.data.AppPreferences
import com.dark.badlock.data.CacheManager
import com.dark.badlock.data.ModuleRepository
import com.dark.badlock.data.ThemeMode
import com.dark.badlock.ui.BadlockViewModel
import com.dark.badlock.ui.components.LocalGlassQuality
import com.dark.badlock.ui.screens.MainScreen
import com.dark.badlock.ui.theme.BadlockTheme
import com.dark.badlock.ui.theme.BadlockThemeTokens

class MainActivity : ComponentActivity() {

    private val viewModel: BadlockViewModel by viewModels {
        val cacheManager = CacheManager(applicationContext)
        val repository = ModuleRepository(applicationContext, cacheManager)
        BadlockViewModel.Factory(repository, applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val themeMode by AppPreferences.themeMode.collectAsState()
            val glassQuality by AppPreferences.glassQuality.collectAsState()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            CompositionLocalProvider(LocalGlassQuality provides glassQuality) {
                BadlockTheme(darkTheme = darkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = BadlockThemeTokens.colors.background,
                    ) {
                        MainScreen(viewModel)
                    }
                }
            }
        }
    }
}
