package com.example.financetracker.feature.profile.presentation.categories.sheet

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.components.selector.CategoryTypeSelector
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.util.toMoneyOrNull
import com.example.financetracker.feature.profile.presentation.categories.components.CategoryBudgetLimitSlot
import com.example.financetracker.feature.profile.presentation.categories.components.CategoryIconAndStyleSection
import com.example.financetracker.feature.profile.presentation.categories.components.CategoryNameWithPreviewRow

// =========================================================================
// 1. ОСНОВНЫЕ КОМПОНЕНТЫ (ENTRY POINTS)
// =========================================================================

/**
 * Модальная шторка создания новой пользовательской категории доходов или расходов.
 *
 * @param initialType Начальный тип категории ([CategoryType.EXPENSE] по умолчанию).
 * @param onDismiss Колбэк закрытия шторки без сохранения.
 * @param onAddCategory Колбэк сохранения новой категории; получает очищенное название,
 * тип категории, закодированную строку `iconRes` и опциональный месячный лимит.
 */
@Composable
fun AddCategorySheet(
    initialType: CategoryType = CategoryType.EXPENSE,
    onDismiss: () -> Unit,
    onAddCategory: (name: String, type: CategoryType, iconRes: String, budgetLimit: Money?) -> Unit
) {
    AddCategorySheetContent(
        initialType = initialType,
        onDismiss = onDismiss,
        onAddCategory = onAddCategory,
    )
}

/**
 * Внутреннее содержимое шторки [AddCategorySheet] с поддержкой предзаполненных
 * параметров для `@Preview`.
 *
 * @param initialType Начальный тип создаваемой категории.
 * @param onDismiss Колбэк закрытия шторки.
 * @param onAddCategory Колбэк создания категории после успешной валидации.
 * @param initialName Стартовое название категории (по умолчанию пустое, используется в превью).
 * @param initialIconKey Стартовый ключ иконки из [CategoryStyleRegistry]; если `null`, берётся первая иконка типа.
 * @param initialLimitText Стартовый текст поля месячного лимита (используется в превью).
 * @param initialStylePanelVisible Начальное состояние панели выбора цветов (раскрыта или скрыта).
 * @param initialShowValidationErrors Показывать ли ошибки валидации сразу при открытии (для превью).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCategorySheetContent(
    initialType: CategoryType,
    onDismiss: () -> Unit,
    onAddCategory: (name: String, type: CategoryType, iconRes: String, budgetLimit: Money?) -> Unit,
    initialName: String = "",
    initialIconKey: String? = null,
    initialLimitText: String = "",
    initialStylePanelVisible: Boolean = false,
    initialShowValidationErrors: Boolean = false,
) {
    // Стартовая конфигурация (иконка и цвета по умолчанию)
    val initialOption = remember(initialType, initialIconKey) {
        val option = CategoryStyleRegistry.getPickerOptions(initialType)
        option.firstOrNull { it.key == initialIconKey } ?: option.first()
    }

    // Поля формы создания категории (сохраняются при пересоздании UI)
    var name by rememberSaveable { mutableStateOf(initialName) }
    var selectedType by rememberSaveable { mutableStateOf(initialType) }
    var selectedIconKey by rememberSaveable { mutableStateOf(initialOption.key) }
    var backgroundArgb by rememberSaveable {
        mutableIntStateOf(initialOption.defaultStyle.backgroundColor.toArgb())
    }
    var iconArgb by rememberSaveable {
        mutableIntStateOf(initialOption.defaultStyle.iconColor.toArgb())
    }
    var limitText by rememberSaveable { mutableStateOf(initialLimitText) }

    // Состояние интерфейса, панели стилей и диалога палитры
    var showValidationErrors by remember { mutableStateOf(initialShowValidationErrors) }
    var isSubmitting by remember { mutableStateOf(false) }
    var isStylePanelVisible by remember { mutableStateOf(initialStylePanelVisible) }
    var hasManuallySelectedIcon by rememberSaveable { mutableStateOf(false) }
    var hasManuallySelectedColor by rememberSaveable { mutableStateOf(false) }

    // Производные цвета и выбранная опция из каталога
    val backgroundColor = Color(backgroundArgb)
    val iconColor = Color(iconArgb)

    val iconOptions = remember(selectedType) {
        CategoryStyleRegistry.getPickerOptions(selectedType)
    }
    val selectedIconOption = remember(iconOptions, selectedIconKey) {
        iconOptions.firstOrNull { it.key == selectedIconKey } ?: iconOptions.first()
    }

    // Валидация введённых данных
    val trimmedName = name.trim()
    val isNameError = showValidationErrors && trimmedName.isEmpty()

    val parsedLimit = remember(selectedType, limitText) {
        if (selectedType == CategoryType.EXPENSE && limitText.isNotBlank()) {
            limitText.toMoneyOrNull()
        } else null
    }
    val isLimitError = showValidationErrors &&
            selectedType == CategoryType.EXPENSE &&
            limitText.isNotBlank() &&
            (parsedLimit == null || !parsedLimit.isPositive)

    val hasUnsavedChanges = name.isNotBlank() ||
            limitText.isNotBlank() ||
            hasManuallySelectedIcon ||
            hasManuallySelectedColor

    AppFormBottomSheet(
        animateImeResize = true,
        title = "Новая категория",
        hasUnsavedChanges = hasUnsavedChanges,
        primaryButtonText = "Создать",
        isPrimaryEnabled = !isSubmitting,
        onPrimaryClick = {
            if (isSubmitting) {
                false
            } else {
                showValidationErrors = true
                if (trimmedName.isNotEmpty() && !isLimitError) {
                    isSubmitting = true
                    val finalLimit = parsedLimit?.takeIf { it.isPositive }
                    val encodedIconRes = CategoryStyleRegistry.encodeIconRes(
                        iconKey = selectedIconKey,
                        backgroundColor = backgroundColor,
                        iconColor = iconColor
                    )
                    onAddCategory(
                        trimmedName,
                        selectedType,
                        encodedIconRes,
                        finalLimit
                    )
                    true
                } else {
                    false
                }
            }
        },
        onDismiss = onDismiss
    ) { clearFocus ->
        // Переключатель типа: Расход / Доход
        CategoryTypeSelector(
            selectedType = selectedType,
            onTypeSelected = { newType ->
                clearFocus()
                if (selectedType != newType) {
                    selectedType = newType
                    val defaultOption = CategoryStyleRegistry.getPickerOptions(newType).first()
                    // Пока пользователь не выбрал иконку или цвет вручную — подставляем подходящие под тип
                    if (!hasManuallySelectedIcon) {
                        selectedIconKey = defaultOption.key
                    }
                    if (!hasManuallySelectedColor) {
                        backgroundArgb = defaultOption.defaultStyle.backgroundColor.toArgb()
                        iconArgb = defaultOption.defaultStyle.iconColor.toArgb()
                    }
                }
            }
        )

        // Превью круглой иконки + поле названия
        CategoryNameWithPreviewRow(
            iconResId = selectedIconOption.iconResId,
            backgroundColor = backgroundColor,
            iconColor = iconColor,
            name = name,
            isError = isNameError,
            imeAction = if (selectedType == CategoryType.EXPENSE) {
                ImeAction.Next
            } else {
                ImeAction.Done
            },
            onNameChanged = { name = it },
            onPreviewClick = {
                clearFocus()
                isStylePanelVisible = !isStylePanelVisible
            },
            onDone = clearFocus
        )

        // Сетка иконок и раскрывающаяся панель цветов в одном контейнере
        CategoryIconAndStyleSection(
            options = iconOptions,
            selectedIconKey = selectedIconKey,
            selectedIconResId = selectedIconOption.iconResId,
            backgroundColor = backgroundColor,
            iconColor = iconColor,
            isStylePanelVisible = isStylePanelVisible,
            onIconClick = { key ->
                clearFocus()
                selectedIconKey = key
                hasManuallySelectedIcon = true
                isStylePanelVisible = true
            },
            onToggleStylePanel = {
                clearFocus()
                isStylePanelVisible = !isStylePanelVisible
            },
            onBackgroundPresetClick = { preset ->
                clearFocus()
                backgroundArgb = preset.backgroundColor.toArgb()
                iconArgb = preset.defaultIconColor.toArgb()
                hasManuallySelectedColor = true
            },
            onIconPresetClick = { color ->
                clearFocus()
                iconArgb = color.toArgb()
                hasManuallySelectedColor = true
            },
            onCustomColorsApplied = { newBg, newFg ->
                backgroundArgb = newBg.toArgb()
                iconArgb = newFg.toArgb()
                hasManuallySelectedColor = true
            },
            onClearFocus = clearFocus
        )

        // Опциональный лимит расхода (слот держит высоту, чтобы форма не скакала при смене типа)
        CategoryBudgetLimitSlot(
            isVisible = selectedType == CategoryType.EXPENSE,
            limitText = limitText,
            isLimitError = isLimitError,
            onLimitChange = { limitText = it },
            onDone = clearFocus
        )
    }
}

// =========================================================================
// 2. PREVIEW
// =========================================================================

@Preview(name = "1. Компактная — Светлая", showBackground = true)
@Composable
private fun AddCategorySheetLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddCategorySheet(
            onDismiss = {},
            onAddCategory = { _, _, _, _ -> }
        )
    }
}

@Preview(name = "2. Настройка цвета — Светлая", showBackground = true)
@Composable
private fun AddCategorySheetStyleExpandedLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddCategorySheetContent(
            initialType = CategoryType.EXPENSE,
            onDismiss = {},
            onAddCategory = { _, _, _, _ -> },
            initialName = "Спорт и фитнес",
            initialIconKey = "ic_category_sport",
            initialLimitText = "5000",
            initialStylePanelVisible = true
        )
    }
}

@Preview(name = "3. Настройка цвета — Тёмная", showBackground = true)
@Composable
private fun AddCategorySheetStyleExpandedDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AddCategorySheetContent(
            initialType = CategoryType.INCOME,
            onDismiss = {},
            onAddCategory = { _, _, _, _ -> },
            initialName = "Дивиденды",
            initialIconKey = "ic_category_dividends",
            initialStylePanelVisible = true
        )
    }
}

@Preview(name = "4. Ошибки валидации", showBackground = true)
@Composable
private fun AddCategorySheetValidationErrorPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddCategorySheetContent(
            initialType = CategoryType.EXPENSE,
            onDismiss = {},
            onAddCategory = { _, _, _, _ -> },
            initialLimitText = ".",
            initialShowValidationErrors = true
        )
    }
}
