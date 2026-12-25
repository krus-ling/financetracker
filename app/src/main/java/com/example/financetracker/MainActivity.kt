package com.example.financetracker

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.navigation.MainScaffold
import java.util.Locale

class MainActivity : ComponentActivity() {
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
            FinancetrackerTheme {
                MainScaffold()
            }
        }
    }
}
