package com.example.financetracker

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.repository.AppSettingsRepository
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.home.presentation.home.HomeViewModel
import com.example.financetracker.navigation.MainScaffold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val appSettingsRepository: AppSettingsRepository by inject()
    private val homeViewModel: HomeViewModel by viewModel()

    @Volatile
    private var isSettingsLoaded = false

    @Volatile
    private var isHomeLoaded = false

    private var isSplashTimedOut by mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) {
        val ruLocale = Locale.forLanguageTag("ru")
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(ruLocale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        isHomeLoaded = !homeViewModel.uiState.value.isLoading
        splashScreen.setKeepOnScreenCondition {
            !isSplashTimedOut && (!isSettingsLoaded || !isHomeLoaded)
        }

        lifecycleScope.launch {
            launch {
                appSettingsRepository.observeSettings()
                    .catch { emit(AppSettings()) }
                    .first()
                isSettingsLoaded = true
            }
            if (!isHomeLoaded) {
                launch {
                    homeViewModel.uiState.first { !it.isLoading }
                    isHomeLoaded = true
                }
            }
            launch {
                delay(SPLASH_TIMEOUT_MS)
                isSplashTimedOut = true
            }
        }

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
            val loadedSettings by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
            val settings = loadedSettings ?: if (isSplashTimedOut) AppSettings() else null

            if (settings != null) {
                val darkTheme = when (settings.themeMode) {
                    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                    AppThemeMode.DARK -> true
                    AppThemeMode.LIGHT -> false
                }

                LaunchedEffect(settings.hideBalanceOnLaunch) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        setRecentsScreenshotEnabled(!settings.hideBalanceOnLaunch)
                    }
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
                    MainScaffold(homeViewModel = homeViewModel)
                }
            }
        }
    }

    private companion object {
        const val SPLASH_TIMEOUT_MS = 1_500L
    }
}
