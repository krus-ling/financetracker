package com.example.financetracker.feature.profile.components.category

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.uikit.components.category.CategoryIconOption
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry
import com.example.financetracker.core.uikit.components.indicator.AppPagerIndicator
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.OnPrimary2
import com.example.financetracker.core.uikit.theme.Primary
import com.example.financetracker.core.uikit.theme.PrimaryTint
import kotlin.collections.chunked

// Параметры сетки иконок
private const val IconGridColumns = 6
private const val IconGridRows = 3
private const val IconPageSize = IconGridColumns * IconGridRows

private val IconCellHeight = 46.dp
private val IconGridSpacing = 6.dp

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
fun CategoryIconGridSection(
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

    LaunchedEffect(options, selectedPageIndex) {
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
            key(isStylePanelVisible) {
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

@Preview(name = "Светлая", showBackground = true)
@Composable
private fun CategoryIconGridSectionLightPreview() {
    val options = remember { CategoryStyleRegistry.getPickerOptions(CategoryType.EXPENSE) }
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                CategoryIconGridSection(
                    options = options,
                    selectedIconKey = "ic_category_groceries",
                    isStylePanelVisible = false,
                    onIconClick = {},
                    onToggleStylePanel = {}
                )
            }
        }
    }
}

@Preview(name = "Тёмная (цвета открыты)", showBackground = true)
@Composable
private fun CategoryIconGridSectionDarkPreview() {
    val options = remember { CategoryStyleRegistry.getPickerOptions(CategoryType.INCOME) }
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                CategoryIconGridSection(
                    options = options,
                    selectedIconKey = "ic_category_salary",
                    isStylePanelVisible = true,
                    onIconClick = {},
                    onToggleStylePanel = {}
                )
            }
        }
    }
}