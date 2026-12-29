package com.example.financetracker.core.uikit.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
import androidx.compose.ui.unit.dp

/** Единая шкала скруглений форм приложения (Samsung One UI 9). */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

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

    inverseSurface = InkPrimary,
    inverseOnSurface = SurfaceLight,
    inversePrimary = PrimaryAccentDark,
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryAccentDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = PrimarySoft,

    secondaryContainer = Surface3Dark,
    onSecondaryContainer = InkPrimaryDark,

    background = SurfaceBgDark,         // глубокий графитовый фон (One UI 9)
    onBackground = InkPrimaryDark,      // светлый текст на фоне

    surface = SurfaceDark,              // тёмный фон карточек
    onSurface = InkPrimaryDark,         // светлый текст карточки
    onSurfaceVariant = InkSecondaryDark,// приглушённый текст в темноте

    surfaceVariant = Surface2Dark,
    outline = LineDark,
    outlineVariant = LineDark,

    error = ExpenseDark,
    onError = OnErrorDark,
    errorContainer = ExpenseDark.copy(alpha = 0.15f),
    onErrorContainer = ExpenseDark,

    inverseSurface = InkPrimaryDark,
    inverseOnSurface = SurfaceDark,
    inversePrimary = Primary,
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
            shapes = AppShapes,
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
    incomeContainer = IncomeGreenDark.copy(alpha = 0.14f),
    transfer = TransferBlueDark,
    transferContainer = TransferBlueDark.copy(alpha = 0.15f),
    warn = WarnDark,
    warnContainer = WarnDark.copy(alpha = 0.15f),
    primaryAccent = PrimaryAccentDark,
    primaryTint = PrimaryAccentDark.copy(alpha = 0.14f),
    star = StarGold,
    brand = BrandDark,
    onBrand = OnBrandDark,
    keyboardBackground = SurfaceDark,
    keyboardKey = Surface2Dark,
)

private val LocalAppExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** Дополнительные цвета текущей темы. */
val MaterialTheme.appColors: AppExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppExtendedColors.current