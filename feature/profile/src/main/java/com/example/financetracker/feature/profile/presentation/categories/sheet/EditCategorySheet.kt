package com.example.financetracker.feature.profile.presentation.categories.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.core.uikit.util.toMoneyOrNull
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.categories.components.CategoryBudgetLimitSlot
import com.example.financetracker.feature.profile.presentation.categories.components.CategoryIconAndStyleSection
import com.example.financetracker.feature.profile.presentation.categories.components.CategoryNameWithPreviewRow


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
    onDeleteCategory: (() -> Unit)? = null,
    onHideCategory: (() -> Unit)? = null,
) {
    EditCategorySheetContent(
        category = category,
        onDismiss = onDismiss,
        onSaveCategory = onSaveCategory,
        onDeleteCategory = onDeleteCategory,
        onHideCategory = onHideCategory,
    )
}

/**
 * Внутреннее содержимое шторки [EditCategorySheet] с поддержкой предзаполненных
 * состояний для `@Preview`.
 *
 * @param category Исходная модель редактируемой категории.
 * @param onDismiss Колбэк закрытия шторки без сохранения.
 * @param onSaveCategory Колбэк сохранения обновлённой категории.
 * @param onDeleteCategory Колбэк удаления категории (`null` для системных категорий).
 * @param initialStylePanelVisible Начальное состояние панели выбора цветов.
 * @param previewName Начальное значение поля названия в `@Preview` для имитации правок.
 * @param previewLimitText Начальное значение поля лимита в `@Preview` для имитации правок и ошибок.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditCategorySheetContent(
    category: Category,
    onDismiss: () -> Unit,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (() -> Unit)? = null,
    onHideCategory: (() -> Unit)? = null,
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
            category.budgetLimit?.takeIf { it.isPositive }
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
    val isNameLocked = category.isSystem
    val effectiveName = if (isNameLocked) category.name else name
    val trimmedName = effectiveName.trim()
    val isNameValid = trimmedName.isNotEmpty()

    val parsedLimit = remember(category.type, limitText) {
        if (category.type == CategoryType.EXPENSE && limitText.isNotBlank()) {
            limitText.toMoneyOrNull()
        } else {
            null
        }
    }
    val isLimitFormatError = category.type == CategoryType.EXPENSE &&
            limitText.isNotBlank() &&
            (parsedLimit == null || parsedLimit.isNegative)

    val effectiveLimit = if (category.type == CategoryType.EXPENSE && !isLimitFormatError) {
        parsedLimit?.takeIf { it.isPositive }
    } else {
        initialLimit
    }

    val hasVisualChanges = selectedIconKey != initialIconKey ||
            backgroundArgb != initialBgArgb ||
            iconArgb != initialFgArgb

    val hasDataChanges = (!isNameLocked && trimmedName != category.name.trim()) ||
            hasVisualChanges ||
            (category.type == CategoryType.EXPENSE && effectiveLimit != initialLimit)

    // Кнопка «Сбросить» появляется и при промежуточных правках (пробелы, некорректный ввод)
    val hasResettableChanges = hasDataChanges ||
            (!isNameLocked && name != category.name) ||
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
        animateImeResize = true,
        title = "Редактирование",
        hasUnsavedChanges = hasResettableChanges,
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
                onDeleteCategory = onDeleteCategory,
                onHideCategory = onHideCategory,
            )
        }
    ) { clearFocus ->
        // Превью круглой иконки + поле названия
        CategoryNameWithPreviewRow(
            iconResId = selectedIconOption.iconResId,
            backgroundColor = backgroundColor,
            iconColor = iconColor,
            name = effectiveName,
            isError = !isNameValid,
            imeAction = if (category.type == CategoryType.EXPENSE) {
                ImeAction.Next
            } else {
                ImeAction.Done
            },
            onNameChanged = { if (!isNameLocked) name = it },
            onPreviewClick = {
                clearFocus()
                isStylePanelVisible = !isStylePanelVisible
            },
            onDone = clearFocus,
            nameReadOnly = isNameLocked,
            lockedSupportingText = if (isNameLocked) {
                stringResource(R.string.category_edit_system_name_locked)
            } else {
                null
            },
        )

        if (category.isSystemOther) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.appColors.primaryTint,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(AppIcons.Info),
                        contentDescription = null,
                        tint = MaterialTheme.appColors.primaryAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.category_edit_other_info),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.appColors.primaryAccent,
                    )
                }
            }
        }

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
    onDeleteCategory: (() -> Unit)?,
    onHideCategory: (() -> Unit)?,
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
                    painter = painterResource(AppIcons.Reset),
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

        if (onHideCategory != null) {
            val appColors = MaterialTheme.appColors
            Surface(
                onClick = {
                    focusManager.clearFocus(force = true)
                    onHideCategory()
                },
                shape = CircleShape,
                color = appColors.primaryTint,
                border = BorderStroke(1.dp, appColors.primaryAccent),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        painter = painterResource(AppIcons.EyeOff),
                        contentDescription = null,
                        tint = appColors.primaryAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.category_edit_hide_button),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = appColors.primaryAccent,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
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
                    painter = painterResource(AppIcons.Delete),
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
                budgetLimit = Money(25_000_00L),
                isSystem = true
            ),
            onDismiss = {},
            onSaveCategory = {},
            onDeleteCategory = null,
            onHideCategory = {},
        )
    }
}

@Preview(name = "1б. Системная «Другое» (Тёмная)", showBackground = true)
@Composable
private fun EditCategorySystemOtherDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        EditCategorySheet(
            category = Category(
                id = "other",
                name = Category.OTHER_CATEGORY_NAME,
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_other",
                isSystem = true,
            ),
            onDismiss = {},
            onSaveCategory = {},
            onDeleteCategory = null,
            onHideCategory = null,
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
                budgetLimit = Money(5_000_00L),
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
                budgetLimit = Money(5_000_00L),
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
                budgetLimit = Money(5_000_00L),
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