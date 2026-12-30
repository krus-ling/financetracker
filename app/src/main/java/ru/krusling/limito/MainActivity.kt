package ru.krusling.limito

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import ru.krusling.limito.core.model.AppSettings
import ru.krusling.limito.core.model.AppThemeMode
import ru.krusling.limito.core.model.repository.AppSettingsRepository
import ru.krusling.limito.core.uikit.theme.FinancetrackerTheme
import ru.krusling.limito.feature.home.presentation.home.HomeViewModel
import ru.krusling.limito.navigation.MainScaffold
import ru.krusling.limito.update.AppUpdateController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val appSettingsRepository: AppSettingsRepository by inject()
    private val appUpdateController: AppUpdateController by inject()
    private val homeViewModel: HomeViewModel by viewModel()

    private val playUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        appUpdateController.onPlayUpdateActivityResult(result.resultCode)
    }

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
                    val updateState by appUpdateController.state.collectAsStateWithLifecycle()
                    MainScaffold(
                        homeViewModel = homeViewModel,
                        updateState = updateState,
                        onStartUpdate = {
                            appUpdateController.requestUpdate(this@MainActivity, playUpdateLauncher)
                        },
                        onCompleteUpdate = {
                            appUpdateController.completeUpdate()
                        },
                        onDismissUpdate = {
                            appUpdateController.dismissUpdate()
                        },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appUpdateController.start(this, playUpdateLauncher)
    }

    override fun onStop() {
        appUpdateController.stop()
        super.onStop()
    }

    private companion object {
        const val SPLASH_TIMEOUT_MS = 1_500L
    }
}
