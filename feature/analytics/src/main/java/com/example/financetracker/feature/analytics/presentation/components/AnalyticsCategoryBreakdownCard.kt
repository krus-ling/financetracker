package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.theme.CategoryPalette
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.presentation.model.CategoryBreakdownItemUi

/**
 * Секция «Категории» на экране аналитики.
 *
 * Отображает заголовок секции и карточку-список (внутри [Column]) категорий
 * с указанием потраченной суммы и доли от общего объёма (прогресс-бар). 
 * Позволяет выделять строку по `categoryId`.
 *
 * @param items Список UI-моделей категорий для отображения. Если пуст — секция не отрисовывается.
 * @param selectedCategoryId Идентификатор текущей выбранной категории (строка будет подсвечена). Если null — ничего не выбрано.
 * @param onCategoryClick Вызывается при нажатии на строку с категорией (передача `categoryId`).
 * @param modifier Модификатор контейнера.
 * @param sectionTitle Заголовок секции, по умолчанию "Категории".
 */
@Composable
fun AnalyticsCategoryBreakdownCard(
    items: List<CategoryBreakdownItemUi>,
    selectedCategoryId: String?,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    sectionTitle: String = stringResource(R.string.analytics_categories_title),
) {
    // при items.isEmpty() секция ничего не отрисовывает (return), чтобы не показывать пустую рамку
    if (items.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.analytics_categories_share_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    CategoryBreakdownRow(
                        item = item,
                        isSelected = item.id == selectedCategoryId,
                        onClick = { onCategoryClick(item.id) }
                    )

                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Одна строка разбивки по категории (элемент списка [AnalyticsCategoryBreakdownCard]).
 * 
 * Отображает иконку, название категории, долю в процентах, абсолютную сумму и 
 * прогресс-бар доли в общем объёме.
 *
 * @param item UI-модель данных для текущей категории.
 * @param isSelected Флаг выделения (подсвечивает фон строки, если категория выбрана).
 * @param onClick Вызывается при нажатии на строку.
 */
@Composable
private fun CategoryBreakdownRow(
    item: CategoryBreakdownItemUi,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    // Подсвечиваем строку, если эта категория сейчас выбрана пользователем
    val rowBackground = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        Color.Transparent
    }

    // Защита от NaN / Infinity
    val safeFraction = if (item.fraction.isFinite()) item.fraction.coerceIn(0f, 1f) else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        
        CategoryIcon(
            iconRes = item.iconRes,
            size = 38.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = item.amountText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Нижняя строка: полоса прогресса
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(safeFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(item.accentColor)
                    )
                }

                Text(
                    text = "${item.percent}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = 36.dp)
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(name = "1. Категории (Светлая, с выделением)", showBackground = true)
@Composable
private fun AnalyticsCategoryBreakdownLightPreview() {
    val sampleItems = listOf(
        CategoryBreakdownItemUi("1", "Жильё", "ic_category_housing", "32 000 ₽", 46, 0.46f, CategoryPalette[3]),
        CategoryBreakdownItemUi("2", "Продукты", "ic_category_groceries", "20 900 ₽", 30, 0.30f, CategoryPalette[0]),
        CategoryBreakdownItemUi("3", "Кафе и рестораны", "ic_category_cafe", "8 450 ₽", 12, 0.12f, CategoryPalette[1]),
        CategoryBreakdownItemUi("4", "Развлечения", "ic_category_entertainment", "3 600 ₽", 5, 0.05f, CategoryPalette[7]),
        CategoryBreakdownItemUi("5", "Транспорт", "ic_category_transport", "2 340 ₽", 3, 0.03f, CategoryPalette[2])
    )
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsCategoryBreakdownCard(
                items = sampleItems,
                selectedCategoryId = "2",
                onCategoryClick = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "2. Категории (Тёмная, длинные названия)", showBackground = true)
@Composable
private fun AnalyticsCategoryBreakdownDarkPreview() {
    val sampleItems = listOf(
        CategoryBreakdownItemUi(
            id = "1",
            name = "Кафе и рестораны",
            iconRes = "ic_category_cafe",
            amountText = "1 250 000 ₽",
            percent = 68,
            fraction = 0.68f,
            accentColor = CategoryPalette[1]
        ),
        CategoryBreakdownItemUi(
            id = "2",
            name = "Коммунальные услуги и интернет",
            iconRes = "ic_category_internet",
            amountText = "420 500 ₽",
            percent = 23,
            fraction = 0.23f,
            accentColor = CategoryPalette[5]
        ),
        CategoryBreakdownItemUi(
            id = "3",
            name = "Здоровье и аптеки",
            iconRes = "ic_category_health",
            amountText = "165 000 ₽",
            percent = 9,
            fraction = 0.09f,
            accentColor = CategoryPalette[4]
        )
    )
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsCategoryBreakdownCard(
                items = sampleItems,
                selectedCategoryId = null,
                onCategoryClick = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}