package com.example.financetracker.feature.analytics.presentation.dynamics

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.domain.CategoryMover
import com.example.financetracker.feature.analytics.domain.DynamicsComparisonInsight
import com.example.financetracker.feature.analytics.domain.DynamicsPeakMetric
import com.example.financetracker.feature.analytics.domain.DynamicsSummaryInsight
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import com.example.financetracker.feature.analytics.presentation.AnalyticsViewModel
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatMonthLabel
import com.example.financetracker.feature.analytics.presentation.formatMoneyText
import java.time.LocalDate
import java.time.YearMonth

/**
 * Карточка «Итоги» вкладки «Динамика».
 *
 * Показывает крупный итог (сэкономлено / дефицит) с пилюлей доли от дохода,
 * составную полосу пропорции «Потрачено / Осталось», а также две нижние метрики:
 * средние расходы в день и кликабельный пик расходов.
 */
@Composable
fun AnalyticsDynamicsSummaryCard(
    summary: DynamicsSummaryInsight,
    hasTemporaryFocus: Boolean,
    today: LocalDate,
    isBalanceHidden: Boolean,
    onOpenSummarySheet: () -> Unit,
    onPeakClick: () -> Unit,
    onClearTemporaryFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val hiddenAmount = stringResource(R.string.analytics_hidden_amount)
    val yearFormat = stringResource(R.string.analytics_detail_year_format)
    val isEmpty = summary.income.isZero && summary.expense.isZero
    val isSurplus = !summary.net.isNegative
    val periodPhrase = formatInPeriodPhrase(summary.scopeStart, summary.scopeEnd, summary.scopeKind, today)
    val scopeTitle = formatDynamicsScopeTitle(
        start = summary.scopeStart,
        end = summary.scopeEnd,
        kind = summary.scopeKind,
        maxDate = today,
        yearFormat = yearFormat,
    )

    val netColor = when {
        isEmpty || summary.net.isZero -> colors.onSurface
        isSurplus -> appColors.income
        else -> colors.error
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.analytics_dynamics_summary_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                if (hasTemporaryFocus) {
                    Surface(
                        onClick = onClearTemporaryFocus,
                        shape = CircleShape,
                        color = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = scopeTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Icon(
                                painter = painterResource(AppIcons.Close),
                                contentDescription = stringResource(R.string.analytics_dynamics_clear_focus_cd),
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                } else {
                    Text(
                        text = scopeTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenSummarySheet)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatDynamicsSignedMoney(summary.net, isBalanceHidden, hiddenAmount),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = netColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    val pillText: String
                    val pillBg: Color
                    val pillFg: Color
                    when {
                        isEmpty -> {
                            pillText = "0%"
                            pillBg = colors.surfaceVariant
                            pillFg = colors.onSurfaceVariant
                        }
                        isSurplus && summary.savingsPercent != null -> {
                            pillText = stringResource(R.string.analytics_dynamics_savings_pill, summary.savingsPercent)
                            pillBg = appColors.income.copy(alpha = 0.14f)
                            pillFg = appColors.income
                        }
                        else -> {
                            pillText = stringResource(R.string.analytics_dynamics_deficit_pill)
                            pillBg = colors.error.copy(alpha = 0.14f)
                            pillFg = colors.error
                        }
                    }
                    Surface(shape = CircleShape, color = pillBg) {
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = pillFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Text(
                    text = when {
                        isEmpty -> stringResource(R.string.analytics_dynamics_empty_subtitle, periodPhrase)
                        isSurplus -> stringResource(R.string.analytics_dynamics_saved_subtitle, periodPhrase)
                        else -> stringResource(R.string.analytics_dynamics_deficit_subtitle, periodPhrase)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )

                Spacer(Modifier.height(2.dp))

                StackedProportionBar(
                    isEmpty = isEmpty,
                    isSurplus = isSurplus,
                    spentPercent = summary.spentPercent,
                    savedPercent = summary.savingsPercent ?: 0,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val leftCaption = when {
                        isEmpty -> stringResource(
                            R.string.analytics_dynamics_spent_amount,
                            formatMoneyText(Money.ZERO, isBalanceHidden, hiddenAmount),
                        )
                        isSurplus -> stringResource(R.string.analytics_dynamics_spent_percent, summary.spentPercent)
                        else -> stringResource(
                            R.string.analytics_dynamics_income_caption,
                            formatMoneyText(summary.income, isBalanceHidden, hiddenAmount),
                        )
                    }
                    val rightCaption = when {
                        isEmpty -> stringResource(
                            R.string.analytics_dynamics_saved_amount,
                            formatMoneyText(Money.ZERO, isBalanceHidden, hiddenAmount),
                        )
                        isSurplus -> stringResource(
                            R.string.analytics_dynamics_saved_percent,
                            summary.savingsPercent ?: 0,
                        )
                        else -> stringResource(
                            R.string.analytics_dynamics_expense_caption,
                            formatMoneyText(summary.expense, isBalanceHidden, hiddenAmount),
                        )
                    }
                    Text(
                        text = leftCaption,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = rightCaption,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = colors.outlineVariant.copy(alpha = 0.5f),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val isDay = summary.scopeKind == InsightScopeKind.DAY
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (isDay) R.string.analytics_dynamics_for_this_day
                            else R.string.analytics_dynamics_avg_daily,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatMoneyText(
                            if (isDay) summary.expense else summary.averageDailyExpense,
                            isBalanceHidden,
                            hiddenAmount,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isDay) {
                            formatDynamicsRange(summary.scopeStart, summary.scopeStart, includeYear = false, shortMonth = false)
                        } else {
                            stringResource(
                                R.string.analytics_detail_insight_for_count,
                                pluralStringResource(
                                    R.plurals.analytics_detail_days_plural,
                                    summary.daysCount,
                                    summary.daysCount,
                                ),
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                VerticalDivider(
                    modifier = Modifier.fillMaxHeight(),
                    color = colors.outlineVariant.copy(alpha = 0.5f),
                )

                val peak = summary.peakExpense
                val peakClickable = peak is DynamicsPeakMetric.PeakDay || peak is DynamicsPeakMetric.PeakMonth
                val peakModifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .then(if (peakClickable) Modifier.clickable(onClick = onPeakClick) else Modifier)
                    .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)

                Column(
                    modifier = peakModifier,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.analytics_dynamics_peak_expense),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when (peak) {
                            is DynamicsPeakMetric.PeakDay -> formatMoneyText(peak.amount, isBalanceHidden, hiddenAmount)
                            is DynamicsPeakMetric.PeakMonth -> formatMoneyText(peak.amount, isBalanceHidden, hiddenAmount)
                            is DynamicsPeakMetric.LargestExpense -> formatMoneyText(peak.amount, isBalanceHidden, hiddenAmount)
                            null -> stringResource(R.string.analytics_detail_insight_no_value)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (peakClickable) colors.primary else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when (peak) {
                            is DynamicsPeakMetric.PeakDay ->
                                formatDynamicsRange(peak.date, peak.date, includeYear = false, shortMonth = false)
                            is DynamicsPeakMetric.PeakMonth ->
                                formatMonthLabel(peak.yearMonth)
                            is DynamicsPeakMetric.LargestExpense ->
                                peak.title.ifBlank { stringResource(R.string.analytics_detail_insight_no_note) }
                            null -> stringResource(R.string.analytics_dynamics_no_expenses)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StackedProportionBar(
    isEmpty: Boolean,
    isSurplus: Boolean,
    spentPercent: Int,
    savedPercent: Int,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(colors.surfaceVariant),
        horizontalArrangement = Arrangement.spacedBy(if (spentPercent > 0 && savedPercent > 0) 2.dp else 0.dp),
    ) {
        when {
            isEmpty -> Unit
            !isSurplus -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .background(colors.error, CircleShape),
            )
            else -> {
                if (spentPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(spentPercent.toFloat())
                            .fillMaxHeight()
                            .background(colors.error),
                    )
                }
                if (savedPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(savedPercent.toFloat())
                            .fillMaxHeight()
                            .background(appColors.income),
                    )
                }
            }
        }
    }
}

/**
 * Карточка «Сравнение» с дательным подзаголовком, разнесёнными дельтой и процентом (без `·`)
 * и парными горизонтальными полосами текущего и предыдущего периодов.
 */
@Composable
fun AnalyticsDynamicsComparisonCard(
    comparison: DynamicsComparisonInsight,
    today: LocalDate,
    isBalanceHidden: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val hiddenAmount = stringResource(R.string.analytics_hidden_amount)
    val dativeLabel = formatDativeComparisonLabel(comparison, today)
    val currentLabel = formatShortScopeLabel(comparison.currentStart, comparison.currentEnd, comparison.scopeKind)
    val previousLabel = formatShortScopeLabel(comparison.prevStart, comparison.prevEnd, comparison.scopeKind)

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.analytics_dynamics_comparison_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    text = dativeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            ComparisonBarBlock(
                title = stringResource(R.string.analytics_summary_income),
                currentLabel = currentLabel,
                previousLabel = previousLabel,
                currentAmount = comparison.currentIncome,
                previousAmount = comparison.previousIncome,
                diff = comparison.incomeDiff,
                diffPercent = comparison.incomeDiffPercent,
                isGood = when {
                    comparison.incomeDiff.isPositive -> true
                    comparison.incomeDiff.isNegative -> false
                    else -> null
                },
                barColor = appColors.income,
                isBalanceHidden = isBalanceHidden,
                hiddenAmount = hiddenAmount,
            )

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

            ComparisonBarBlock(
                title = stringResource(R.string.analytics_summary_expense),
                currentLabel = currentLabel,
                previousLabel = previousLabel,
                currentAmount = comparison.currentExpense,
                previousAmount = comparison.previousExpense,
                diff = comparison.expenseDiff,
                diffPercent = comparison.expenseDiffPercent,
                isGood = when {
                    comparison.expenseDiff.isNegative -> true
                    comparison.expenseDiff.isPositive -> false
                    else -> null
                },
                barColor = colors.error,
                isBalanceHidden = isBalanceHidden,
                hiddenAmount = hiddenAmount,
            )
        }
    }
}

@Composable
private fun ComparisonBarBlock(
    title: String,
    currentLabel: String,
    previousLabel: String,
    currentAmount: Money,
    previousAmount: Money,
    diff: Money,
    diffPercent: Int?,
    isGood: Boolean?,
    barColor: Color,
    isBalanceHidden: Boolean,
    hiddenAmount: String,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val deltaColor = when (isGood) {
        true -> appColors.income
        false -> colors.error
        null -> colors.onSurfaceVariant
    }
    val maxMinor = maxOf(1L, currentAmount.minorUnits, previousAmount.minorUnits).toFloat()
    val curFraction = if (currentAmount.isPositive) (currentAmount.minorUnits / maxMinor).coerceIn(0.03f, 1f) else 0f
    val prevFraction = if (previousAmount.isPositive) (previousAmount.minorUnits / maxMinor).coerceIn(0.03f, 1f) else 0f

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = formatDynamicsSignedMoney(diff, isBalanceHidden, hiddenAmount),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = deltaColor,
                    maxLines = 1,
                    softWrap = false,
                )
                if (diffPercent != null) {
                    Surface(
                        shape = CircleShape,
                        color = deltaColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = formatSignedPercent(diffPercent),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = deltaColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        HorizontalBarComparisonRow(
            label = currentLabel,
            fraction = curFraction,
            fillColor = barColor,
            amountText = formatMoneyText(currentAmount, isBalanceHidden, hiddenAmount),
            emphasize = true,
        )
        HorizontalBarComparisonRow(
            label = previousLabel,
            fraction = prevFraction,
            fillColor = colors.onSurfaceVariant.copy(alpha = 0.35f),
            amountText = formatMoneyText(previousAmount, isBalanceHidden, hiddenAmount),
            emphasize = false,
        )
    }
}

@Composable
private fun HorizontalBarComparisonRow(
    label: String,
    fraction: Float,
    fillColor: Color,
    amountText: String,
    emphasize: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (emphasize) colors.onSurface else colors.onSurfaceVariant,
            fontWeight = if (emphasize) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(68.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant),
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(fillColor, CircleShape),
                )
            }
        }
        Text(
            text = amountText,
            style = MaterialTheme.typography.labelSmall,
            color = if (emphasize) colors.onSurface else colors.onSurfaceVariant,
            fontWeight = if (emphasize) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(74.dp),
        )
    }
}

/**
 * Карточка «Главные изменения» со списком топ расходных категорий с наибольшим абсолютным изменением.
 */
@Composable
fun AnalyticsDynamicsMoversCard(
    movers: List<CategoryMover>,
    comparison: DynamicsComparisonInsight,
    today: LocalDate,
    isBalanceHidden: Boolean,
    onMoverClick: (categoryId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val hiddenAmount = stringResource(R.string.analytics_hidden_amount)
    val uncategorizedName = stringResource(R.string.analytics_category_uncategorized)
    val dativeLabel = formatDativeComparisonLabel(comparison, today)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.analytics_dynamics_movers_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    text = dativeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(10.dp))

            if (movers.isEmpty()) {
                Text(
                    text = stringResource(R.string.analytics_dynamics_movers_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                movers.forEachIndexed { index, mover ->
                    val canOpen = mover.categoryId != AnalyticsViewModel.UNCATEGORIZED_ID
                    val deltaColor = when {
                        mover.diff.isNegative -> appColors.income
                        mover.diff.isPositive -> colors.error
                        else -> colors.onSurfaceVariant
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .then(if (canOpen) Modifier.clickable { onMoverClick(mover.categoryId) } else Modifier)
                            .padding(vertical = 9.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CategoryIcon(iconRes = mover.iconRes, size = 38.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = mover.name ?: uncategorizedName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(
                                    R.string.analytics_dynamics_mover_subtitle,
                                    formatMoneyText(mover.currentAmount, isBalanceHidden, hiddenAmount),
                                    formatMoneyText(mover.previousAmount, isBalanceHidden, hiddenAmount),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = formatDynamicsSignedMoney(mover.diff, isBalanceHidden, hiddenAmount),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = deltaColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = mover.diffPercent?.let(::formatSignedPercent)
                                    ?: stringResource(R.string.analytics_dynamics_mover_new),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = deltaColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    if (index < movers.lastIndex) {
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
                    }
                }
            }
        }
    }
}

@Preview(name = "Карточки динамики — светлая", widthDp = 360, locale = "ru")
@Preview(
    name = "Карточки динамики — тёмная",
    widthDp = 360,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AnalyticsDynamicsCardsPreview() {
    val today = LocalDate.of(2026, 12, 25)
    val summary = DynamicsSummaryInsight(
        scopeStart = LocalDate.of(2026, 12, 1),
        scopeEnd = today,
        scopeKind = InsightScopeKind.MONTH,
        income = Money.ofMajor(249_262),
        expense = Money.ofMajor(86_997),
        net = Money.ofMajor(162_265),
        savingsPercent = 65,
        spentPercent = 35,
        daysCount = 25,
        averageDailyExpense = Money.ofMajor(3_480),
        peakExpense = DynamicsPeakMetric.PeakDay(LocalDate.of(2026, 12, 5), Money.ofMajor(31_450)),
    )
    val comparison = DynamicsComparisonInsight(
        currentStart = LocalDate.of(2026, 12, 1),
        currentEnd = today,
        prevStart = LocalDate.of(2026, 11, 1),
        prevEnd = LocalDate.of(2026, 11, 30),
        scopeKind = InsightScopeKind.MONTH,
        currentIncome = Money.ofMajor(249_262),
        previousIncome = Money.ofMajor(202_000),
        incomeDiff = Money.ofMajor(47_262),
        incomeDiffPercent = 23,
        currentExpense = Money.ofMajor(86_997),
        previousExpense = Money.ofMajor(112_400),
        expenseDiff = Money.ofMajor(-25_403),
        expenseDiffPercent = -23,
        currentNet = Money.ofMajor(162_265),
        previousNet = Money.ofMajor(89_600),
        netDiff = Money.ofMajor(72_665),
    )
    val movers = listOf(
        CategoryMover("groceries", "Продукты", "ic_category_groceries", Money.ofMajor(42_800), Money.ofMajor(28_300), Money.ofMajor(14_500), 51),
        CategoryMover("cafe", "Кафе", "ic_category_cafe", Money.ofMajor(8_400), Money.ofMajor(19_600), Money.ofMajor(-11_200), -57),
        CategoryMover("gifts", "Подарки", "ic_category_entertainment", Money.ofMajor(9_500), Money.ZERO, Money.ofMajor(9_500), null),
    )
    FinancetrackerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnalyticsDynamicsSummaryCard(
                    summary = summary,
                    hasTemporaryFocus = false,
                    today = today,
                    isBalanceHidden = false,
                    onOpenSummarySheet = {},
                    onPeakClick = {},
                    onClearTemporaryFocus = {},
                )
                AnalyticsDynamicsComparisonCard(
                    comparison = comparison,
                    today = today,
                    isBalanceHidden = false,
                    onClick = {},
                )
                AnalyticsDynamicsMoversCard(
                    movers = movers,
                    comparison = comparison,
                    today = today,
                    isBalanceHidden = false,
                    onMoverClick = {},
                )
            }
        }
    }
}

@Preview(name = "Итоги (дефицит) — светлая", widthDp = 360, locale = "ru")
@Composable
private fun AnalyticsDynamicsSummaryDeficitPreview() {
    val today = LocalDate.of(2026, 12, 25)
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsDynamicsSummaryCard(
                summary = DynamicsSummaryInsight(
                    scopeStart = LocalDate.of(2026, 12, 1),
                    scopeEnd = today,
                    scopeKind = InsightScopeKind.MONTH,
                    income = Money.ofMajor(95_000),
                    expense = Money.ofMajor(114_200),
                    net = Money.ofMajor(-19_200),
                    savingsPercent = null,
                    spentPercent = 0,
                    daysCount = 25,
                    averageDailyExpense = Money.ofMajor(4_568),
                    peakExpense = DynamicsPeakMetric.PeakMonth(YearMonth.of(2026, 12), Money.ofMajor(114_200)),
                ),
                hasTemporaryFocus = true,
                today = today,
                isBalanceHidden = false,
                onOpenSummarySheet = {},
                onPeakClick = {},
                onClearTemporaryFocus = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
