package com.example.financetracker.feature.profile.presentation.categories.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.uikit.components.category.CategoryColorPreset
import com.example.financetracker.core.uikit.components.category.CategoryIconOption
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry
import com.example.financetracker.core.uikit.components.color.AppColorPickerDialog
import com.example.financetracker.core.uikit.components.color.AppIconStylePanel
import com.example.financetracker.core.uikit.components.color.ColorPickerTarget
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Общий блок выбора иконки и настройки её цветов с диалогом расширенного HSV-пикера.
 *
 * Объединяет постраничную сетку иконок [CategoryIconGridSection], сворачиваемую панель
 * цветовых пресетов [com.example.financetracker.core.uikit.components.color.AppIconStylePanel] и модальный выбор произвольного оттенка.
 *
 * @param options Список доступных иконок для текущего типа категории.
 * @param selectedIconKey Ключ текущей выбранной иконки.
 * @param selectedIconResId Drawable-ресурс выбранной иконки для превью внутри HSV-диалога.
 * @param backgroundColor Текущий цвет фона кружка.
 * @param iconColor Текущий цвет штриха иконки.
 * @param isStylePanelVisible Раскрыта ли панель настройки цветов.
 * @param onIconClick Колбэк выбора иконки по ключу.
 * @param onToggleStylePanel Колбэк открытия/скрытия панели цветов.
 * @param onBackgroundPresetClick Колбэк выбора готового пресета фона.
 * @param onIconPresetClick Колбэк выбора готового цвета штриха иконки.
 * @param onCustomColorsApplied Колбэк применения произвольных цветов из HSV-пикера.
 * @param onClearFocus Колбэк сброса фокуса с текстовых полей при взаимодействии с пикером.
 */
@Composable
fun CategoryIconAndStyleSection(
    options: List<CategoryIconOption>,
    selectedIconKey: String,
    selectedIconResId: Int,
    backgroundColor: Color,
    iconColor: Color,
    isStylePanelVisible: Boolean,
    onIconClick: (String) -> Unit,
    onToggleStylePanel: () -> Unit,
    onBackgroundPresetClick: (CategoryColorPreset) -> Unit,
    onIconPresetClick: (Color) -> Unit,
    onCustomColorsApplied: (backgroundColor: Color, iconColor: Color) -> Unit,
    onClearFocus: () -> Unit
) {
    var colorPickerTarget by remember { mutableStateOf<ColorPickerTarget?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        CategoryIconGridSection(
            options = options,
            selectedIconKey = selectedIconKey,
            isStylePanelVisible = isStylePanelVisible,
            onIconClick = onIconClick,
            onToggleStylePanel = onToggleStylePanel
        )

        AnimatedVisibility(
            visible = isStylePanelVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            AppIconStylePanel(
                backgroundColor = backgroundColor,
                iconColor = iconColor,
                onBackgroundPresetClick = onBackgroundPresetClick,
                onIconPresetClick = onIconPresetClick,
                onOpenCustomPicker = { target ->
                    onClearFocus()
                    colorPickerTarget = target
                },
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }

    colorPickerTarget?.let { target ->
        AppColorPickerDialog(
            iconResId = selectedIconResId,
            initialBackgroundColor = backgroundColor,
            initialIconColor = iconColor,
            initialTarget = target,
            onDismiss = { colorPickerTarget = null },
            onApply = { newBg, newFg ->
                colorPickerTarget = null
                onCustomColorsApplied(newBg, newFg)
            }
        )
    }
}

@Preview(name = "Свёрнутая палитра — Светлая", showBackground = true)
@Composable
private fun CategoryIconAndStyleSectionCollapsedPreview() {
    val options = remember { CategoryStyleRegistry.getPickerOptions(CategoryType.EXPENSE) }
    val selected = options.first()
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                CategoryIconAndStyleSection(
                    options = options,
                    selectedIconKey = selected.key,
                    selectedIconResId = selected.iconResId,
                    backgroundColor = selected.defaultStyle.backgroundColor,
                    iconColor = selected.defaultStyle.iconColor,
                    isStylePanelVisible = false,
                    onIconClick = {},
                    onToggleStylePanel = {},
                    onBackgroundPresetClick = {},
                    onIconPresetClick = {},
                    onCustomColorsApplied = { _, _ -> },
                    onClearFocus = {}
                )
            }
        }
    }
}

@Preview(name = "Раскрытая палитра — Тёмная", showBackground = true)
@Composable
private fun CategoryIconAndStyleSectionExpandedDarkPreview() {
    val options = remember { CategoryStyleRegistry.getPickerOptions(CategoryType.EXPENSE) }
    val selected = options.firstOrNull { it.key == "ic_category_sport" } ?: options.first()
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                CategoryIconAndStyleSection(
                    options = options,
                    selectedIconKey = selected.key,
                    selectedIconResId = selected.iconResId,
                    backgroundColor = selected.defaultStyle.backgroundColor,
                    iconColor = selected.defaultStyle.iconColor,
                    isStylePanelVisible = true,
                    onIconClick = {},
                    onToggleStylePanel = {},
                    onBackgroundPresetClick = {},
                    onIconPresetClick = {},
                    onCustomColorsApplied = { _, _ -> },
                    onClearFocus = {}
                )
            }
        }
    }
}