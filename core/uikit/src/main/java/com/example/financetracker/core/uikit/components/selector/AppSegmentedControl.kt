package com.example.financetracker.core.uikit.components.selector

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Универсальный сегментированный переключатель со скользящей анимацией плашки.
 *
 * @param items Список вариантов любого типа [T].
 * @param selectedItem Текущий выбранный элемент.
 * @param onItemSelected Колбэк при клике на сегмент.
 * @param modifier Модификатор контейнера компонента.
 * @param trackColor Цвет фона подложки трека (по умолчанию [MaterialTheme.colorScheme.surfaceVariant]).
 * @param indicatorColor Цвет анимируемой скользящей плашки (по умолчанию [MaterialTheme.colorScheme.surface]).
 * @param indicatorPosition Необязательный лямбда-провайдер непрерывной позиции плашки (например, из `HorizontalPager`).
 * @param label Функция маппинга элемента в текстовую подпись.
 */
@Composable
fun <T> AppSegmentedControl(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    indicatorColor: Color = MaterialTheme.colorScheme.surface,
    indicatorPosition: (() -> Float)? = null,
    label: (T) -> String = { it.toString() }
) {
    if (items.isEmpty()) return

    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .background(trackColor)
            .padding(4.dp)
    ) {
        val tabWidth = maxWidth / items.size

        // Анимация движения плашки в долях ширины сегмента (корректно пересчитывается при ресайзе)
        val animatedIndex by animateFloatAsState(
            targetValue = selectedIndex.toFloat(),
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "indicatorIndex"
        )

        // Скользящая плашка
        Box(
            modifier = Modifier
                .width(tabWidth)
                .fillMaxHeight()
                .offset {
                    val position = (indicatorPosition?.invoke() ?: animatedIndex)
                        .coerceIn(0f, (items.size - 1).toFloat())
                    IntOffset(x = (tabWidth.toPx() * position).roundToInt(), y = 0)
                }
                .shadow(elevation = 2.dp, shape = CircleShape)
                .background(indicatorColor, CircleShape)
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = CircleShape
                )
        )

        // Текстовые метки и кликабельные зоны поверх плашки
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index

                // Плавное перетекание цвета текста
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(durationMillis = 200),
                    label = "textColor"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            onItemSelected(item)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label(item),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Сегментированный переключатель типа финансовой операции (Расход / Доход / Перевод).
 * Специализированная обёртка для создания операций (обратная совместимость).
 */
@Composable
fun TransactionTypeSelector(
    selectedType: TransactionType,
    onTypeSelected: (TransactionType) -> Unit,
    modifier: Modifier = Modifier
) {
    val expenseLabel = stringResource(R.string.transaction_type_expense)
    val incomeLabel = stringResource(R.string.transaction_type_income)
    val transferLabel = stringResource(R.string.transaction_type_transfer)

    val types = remember(expenseLabel, incomeLabel, transferLabel) {
        listOf(
            TransactionType.EXPENSE to expenseLabel,
            TransactionType.INCOME to incomeLabel,
            TransactionType.TRANSFER to transferLabel
        )
    }
    AppSegmentedControl(
        items = remember { types.map { it.first } },
        selectedItem = selectedType,
        onItemSelected = onTypeSelected,
        label = { type -> types.firstOrNull { it.first == type }?.second.orEmpty() },
        modifier = modifier
    )
}

/**
 * Сегментированный переключатель типа категории (Расход / Доход).
 */
@Composable
fun CategoryTypeSelector(
    selectedType: CategoryType,
    onTypeSelected: (CategoryType) -> Unit,
    modifier: Modifier = Modifier
) {
    val expenseLabel = stringResource(R.string.transaction_type_expense)
    val incomeLabel = stringResource(R.string.transaction_type_income)

    val types = remember(expenseLabel, incomeLabel) {
        listOf(
            CategoryType.EXPENSE to expenseLabel,
            CategoryType.INCOME to incomeLabel
        )
    }
    AppSegmentedControl(
        items = remember { types.map { it.first } },
        selectedItem = selectedType,
        onItemSelected = onTypeSelected,
        label = { type -> types.firstOrNull { it.first == type }?.second.orEmpty() },
        modifier = modifier
    )
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun TransactionTypeSelectorLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        TransactionTypeSelector(
            selectedType = TransactionType.EXPENSE,
            onTypeSelected = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Dark Theme", showBackground = true)
@Composable
private fun TransactionTypeSelectorDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        TransactionTypeSelector(
            selectedType = TransactionType.EXPENSE,
            onTypeSelected = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Category Type Selector - Light", showBackground = true)
@Composable
private fun CategoryTypeSelectorLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        CategoryTypeSelector(
            selectedType = CategoryType.EXPENSE,
            onTypeSelected = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Category Type Selector - Dark", showBackground = true)
@Composable
private fun CategoryTypeSelectorDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        CategoryTypeSelector(
            selectedType = CategoryType.INCOME,
            onTypeSelected = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}