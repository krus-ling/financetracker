package com.example.financetracker.feature.profile.components.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.uikit.components.category.CategoryColorPreset
import com.example.financetracker.core.uikit.components.category.CategoryIconOption
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry
import com.example.financetracker.core.uikit.components.color.AppColorPickerDialog
import com.example.financetracker.core.uikit.components.color.ColorPickerTarget
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.components.indicator.AppPagerIndicator
import com.example.financetracker.core.uikit.components.input.AmountInputField
import com.example.financetracker.core.uikit.components.input.AppTextField
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.components.transaction.CategoryTypeSelector
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.InkPrimary
import com.example.financetracker.core.uikit.theme.OnPrimary2
import com.example.financetracker.core.uikit.theme.Primary
import com.example.financetracker.core.uikit.theme.PrimaryTint
import com.example.financetracker.core.uikit.util.toAmountOrNull

// Ограничения формы и параметры сетки иконок / цветовых образцов
private const val MaxCategoryNameLength = 25
private const val IconGridColumns = 6
private const val IconGridRows = 3
private const val IconPageSize = IconGridColumns * IconGridRows

private val IconCellHeight = 46.dp
private val IconGridSpacing = 6.dp
private val SwatchSize = 30.dp
private val SwatchSpacing = 8.dp

private val RainbowRingColors = listOf(
    Color(0xFFEF4444),
    Color(0xFFF59E0B),
    Color(0xFF22C55E),
    Color(0xFF06B6D4),
    Color(0xFF3B82F6),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Color(0xFFEF4444)
)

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
internal fun AddCategorySheet(
    initialType: CategoryType = CategoryType.EXPENSE,
    onDismiss: () -> Unit,
    onAddCategory: (name: String, type: CategoryType, iconRes: String, budgetLimit: Double?) -> Unit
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
    onAddCategory: (name: String, type: CategoryType, iconRes: String, budgetLimit: Double?) -> Unit,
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
    var colorPickerTarget by remember { mutableStateOf<ColorPickerTarget?>(null) }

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
            limitText.toAmountOrNull()
        } else null
    }
    val isLimitError = showValidationErrors &&
            selectedType == CategoryType.EXPENSE &&
            limitText.isNotBlank() &&
            (parsedLimit == null || !parsedLimit.isFinite() || parsedLimit < 0.0)

    AppFormBottomSheet(
        title = "Новая категория",
        primaryButtonText = "Создать",
        isPrimaryEnabled = !isSubmitting,
        onPrimaryClick = {
            if (isSubmitting) {
                false
            } else {
                showValidationErrors = true
                if (trimmedName.isNotEmpty() && !isLimitError) {
                    isSubmitting = true
                    val finalLimit = parsedLimit?.takeIf { it > 0.0 }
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
            onNameChanged = { input ->
                if (input.length <= MaxCategoryNameLength) {
                    name = input
                }
            },
            onPreviewClick = {
                clearFocus()
                isStylePanelVisible = !isStylePanelVisible
            },
            onDone = clearFocus
        )

        // Сетка иконок и раскрывающаяся панель цветов в одном контейнере
        Column(modifier = Modifier.fillMaxWidth()) {
            CategoryIconGridSection(
                options = iconOptions,
                selectedIconKey = selectedIconKey,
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
                }
            )

            // Панель настройки цвета фона и цвета иконки (отступ сжимается вместе с анимацией)
            AnimatedVisibility(
                visible = isStylePanelVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                CategoryStylePanel(
                    backgroundColor = backgroundColor,
                    iconColor = iconColor,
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
                    onOpenCustomPicker = { target ->
                        clearFocus()
                        colorPickerTarget = target
                    },
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }

        // Опциональный лимит расхода (слот держит высоту, чтобы форма не скакала при смене типа)
        CategoryBudgetLimitSlot(
            isVisible = selectedType == CategoryType.EXPENSE,
            limitText = limitText,
            isLimitError = isLimitError,
            onLimitChange = { limitText = it },
            onDone = clearFocus
        )
    }

    // Расширенный HSV-пикер для выбора произвольного цвета фона или иконки
    colorPickerTarget?.let { target ->
        AppColorPickerDialog(
            iconResId = selectedIconOption.iconResId,
            initialBackgroundColor = backgroundColor,
            initialIconColor = iconColor,
            initialTarget = target,
            onDismiss = { colorPickerTarget = null },
            onApply = { newBg, newFg ->
                backgroundArgb = newBg.toArgb()
                iconArgb = newFg.toArgb()
                colorPickerTarget = null
                hasManuallySelectedColor = true
            }
        )
    }
}

// =========================================================================
// 2. ПОДКОМПОНЕНТЫ ИНТЕРФЕЙСА
// =========================================================================

/**
 * Верхняя строка формы: кликабельное превью круглой иконки слева и поле ввода названия справа.
 *
 * @param iconResId Drawable-ресурс выбранной иконки.
 * @param backgroundColor Текущий цвет фона кружка превью.
 * @param iconColor Текущий цвет штриха иконки.
 * @param name Текущее значение поля названия.
 * @param isError Показывать ли состояние ошибки валидации под полем названия.
 * @param imeAction Действие экранной клавиатуры (Next или Done).
 * @param onNameChanged Колбэк изменения текста названия.
 * @param onPreviewClick Колбэк нажатия на круглое превью для открытия/скрытия панели цветов.
 * @param onDone Колбэк завершения ввода с клавиатуры.
 */
@Composable
private fun CategoryNameWithPreviewRow(
    iconResId: Int,
    backgroundColor: Color,
    iconColor: Color,
    name: String,
    isError: Boolean,
    imeAction: ImeAction,
    onNameChanged: (String) -> Unit,
    onPreviewClick: () -> Unit,
    onDone: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CategoryIconPreviewBadge(
            iconResId = iconResId,
            backgroundColor = backgroundColor,
            iconColor = iconColor,
            onClick = onPreviewClick
        )
        AppTextField(
            value = name,
            onValueChange = onNameChanged,
            label = "Название",
            placeholder = "Например, Спорт или Авто",
            isError = isError,
            errorMessage = "Введите название категории",
            supportingText = if (!isError && name.isNotEmpty()) {
                {
                    Text(
                        text = "${name.length}/$MaxCategoryNameLength",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { onDone() }
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Кликабельное круглое превью категории со значком палитры в правом нижнем углу.
 *
 * @param iconResId Drawable-ресурс отображаемой иконки.
 * @param backgroundColor Цвет фона круглой подложки.
 * @param iconColor Цвет контура иконки.
 * @param onClick Колбэк нажатия на превью.
 */
@Composable
private fun CategoryIconPreviewBadge(
    iconResId: Int,
    backgroundColor: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AppCircleIcon(
            iconRes = iconResId,
            backgroundColor = backgroundColor,
            iconTint = iconColor,
            size = 50.dp,
            modifier = Modifier.border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = CircleShape
            )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = "Настроить цвета",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

/**
 * Секция выбора иконки: заголовок с кнопкой переключения панели цветов,
 * постраничная сетка 3x6 ([HorizontalPager]) и индикатор страниц.
 *
 * @param options Список иконок для текущего типа категории.
 * @param selectedIconKey Ключ активной иконки.
 * @param isStylePanelVisible Раскрыта ли панель настройки цветов.
 * @param onIconClick Колбэк выбора иконки по её ключу.
 * @param onToggleStylePanel Колбэк открытия/скрытия панели настройки цветов.
 */
@Composable
private fun CategoryIconGridSection(
    options: List<CategoryIconOption>,
    selectedIconKey: String,
    isStylePanelVisible: Boolean,
    onIconClick: (String) -> Unit,
    onToggleStylePanel: () -> Unit
) {
    val pages = remember(options) {
        options.chunked(IconPageSize).map { page -> page.chunked(IconGridColumns) }
    }
    val selectedPageIndex = remember(options, selectedIconKey) {
        val idx = options.indexOfFirst { it.key == selectedIconKey }
        if (idx >= 0) idx / IconPageSize else 0
    }
    val pagerState = rememberPagerState(
        initialPage = selectedPageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)),
        pageCount = { pages.size }
    )

    LaunchedEffect(options) {
        if (selectedPageIndex in pages.indices && pagerState.currentPage != selectedPageIndex) {
            pagerState.animateScrollToPage(selectedPageIndex)
        }
    }

    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val selectedBg = if (isDarkTheme) Primary.copy(alpha = 0.22f) else PrimaryTint
    val selectedTint = if (isDarkTheme) OnPrimary2 else Primary

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Иконка",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (isStylePanelVisible) "Скрыть цвета" else "Нажмите для настройки цвета",
                style = MaterialTheme.typography.labelSmall,
                color = Primary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleStylePanel)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        if (pages.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) { pageIndex ->
                CategoryIconGridPage(
                    pageRows = pages[pageIndex],
                    selectedIconKey = selectedIconKey,
                    selectedBg = selectedBg,
                    selectedTint = selectedTint,
                    onIconClick = onIconClick
                )
            }
            if (pages.size > 1) {
                AppPagerIndicator(
                    pageCount = pages.size,
                    currentPage = pagerState.currentPage,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

/**
 * Одна страница сетки выбора иконок размером [IconGridRows] x [IconGridColumns].
 *
 * @param pageRows Строки с опциями иконок для текущей страницы.
 * @param selectedIconKey Ключ текущей выбранной иконки.
 * @param selectedBg Цвет фона выделенной ячейки.
 * @param selectedTint Цвет штриха иконки в выделенной ячейке.
 * @param onIconClick Колбэк выбора иконки по ключу.
 */
@Composable
private fun CategoryIconGridPage(
    pageRows: List<List<CategoryIconOption>>,
    selectedIconKey: String,
    selectedBg: Color,
    selectedTint: Color,
    onIconClick: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(IconGridSpacing)
    ) {
        repeat(IconGridRows) { rowIndex ->
            val rowOptions = pageRows.getOrNull(rowIndex).orEmpty()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(IconGridSpacing)
            ) {
                rowOptions.forEach { option ->
                    CategoryIconGridCell(
                        option = option,
                        isSelected = option.key == selectedIconKey,
                        selectedBg = selectedBg,
                        selectedTint = selectedTint,
                        onClick = { onIconClick(option.key) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Добиваем неполную последнюю строку пустыми слотами для ровной сетки
                repeat(IconGridColumns - rowOptions.size) {
                    Spacer(
                        modifier = Modifier
                            .weight(1f)
                            .height(IconCellHeight)
                    )
                }
            }
        }
    }
}

/**
 * Отдельная ячейка с контурной иконкой внутри сетки выбора.
 *
 * @param option Элемент каталога иконок.
 * @param isSelected Признак того, что эта иконка сейчас выбрана.
 * @param selectedBg Цвет фона ячейки в выбранном состоянии.
 * @param selectedTint Цвет иконки в выбранном состоянии.
 * @param onClick Колбэк нажатия на ячейку.
 * @param modifier Внешний модификатор (обычно `weight(1f)` в строке сетки).
 */
@Composable
private fun CategoryIconGridCell(
    option: CategoryIconOption,
    isSelected: Boolean,
    selectedBg: Color,
    selectedTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(IconCellHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) selectedBg else Color.Transparent)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = Primary,
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = option.iconResId),
            contentDescription = null,
            tint = if (isSelected) {
                selectedTint
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Раскрывающаяся карточка выбора цвета фона кружка и цвета контура иконки.
 *
 * Выбор пресета фона автоматически подбирает парный оттенок иконки, после чего
 * пользователь может изменить цвет самой иконки или открыть полную палитру кнопкой «Ещё».
 *
 * @param backgroundColor Текущий выбранный цвет фона.
 * @param iconColor Текущий выбранный цвет иконки.
 * @param onBackgroundPresetClick Колбэк выбора готового пресета фона (с парным цветом иконки).
 * @param onIconPresetClick Колбэк выбора готового цвета для штриха иконки.
 * @param onOpenCustomPicker Колбэк открытия расширенного HSV-пикера для фона или иконки.
 * @param modifier Внешний модификатор контейнера панели.
 */
@Composable
private fun CategoryStylePanel(
    backgroundColor: Color,
    iconColor: Color,
    onBackgroundPresetClick: (CategoryColorPreset) -> Unit,
    onIconPresetClick: (Color) -> Unit,
    onOpenCustomPicker: (ColorPickerTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgPresets = CategoryStyleRegistry.BackgroundPresets
    val fgPresets = CategoryStyleRegistry.IconColorPresets
    val isCustomBg = remember(backgroundColor) {
        bgPresets.none { it.backgroundColor.toArgb() == backgroundColor.toArgb() }
    }
    val isCustomFg = remember(iconColor) {
        fgPresets.none { it.toArgb() == iconColor.toArgb() }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ColorSwatchRow(
            title = "Цвет фона кружка",
            customColor = backgroundColor,
            isCustomActive = isCustomBg,
            onOpenCustomPicker = { onOpenCustomPicker(ColorPickerTarget.BACKGROUND) }
        ) {
            bgPresets.forEach { preset ->
                ColorSwatchCircle(
                    color = preset.backgroundColor,
                    checkColor = preset.defaultIconColor,
                    isSelected = preset.backgroundColor.toArgb() == backgroundColor.toArgb(),
                    onClick = { onBackgroundPresetClick(preset) }
                )
            }
        }

        ColorSwatchRow(
            title = "Цвет иконки",
            customColor = iconColor,
            isCustomActive = isCustomFg,
            onOpenCustomPicker = { onOpenCustomPicker(ColorPickerTarget.ICON) }
        ) {
            fgPresets.forEach { color ->
                val checkTint = if (color.luminance() > 0.6f) InkPrimary else Color.White
                ColorSwatchCircle(
                    color = color,
                    checkColor = checkTint,
                    isSelected = color.toArgb() == iconColor.toArgb(),
                    onClick = { onIconPresetClick(color) }
                )
            }
        }
    }
}

/**
 * Строка выбора цвета внутри [CategoryStylePanel]: заголовок, горизонтальная лента
 * пресетов и завершающая кнопка «Ещё» для произвольного цвета.
 *
 * @param title Подпись группы цветов.
 * @param customColor Текущий активный цвет (отображается в индикаторе кнопки «Ещё», если выбран нестандартный оттенок).
 * @param isCustomActive Выбран ли цвет не из базовых пресетов.
 * @param onOpenCustomPicker Колбэк открытия расширенного HSV-пикера.
 * @param swatches Набор кружков [ColorSwatchCircle], передаваемых в ленту.
 */
@Composable
private fun ColorSwatchRow(
    title: String,
    customColor: Color,
    isCustomActive: Boolean,
    onOpenCustomPicker: () -> Unit,
    swatches: @Composable RowScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SwatchSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            swatches()
            MoreColorButton(
                customColor = customColor,
                isCustomActive = isCustomActive,
                onClick = onOpenCustomPicker
            )
        }
    }
}

/**
 * Кружок цветового пресета с галочкой при активном выборе.
 *
 * @param color Цвет заливки кружка.
 * @param checkColor Цвет галочки внутри кружка.
 * @param isSelected Выбран ли данный цвет.
 * @param onClick Колбэк выбора цвета.
 */
@Composable
private fun ColorSwatchCircle(
    color: Color,
    checkColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(SwatchSize)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) Primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = checkColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Кнопка «Ещё» в конце палитры пресетов, открывающая расширенный выбор цвета.
 *
 * @param customColor Кастомный цвет, показываемый вместо радужного кружка при [isCustomActive].
 * @param isCustomActive Признак того, что активен цвет вне списка базовых пресетов.
 * @param onClick Колбэк открытия [AppColorPickerDialog].
 */
@Composable
private fun MoreColorButton(
    customColor: Color,
    isCustomActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(SwatchSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (isCustomActive) 2.dp else 1.dp,
                color = if (isCustomActive) Primary else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
        ) {
            if (isCustomActive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(customColor)
                        .border(0.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            } else {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(brush = Brush.sweepGradient(RainbowRingColors))
                }
            }
        }
        Text(
            text = "Ещё",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Слот ввода опционального месячного лимита для категории расходов.
 *
 * Резервирует высоту поля с помощью невидимой подложки с учетом масштаба шрифта,
 * чтобы при переключении «Расход / Доход» форма и нижние кнопки не смещались по вертикали.
 *
 * @param isVisible Показывать ли поле ввода (активно только для типа [CategoryType.EXPENSE]).
 * @param limitText Текущее строковое значение лимита.
 * @param isLimitError Признак ошибки валидации введённой суммы.
 * @param onLimitChange Колбэк изменения текста лимита.
 * @param onDone Колбэк завершения ввода с клавиатуры.
 */
@Composable
private fun CategoryBudgetLimitSlot(
    isVisible: Boolean,
    limitText: String,
    isLimitError: Boolean,
    onLimitChange: (String) -> Unit,
    onDone: () -> Unit
) {
    val fieldLabel = "Месячный лимит (необязательно)"
    val fieldPlaceholder = "0"

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        // Невидимая подложка фиксирует точную высоту поля в режиме «Доход» и во время fade-анимации
        AmountInputField(
            value = "",
            onValueChange = {},
            label = fieldLabel,
            placeholder = fieldPlaceholder,
            enabled = false,
            readOnly = true,
            modifier = Modifier
                .alpha(0f)
                .clearAndSetSemantics {}
        )

        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            AmountInputField(
                value = limitText,
                onValueChange = onLimitChange,
                label = fieldLabel,
                placeholder = fieldPlaceholder,
                isError = isLimitError,
                errorMessage = "Введите корректную сумму лимита",
                onDone = onDone
            )
        }
    }
}

// =========================================================================
// 3. PREVIEW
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