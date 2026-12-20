package com.dark.badlock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.dark.badlock.data.CacheManager
import com.dark.badlock.data.ModuleRepository
import com.dark.badlock.ui.BadlockViewModel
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
            BadlockTheme {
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
