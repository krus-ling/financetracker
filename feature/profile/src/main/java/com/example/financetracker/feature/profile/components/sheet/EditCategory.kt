package com.example.financetracker.feature.profile.components.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.core.uikit.util.toAmountOrNull
import com.example.financetracker.feature.profile.components.category.CategoryBudgetLimitSlot
import com.example.financetracker.feature.profile.components.category.CategoryIconAndStyleSection
import com.example.financetracker.feature.profile.components.category.CategoryNameWithPreviewRow


// =========================================================================
// 1. ОСНОВНЫЕ КОМПОНЕНТЫ (ENTRY POINTS)
// =========================================================================

/**
 * Модальная шторка редактирования существующей категории доходов или расходов.
 *
 * Позволяет изменить название, иконку, цвета фона/штриха и (для расходов) месячный лимит,
 * сбросить несохранённые изменения или удалить пользовательскую категорию.
 * Кнопка «Сохранить» активна только при валидных полях и наличии изменений.
 *
 * @param category Текущая модель редактируемой категории.
 * @param onDismiss Колбэк закрытия шторки без сохранения.
 * @param onSaveCategory Колбэк сохранения обновлённой категории.
 * @param onDeleteCategory Колбэк удаления категории (`null` для системных категорий).
 */
@Composable
fun EditCategorySheet(
    category: Category,
    onDismiss: () -> Unit,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (() -> Unit)? = null
) {
    EditCategorySheetContent(
        category = category,
        onDismiss = onDismiss,
        onSaveCategory = onSaveCategory,
        onDeleteCategory = onDeleteCategory
    )
}

/**
 * Общий блок выбора иконки и настройки её цветов с диалогом расширенного HSV-пикера.
 *
 * Объединяет постраничную сетку иконок [CategoryIconGridSection], сворачиваемую панель
 * цветовых пресетов [CategoryStylePanel] и модальный выбор произвольного оттенка.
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditCategorySheetContent(
    category: Category,
    onDismiss: () -> Unit,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (() -> Unit)? = null,
    initialStylePanelVisible: Boolean = false,
    previewName: String? = null,
    previewLimitText: String? = null
) {
    val iconOptions = remember(category.type) {
        CategoryStyleRegistry.getPickerOptions(category.type)
    }

    // Исходные значения редактируемой категории для отслеживания изменений и сброса
    val initialIconKey = remember(category.id, category.iconRes, iconOptions) {
        val extractedKey = CategoryStyleRegistry.extractBaseKey(category.iconRes)
        iconOptions.firstOrNull { it.key == extractedKey }?.key ?: iconOptions.first().key
    }
    val initialStyle = remember(category.id, category.iconRes) {
        CategoryStyleRegistry.getStyle(category.iconRes)
    }
    val initialBgArgb = remember(initialStyle) { initialStyle.backgroundColor.toArgb() }
    val initialFgArgb = remember(initialStyle) { initialStyle.iconColor.toArgb() }
    val initialLimit = remember(category.id, category.budgetLimit, category.type) {
        if (category.type == CategoryType.EXPENSE) {
            category.budgetLimit?.takeIf { it > 0.0 }
        } else {
            null
        }
    }
    val initialLimitText = remember(initialLimit) {
        initialLimit?.let(AmountFormatter::formatForInput) ?: ""
    }

    // Текущее состояние полей формы
    var name by rememberSaveable(category.id) { mutableStateOf(previewName ?: category.name) }
    var selectedIconKey by rememberSaveable(category.id) { mutableStateOf(initialIconKey) }
    var backgroundArgb by rememberSaveable(category.id) { mutableIntStateOf(initialBgArgb) }
    var iconArgb by rememberSaveable(category.id) { mutableIntStateOf(initialFgArgb) }
    var limitText by rememberSaveable(category.id) { mutableStateOf(previewLimitText ?: initialLimitText) }

    var isStylePanelVisible by remember { mutableStateOf(initialStylePanelVisible) }
    var isSubmitting by remember { mutableStateOf(false) }

    val backgroundColor = Color(backgroundArgb)
    val iconColor = Color(iconArgb)
    val selectedIconOption = remember(iconOptions, selectedIconKey) {
        iconOptions.firstOrNull { it.key == selectedIconKey } ?: iconOptions.first()
    }

    // Валидация и вычисление изменений относительно исходной категории
    val trimmedName = name.trim()
    val isNameValid = trimmedName.isNotEmpty()

    val parsedLimit = remember(category.type, limitText) {
        if (category.type == CategoryType.EXPENSE && limitText.isNotBlank()) {
            limitText.toAmountOrNull()
        } else {
            null
        }
    }
    val isLimitFormatError = category.type == CategoryType.EXPENSE &&
            limitText.isNotBlank() &&
            (parsedLimit == null || !parsedLimit.isFinite() || parsedLimit < 0.0)

    val effectiveLimit = if (category.type == CategoryType.EXPENSE && !isLimitFormatError) {
        parsedLimit?.takeIf { it > 0.0 }
    } else {
        initialLimit
    }

    val hasVisualChanges = selectedIconKey != initialIconKey ||
            backgroundArgb != initialBgArgb ||
            iconArgb != initialFgArgb

    val hasDataChanges = trimmedName != category.name.trim() ||
            hasVisualChanges ||
            (category.type == CategoryType.EXPENSE && effectiveLimit != initialLimit)

    // Кнопка «Сбросить» появляется и при промежуточных правках (пробелы, некорректный ввод)
    val hasResettableChanges = hasDataChanges ||
            name != category.name ||
            limitText != initialLimitText

    val canSave = isNameValid && !isLimitFormatError && hasDataChanges && !isSubmitting

    val resetToInitial: () -> Unit = {
        name = category.name
        selectedIconKey = initialIconKey
        backgroundArgb = initialBgArgb
        iconArgb = initialFgArgb
        limitText = initialLimitText
    }

    AppFormBottomSheet(
        title = "Редактирование",
        primaryButtonText = "Сохранить",
        isPrimaryEnabled = canSave,
        onPrimaryClick = {
            if (!canSave) {
                false
            } else {
                isSubmitting = true
                val updatedIconRes = if (hasVisualChanges) {
                    CategoryStyleRegistry.encodeIconRes(
                        iconKey = selectedIconKey,
                        backgroundColor = backgroundColor,
                        iconColor = iconColor
                    )
                } else {
                    category.iconRes
                }
                val updatedLimit = if (category.type == CategoryType.EXPENSE) {
                    effectiveLimit
                } else {
                    null
                }
                onSaveCategory(
                    category.copy(
                        name = trimmedName,
                        iconRes = updatedIconRes,
                        budgetLimit = updatedLimit
                    )
                )
                true
            }
        },
        onDismiss = onDismiss,
        titleTrailingContent = {
            EditCategoryHeaderActions(
                canReset = hasResettableChanges,
                onReset = resetToInitial,
                onDeleteCategory = onDeleteCategory
            )
        }
    ) { clearFocus ->
        // Превью круглой иконки + поле названия
        CategoryNameWithPreviewRow(
            iconResId = selectedIconOption.iconResId,
            backgroundColor = backgroundColor,
            iconColor = iconColor,
            name = name,
            isError = !isNameValid,
            imeAction = if (category.type == CategoryType.EXPENSE) {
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

        // Сетка иконок и раскрывающаяся панель цветов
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
            },
            onIconPresetClick = { color ->
                clearFocus()
                iconArgb = color.toArgb()
            },
            onCustomColorsApplied = { newBg, newFg ->
                backgroundArgb = newBg.toArgb()
                iconArgb = newFg.toArgb()
            },
            onClearFocus = clearFocus
        )

        // Лимит расходов и быстрые чипы (только для категорий расходов)
        CategoryBudgetLimitSlot(
            isVisible = category.type == CategoryType.EXPENSE,
            limitText = limitText,
            isLimitError = isLimitFormatError,
            onLimitChange = { limitText = it },
            onDone = clearFocus,
            reserveSpaceWhenHidden = false
        )
    }
}

// =========================================================================
// 2. ПОДКОМПОНЕНТЫ ЗАГОЛОВКА
// =========================================================================

/**
 * Кнопки действий в правом углу заголовка шторки: контекстный сброс изменений
 * и кнопка удаления пользовательской категории.
 *
 * @param canReset Показывать ли кнопку «Сбросить» (активно при наличии правок).
 * @param onReset Колбэк отката всех полей формы к исходному состоянию категории.
 * @param onDeleteCategory Колбэк удаления категории (`null` скрывает корзину).
 */
@Composable
private fun EditCategoryHeaderActions(
    canReset: Boolean,
    onReset: () -> Unit,
    onDeleteCategory: (() -> Unit)?
) {
    val focusManager = LocalFocusManager.current

    Row(
        modifier = Modifier.heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AnimatedVisibility(
            visible = canReset,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            TextButton(
                onClick = {
                    focusManager.clearFocus(force = true)
                    onReset()
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Сбросить изменения",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Сбросить",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (onDeleteCategory != null) {
            IconButton(
                onClick = {
                    focusManager.clearFocus(force = true)
                    onDeleteCategory()
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Удалить категорию",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// =========================================================================
// 3. PREVIEW
// =========================================================================

@Preview(name = "1. Системная категория (Расход)", showBackground = true)
@Composable
private fun EditCategorySystemExpensePreview() {
    FinancetrackerTheme(darkTheme = false) {
        EditCategorySheet(
            category = Category(
                id = "1",
                name = "Продукты",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_groceries",
                budgetLimit = 25_000.0,
                isSystem = true
            ),
            onDismiss = {},
            onSaveCategory = {},
            onDeleteCategory = null
        )
    }
}

@Preview(name = "2. Пользовательская + цвета (Тёмная)", showBackground = true)
@Composable
private fun EditCategoryCustomDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        EditCategorySheetContent(
            category = Category(
                id = "2",
                name = "Спорт и фитнес",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_sport|E7EEFA|3A74D6",
                budgetLimit = 5_000.0,
                isSystem = false
            ),
            onDismiss = {},
            onSaveCategory = {},
            onDeleteCategory = {},
            initialStylePanelVisible = true
        )
    }
}

@Preview(name = "3. Категория дохода", showBackground = true)
@Composable
private fun EditCategoryIncomePreview() {
    FinancetrackerTheme(darkTheme = false) {
        EditCategorySheet(
            category = Category(
                id = "3",
                name = "Подработка",
                type = CategoryType.INCOME,
                iconRes = "ic_category_freelance",
                isSystem = false
            ),
            onDismiss = {},
            onSaveCategory = {},
            onDeleteCategory = {}
        )
    }
}

@Preview(name = "4. Есть изменения (Сбросить + Сохранить)", showBackground = true)
@Composable
private fun EditCategoryModifiedPreview() {
    FinancetrackerTheme(darkTheme = false) {
        EditCategorySheetContent(
            category = Category(
                id = "2",
                name = "Спорт и фитнес",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_sport|E7EEFA|3A74D6",
                budgetLimit = 5_000.0,
                isSystem = false
            ),
            onDismiss = {},
            onSaveCategory = {},
            onDeleteCategory = {},
            previewName = "Тренажёрный зал",
            previewLimitText = "10000"
        )
    }
}

@Preview(name = "5. Ошибки валидации (Тёмная)", showBackground = true)
@Composable
private fun EditCategoryValidationErrorDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        EditCategorySheetContent(
            category = Category(
                id = "2",
                name = "Спорт и фитнес",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_sport|E7EEFA|3A74D6",
                budgetLimit = 5_000.0,
                isSystem = false
            ),
            onDismiss = {},
            onSaveCategory = {},
            onDeleteCategory = {},
            previewName = "",
            previewLimitText = "."
        )
    }
}