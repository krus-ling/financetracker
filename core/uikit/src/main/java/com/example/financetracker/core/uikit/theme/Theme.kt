package com.example.financetracker.core.uikit.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimarySoft,
    onPrimaryContainer = PrimaryStrong,

    secondaryContainer = PrimarySoft,
    onSecondaryContainer = PrimaryStrong,

    background = SurfaceBgLight,        // фирменный светлый фон экрана
    onBackground = InkPrimary,          // темный текст на фоне экрана

    surface = SurfaceLight,             // белый фон карточек
    onSurface = InkPrimary,             // основной текст на карточках
    onSurfaceVariant = InkSecondary,    // второстепенный текст и подписи

    surfaceVariant = Surface2Light,     // мягкие подложки
    outline = Line,                     // границы
    outlineVariant = Line,              // границы вариантов

    error = Expense,
    onError = OnPrimary,
    errorContainer = ExpenseSoft,
    onErrorContainer = Expense,
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryAccentDark,
    onPrimary = SurfaceBgDark,
    primaryContainer = PrimaryStrong,
    onPrimaryContainer = PrimarySoft,

    secondaryContainer = Surface3Dark,
    onSecondaryContainer = InkPrimaryDark,

    background = SurfaceBgDark,         // глубокий темный фон
    onBackground = InkPrimaryDark,      // светлый текст на фоне

    surface = SurfaceDark,              // темный фон карточек
    onSurface = InkPrimaryDark,         // светлый текст карточки
    onSurfaceVariant = InkSecondaryDark,// приглушенный текст в темноте

    surfaceVariant = Surface2Dark,
    outline = LineDark,
    outlineVariant = LineDark,

    error = Expense,
    onError = OnPrimary,
    errorContainer = Expense.copy(alpha = 0.16f),
    onErrorContainer = ExpenseDark,

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
)

/** Применяет цветовую схему, типографику и дополнительные цвета приложения. */
@Composable
fun FinancetrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalAppExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

/**
 * Семантические цвета компонентов приложения.
 *
 * @property brand Фирменный цвет акцентных элементов в обеих темах.
 * @property onBrand Цвет содержимого на фоне [brand].
 * @property keyboardBackground Фон встроенной клавиатуры.
 * @property keyboardKey Фон обычных клавиш ввода.
 */
@Immutable
data class AppExtendedColors(
    val income: Color,
    val incomeContainer: Color,
    val transfer: Color,
    val transferContainer: Color,
    val warn: Color,
    val warnContainer: Color,
    val primaryAccent: Color,
    val primaryTint: Color,
    val star: Color,
    val brand: Color,
    val onBrand: Color,
    val keyboardBackground: Color,
    val keyboardKey: Color,
)

private val LightExtendedColors = AppExtendedColors(
    income = IncomeGreen,
    incomeContainer = IncomeSoft,
    transfer = TransferBlue,
    transferContainer = TransferSoft,
    warn = Warn,
    warnContainer = WarnSoft,
    primaryAccent = Primary,
    primaryTint = PrimaryTint,
    star = StarGold,
    brand = Primary,
    onBrand = OnPrimary,
    keyboardBackground = Surface2Light,
    keyboardKey = SurfaceLight,
)

private val DarkExtendedColors = AppExtendedColors(
    income = IncomeGreenDark,
    incomeContainer = IncomeGreenDark.copy(alpha = 0.16f),
    transfer = TransferBlueDark,
    transferContainer = TransferBlueDark.copy(alpha = 0.16f),
    warn = WarnDark,
    warnContainer = WarnDark.copy(alpha = 0.16f),
    primaryAccent = PrimaryAccentDark,
    primaryTint = Primary.copy(alpha = 0.22f),
    star = StarGold,
    brand = Primary,
    onBrand = OnPrimary,
    keyboardBackground = SurfaceDark,
    keyboardKey = Surface2Dark,
)

private val LocalAppExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** Дополнительные цвета текущей темы. */
val MaterialTheme.appColors: AppExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppExtendedColors.current