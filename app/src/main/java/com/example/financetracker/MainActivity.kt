package com.example.financetracker

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.repository.AppSettingsRepository
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.navigation.MainScaffold
import org.koin.android.ext.android.inject
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val appSettingsRepository: AppSettingsRepository by inject()

    override fun attachBaseContext(newBase: Context) {
        val ruLocale = Locale.forLanguageTag("ru")
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(ruLocale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )

        window.isNavigationBarContrastEnforced = false

        setContent {
            val settingsFlow = remember(appSettingsRepository) {
                appSettingsRepository.observeSettings()
            }

            val settings by settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )

            val darkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }

                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                window.isNavigationBarContrastEnforced = false
            }

            FinancetrackerTheme(darkTheme = darkTheme) {
                MainScaffold()
            }
        }
    }
}
