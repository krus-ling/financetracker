package com.example.financetracker.feature.analytics.presentation.categorydetail.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.components.indicator.AppBudgetProgressBar
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitItemUi
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus

/**
 * Показывает сумму категории, статистику за период и месячный лимит для расходов.
 *
 * @param iconRes Ключ иконки и цветовой палитры категории.
 * @param periodTitle Подпись текущего периода или выбранного столбца графика.
 * @param totalAmountText Отформатированная сумма расходов или поступлений за период.
 * @param sharePercent Доля категории в расходах или доходах за период.
 * @param transactionCount Количество операций категории за период.
 * @param averageCheckText Отформатированный средний чек.
 * @param isIncome Признак доходной категории для выбора подписи и цвета суммы.
 * @param modifier Модификатор карточки.
 * @param isPeriodFocused Чип показывает выбранный столбец графика.
 * @param onPeriodClick Открывает выбор периода при нажатии на обычный чип.
 * @param onClearFocus Снимает фокус со столбца при нажатии на выделенный чип.
 * @param canManageLimit Доступность встроенного блока месячного лимита.
 * @param limitMonthName Название месяца для заголовка лимита, например «декабрь».
 * @param limitItem Данные лимита. Если лимит доступен и не задан, отображается действие «Задать».
 * @param onLimitClick Открывает детали или настройку лимита при нажатии на его блок.
 */
@Composable
fun CategoryAnalyticsHeroCard(
    iconRes: String?,
    periodTitle: String,
    totalAmountText: String,
    sharePercent: Int,
    transactionCount: Int,
    averageCheckText: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier,
    isPeriodFocused: Boolean = false,
    onPeriodClick: () -> Unit = {},
    onClearFocus: () -> Unit = {},
    canManageLimit: Boolean = false,
    limitMonthName: String = "",
    limitItem: BudgetLimitItemUi? = null,
    onLimitClick: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val dividerColor = colors.outline.copy(alpha = 0.45f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = if (canManageLimit) 14.dp else 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CategoryIcon(
                        iconRes = iconRes,
                        size = 44.dp,
                    )
                    HeroPeriodChip(
                        title = periodTitle,
                        isFocused = isPeriodFocused,
                        onClick = if (isPeriodFocused) onClearFocus else onPeriodClick,
                        modifier = Modifier.weight(1f, fill = false).padding(start = 12.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(
                            if (isIncome) R.string.analytics_detail_income_for_period
                            else R.string.analytics_detail_expenses_for_period,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = totalAmountText,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isIncome) appColors.income else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                HorizontalDivider(color = dividerColor)

                // Нижняя часть: 3 колонки показателей с разделителями
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeroStatColumn(
                        title = stringResource(
                            if (isIncome) R.string.analytics_detail_share_incomes
                            else R.string.analytics_detail_share_expenses
                        ),
                        value = "$sharePercent%",
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider(modifier = Modifier.height(28.dp), thickness = 1.dp, color = dividerColor)
                    HeroStatColumn(
                        title = stringResource(R.string.analytics_detail_operations_count),
                        value = transactionCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider(modifier = Modifier.height(28.dp), thickness = 1.dp, color = dividerColor)
                    HeroStatColumn(
                        title = stringResource(R.string.analytics_detail_average_check),
                        value = averageCheckText,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (canManageLimit) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = dividerColor,
                )
                HeroMonthlyLimit(
                    monthName = limitMonthName,
                    limitItem = limitItem,
                    onClick = onLimitClick,
                )
            }
        }
    }
}

/** Чип периода с отдельным оформлением для фокуса на столбце графика. */
@Composable
private fun HeroPeriodChip(
    title: String,
    isFocused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val iconColor = if (isFocused) colors.primary else colors.onSurfaceVariant

    Surface(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Button },
        shape = CircleShape,
        color = if (isFocused) colors.primaryContainer else colors.surfaceVariant,
        border = if (isFocused) null else BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.DateRange,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (isFocused) colors.primary else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
                imageVector = if (isFocused) Icons.Default.Close else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isFocused) {
                    stringResource(R.string.analytics_detail_chart_clear_focus_cd)
                } else {
                    null
                },
                tint = iconColor,
                modifier = Modifier.size(if (isFocused) 15.dp else 16.dp),
            )
        }
    }
}

/** Показывает состояние месячного лимита и открывает его детали или настройку. */
@Composable
private fun HeroMonthlyLimit(
    monthName: String,
    limitItem: BudgetLimitItemUi?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val modifier = Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = onClick)
        .semantics(mergeDescendants = true) {}

    if (limitItem == null) {
        Row(
            modifier = modifier
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.analytics_detail_limit_empty_title),
                style = typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.analytics_detail_limit_set_short_action),
                style = typography.labelMedium,
                color = colors.primary,
                fontWeight = FontWeight.SemiBold,
            )
            HeroLimitChevron()
        }
        return
    }

    val appColors = MaterialTheme.appColors
    val statusColor = when (limitItem.status) {
        BudgetLimitStatus.OK -> appColors.income
        BudgetLimitStatus.WARNING -> appColors.warn
        BudgetLimitStatus.EXCEEDED -> colors.error
    }
    val needsAttention = limitItem.status != BudgetLimitStatus.OK
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (monthName.isBlank()) {
                    stringResource(R.string.analytics_detail_budget_sheet_limit)
                } else {
                    stringResource(R.string.analytics_detail_budget_sheet_title, monthName)
                },
                style = typography.titleSmall,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${limitItem.percent}%",
                style = typography.labelMedium,
                color = statusColor,
                fontWeight = FontWeight.SemiBold,
            )
            HeroLimitChevron()
        }
        AppBudgetProgressBar(progress = limitItem.progress, fillColor = statusColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = stringResource(
                    R.string.analytics_detail_limit_spent_of,
                    limitItem.spentText.replace(' ', '\u00A0'),
                    limitItem.limitText.replace(' ', '\u00A0'),
                ),
                style = typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = limitItem.statusText,
                style = typography.bodySmall,
                color = if (needsAttention) statusColor else colors.onSurfaceVariant,
                fontWeight = if (needsAttention) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

/** Шеврон для перехода к деталям месячного лимита. */
@Composable
private fun HeroLimitChevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Вспомогательная колонка для отображения одной метрики сводки (заголовок + значение).
 *
 * @param title Описание показателя (например, «Доля в расходах»).
 * @param value Отформатированное значение показателя (например, «46%»).
 * @param modifier Модификатор контейнера колонки.
 */
@Composable
private fun HeroStatColumn(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "Лимит близок — светлая", widthDp = 360)
@Composable
private fun CategoryAnalyticsHeroCardLightPreview() {
    CategoryAnalyticsHeroCardPreview(
        darkTheme = false,
        limitItem = BudgetLimitItemUi(
            categoryId = "groceries",
            name = "Продукты",
            iconRes = "ic_category_groceries",
            spentText = "19 180 ₽",
            limitText = "20 000 ₽",
            percent = 96,
            progress = 0.96f,
            status = BudgetLimitStatus.WARNING,
            statusText = "Осталось 820 ₽",
        ),
    )
}

@Preview(name = "Лимит превышен, период в фокусе — тёмная", widthDp = 360)
@Composable
private fun CategoryAnalyticsHeroCardDarkPreview() {
    CategoryAnalyticsHeroCardPreview(
        darkTheme = true,
        periodTitle = "15 ноя 2025 – 21 дек 2026",
        isPeriodFocused = true,
        limitItem = BudgetLimitItemUi(
            categoryId = "groceries",
            name = "Продукты",
            iconRes = "ic_category_groceries",
            spentText = "32 450 ₽",
            limitText = "30 000 ₽",
            percent = 108,
            progress = 1.08f,
            status = BudgetLimitStatus.EXCEEDED,
            statusText = "Превышен на 2 450 ₽",
        ),
    )
}

@Preview(name = "Расход без лимита", widthDp = 360, fontScale = 1.3f)
@Composable
private fun CategoryAnalyticsHeroCardWithoutLimitPreview() {
    CategoryAnalyticsHeroCardPreview(darkTheme = false)
}

@Preview(name = "Доход", widthDp = 360)
@Composable
private fun CategoryAnalyticsHeroCardIncomePreview() {
    CategoryAnalyticsHeroCardPreview(darkTheme = false, isIncome = true)
}

@Composable
private fun CategoryAnalyticsHeroCardPreview(
    darkTheme: Boolean,
    periodTitle: String = "1–21 декабря 2026",
    isPeriodFocused: Boolean = false,
    isIncome: Boolean = false,
    limitItem: BudgetLimitItemUi? = null,
) {
    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CategoryAnalyticsHeroCard(
                iconRes = if (isIncome) "ic_category_salary" else "ic_category_groceries",
                periodTitle = periodTitle,
                totalAmountText = if (isIncome) "+85 000 ₽" else limitItem?.spentText ?: "32 450 ₽",
                sharePercent = if (isIncome) 72 else 46,
                transactionCount = if (isIncome) 2 else 18,
                averageCheckText = if (isIncome) "42 500 ₽" else "1 802 ₽",
                isIncome = isIncome,
                modifier = Modifier.padding(16.dp),
                isPeriodFocused = isPeriodFocused,
                canManageLimit = !isIncome,
                limitMonthName = "декабрь",
                limitItem = limitItem,
            )
        }
    }
}