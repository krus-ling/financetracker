package com.example.financetracker.core.uikit.components.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Основной компонент: отрисовывает круглую плашку категории по [CategoryStyle].
 */
@Composable
fun CategoryIcon(
    style: CategoryStyle,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val surface = MaterialTheme.colorScheme.surface
    val isDarkTheme = surface.luminance() < 0.5f
    val themedStyle = remember(style, isDarkTheme, surface) {
        CategoryStyleRegistry.resolveForTheme(style, isDarkTheme, surface)
    }
    AppCircleIcon(
        iconRes = themedStyle.iconResId,
        backgroundColor = themedStyle.backgroundColor,
        iconTint = themedStyle.iconColor,
        modifier = modifier,
        size = size
    )
}

/**
 * Перегрузка по строковому ключу [iconRes].
 * Если цвета не указаны — берутся из [CategoryStyleRegistry].
 */
@Composable
fun CategoryIcon(
    iconRes: String?,
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    iconTint: Color? = null,
    size: Dp = 44.dp
) {
    val surface = MaterialTheme.colorScheme.surface
    val isDarkTheme = surface.luminance() < 0.5f
    val style = remember(iconRes, isDarkTheme, surface) {
        CategoryStyleRegistry.resolveForTheme(
            style = CategoryStyleRegistry.getStyle(iconRes),
            isDarkTheme = isDarkTheme,
            darkSurface = surface,
        )
    }
    AppCircleIcon(
        iconRes = style.iconResId,
        backgroundColor = backgroundColor ?: style.backgroundColor,
        iconTint = iconTint ?: style.iconColor,
        modifier = modifier,
        size = size
    )
}

@Preview(name = "Все категории — Светлая тема", showBackground = true)
@Composable
private fun AllCategoryIconsLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AllCategoryIconsPreviewContent(title = "Все категории (Light)")
    }
}

@Preview(name = "Все категории — Тёмная тема", showBackground = true)
@Composable
private fun AllCategoryIconsDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AllCategoryIconsPreviewContent(title = "Все категории (Dark)")
    }
}

@Composable
private fun AllCategoryIconsPreviewContent(title: String) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CategoryIcon(style = CategoryStyleRegistry.Groceries)
                CategoryIcon(style = CategoryStyleRegistry.Cafe)
                CategoryIcon(style = CategoryStyleRegistry.Transport)
                CategoryIcon(style = CategoryStyleRegistry.Housing)
                CategoryIcon(style = CategoryStyleRegistry.Internet)
                CategoryIcon(style = CategoryStyleRegistry.Health)
                CategoryIcon(style = CategoryStyleRegistry.Entertainment)
                CategoryIcon(style = CategoryStyleRegistry.Clothing)
                CategoryIcon(style = CategoryStyleRegistry.Gifts)
                CategoryIcon(style = CategoryStyleRegistry.Salary)
                CategoryIcon(style = CategoryStyleRegistry.Freelance)
                CategoryIcon(style = CategoryStyleRegistry.Percent)
                CategoryIcon(style = CategoryStyleRegistry.Cashback)
                CategoryIcon(style = CategoryStyleRegistry.Settings)
                CategoryIcon(style = CategoryStyleRegistry.Other)
            }
        }
    }
}

@Preview(name = "Разные размеры иконки", showBackground = true)
@Composable
private fun CategoryIconSizesPreview() {
    FinancetrackerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIcon(style = CategoryStyleRegistry.Groceries, size = 32.dp)
                CategoryIcon(style = CategoryStyleRegistry.Groceries, size = 44.dp)
                CategoryIcon(style = CategoryStyleRegistry.Groceries, size = 56.dp)
                CategoryIcon(style = CategoryStyleRegistry.Groceries, size = 68.dp)
            }
        }
    }
}

@Preview(name = "По строковому ключу iconRes", showBackground = true)
@Composable
private fun CategoryIconByStringKeyPreview() {
    FinancetrackerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryIcon(iconRes = "ic_category_groceries")
                CategoryIcon(iconRes = "ic_category_cafe")
                CategoryIcon(iconRes = "ic_category_transport")
                CategoryIcon(iconRes = "ic_category_salary")
                CategoryIcon(iconRes = "unknown_key")
            }
        }
    }
}

@Preview(name = "Новые и кастомные цвета", showBackground = true)
@Composable
private fun CustomColoredCategoryIconsPreview() {
    FinancetrackerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryIcon(iconRes = "ic_category_sport")
                CategoryIcon(iconRes = "ic_category_dividends|0F5C4A|FFFFFF")
                CategoryIcon(iconRes = "ic_category_coffee|FAEEE1|E0892B")
                CategoryIcon(iconRes = "ic_category_travel|E7EEFA|3A74D6")
                CategoryIcon(iconRes = "ic_category_pets|F1EBF8|8B5CC7")
            }
        }
    }
}