package com.example.financetracker.feature.analytics.presentation.categorydetail.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.domain.ActiveInsightScope
import com.example.financetracker.feature.analytics.domain.CategoryBottomInsight
import com.example.financetracker.feature.analytics.domain.CategoryInsightSummary
import com.example.financetracker.feature.analytics.domain.InsightAverageMetric
import com.example.financetracker.feature.analytics.domain.InsightPeakMetric
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatCategoryDateRange
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatComparisonPeriodLabels
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatMonthLabel
import com.example.financetracker.feature.analytics.presentation.formatMoneyText
import java.time.LocalDate

private val InsightCardShape = RoundedCornerShape(22.dp)

/**
 * Показывает среднее и пик активного интервала, а также прогноз лимита или сравнение периодов.
 *
 * @param insights Сводка за активный интервал.
 * @param scopeLabel Подпись дат активного интервала для шапки.
 * @param limitMonthName Название месяца лимита, например «декабрь».
 * @param today Текущая локальная дата для подписей сравнения.
 * @param isIncome Признак доходной категории.
 * @param isBalanceHidden Маскирует денежные значения.
 * @param onClearFocus Снимает фокус со столбца графика.
 * @param onAverageClick Открывает расчёт среднего.
 * @param onPeakClick Переводит график к дате или месяцу пика.
 * @param onBudgetClick Открывает детали месячного лимита.
 * @param onComparisonClick Открывает сравнение периодов.
 * @param modifier Модификатор секции.
 */
@Composable
fun CategoryInsightsSection(
    insights: CategoryInsightSummary,
    scopeLabel: String,
    limitMonthName: String,
    today: LocalDate,
    isIncome: Boolean,
    isBalanceHidden: Boolean,
    onClearFocus: () -> Unit,
    onAverageClick: () -> Unit,
    onPeakClick: () -> Unit,
    onBudgetClick: () -> Unit,
    onComparisonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CategoryInsightMetricsCard(
            insights, scopeLabel, today, isIncome, isBalanceHidden,
            onClearFocus, onAverageClick, onPeakClick,
        )
        CategoryBottomInsightCard(
            insights.scope, insights.bottomInsight, limitMonthName, today,
            isBalanceHidden, onBudgetClick, onComparisonClick,
        )
    }
}

/** Показывает метрики активного интервала и действия для графика и шторки среднего. */
@Composable
fun CategoryInsightMetricsCard(
    insights: CategoryInsightSummary,
    scopeLabel: String,
    today: LocalDate,
    isIncome: Boolean,
    isBalanceHidden: Boolean,
    onClearFocus: () -> Unit,
    onAverageClick: () -> Unit,
    onPeakClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val average = insights.averageMetric
    val peak = insights.peakMetric
    val averageSubtitle = when (average) {
        is InsightAverageMetric.Daily -> stringResource(
            R.string.analytics_detail_insight_for_count,
            pluralStringResource(R.plurals.analytics_detail_days_plural, average.daysCount, average.daysCount),
        )
        is InsightAverageMetric.Monthly -> stringResource(
            R.string.analytics_detail_insight_for_count,
            pluralStringResource(R.plurals.analytics_detail_months_plural, average.monthsCount, average.monthsCount),
        )
        is InsightAverageMetric.AverageCheck -> pluralStringResource(
            if (isIncome) R.plurals.analytics_detail_insight_for_payouts else R.plurals.analytics_detail_insight_for_operations,
            average.txCount,
            average.txCount,
        )
    }
    val peakAmount = when (peak) {
        is InsightPeakMetric.PeakDay -> peak.amount
        is InsightPeakMetric.PeakMonth -> peak.amount
        is InsightPeakMetric.LargestTransaction -> peak.amount
        null -> null
    }
    val peakSubtitle = when (peak) {
        is InsightPeakMetric.PeakDay ->
            formatCategoryDateRange(peak.date, peak.date, includeYear = peak.date.year != today.year)
        is InsightPeakMetric.PeakMonth -> formatMonthLabel(peak.yearMonth)
        is InsightPeakMetric.LargestTransaction -> if (isIncome) {
            formatCategoryDateRange(peak.date, peak.date, includeYear = peak.date.year != today.year)
        } else {
            peak.title.ifBlank { stringResource(R.string.analytics_detail_insight_no_note) }
        }
        null -> stringResource(R.string.analytics_detail_insight_no_operations)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = InsightCardShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (isIncome) R.string.analytics_detail_insight_income else R.string.analytics_detail_insight_expenses,
                    ),
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (insights.scope.isFromChartFocus) {
                    Surface(
                        modifier = Modifier
                            .weight(2f, fill = false)
                            .padding(start = 8.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClearFocus),
                        shape = CircleShape,
                        color = colors.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = scopeLabel,
                                modifier = Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                Icons.Default.Close,
                                stringResource(R.string.analytics_detail_chart_clear_focus_cd),
                                modifier = Modifier.size(14.dp),
                                tint = colors.primary,
                            )
                        }
                    }
                } else {
                    Text(
                        text = scopeLabel,
                        modifier = Modifier.weight(2f, fill = false).padding(start = 8.dp, top = 5.dp, bottom = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                InsightStatColumn(
                    title = stringResource(averageTitleRes(average, isIncome)),
                    amount = insightMoney(average.amount(), isBalanceHidden),
                    subtitle = averageSubtitle,
                    onClick = onAverageClick,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                VerticalDivider(color = colors.outlineVariant)
                InsightStatColumn(
                    title = stringResource(
                        when (peak) {
                            is InsightPeakMetric.PeakDay -> R.string.analytics_detail_insight_peak_day
                            is InsightPeakMetric.PeakMonth -> R.string.analytics_detail_insight_peak_month
                            is InsightPeakMetric.LargestTransaction -> if (isIncome) {
                                R.string.analytics_detail_insight_peak_payout
                            } else {
                                R.string.analytics_detail_insight_peak_transaction
                            }
                            null -> R.string.analytics_detail_insight_peak
                        },
                    ),
                    amount = peakAmount?.let { insightMoney(it, isBalanceHidden) }
                        ?: stringResource(R.string.analytics_detail_insight_no_value),
                    subtitle = peakSubtitle,
                    onClick = onPeakClick.takeIf {
                        peak is InsightPeakMetric.PeakDay || peak is InsightPeakMetric.PeakMonth ||
                            (peak is InsightPeakMetric.LargestTransaction && isIncome)
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(start = 10.dp),
                )
            }
        }
    }
}

/** Показатель с необязательным действием и подписью под суммой. */
@Composable
private fun InsightStatColumn(
    title: String,
    amount: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    amountColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val click = if (onClick == null) Modifier else Modifier
        .clip(MaterialTheme.shapes.small)
        .clickable(role = Role.Button, onClick = onClick)
    Column(
        modifier = modifier.then(click).heightIn(min = 48.dp).padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(amount, style = MaterialTheme.typography.titleMedium, color = amountColor, fontWeight = FontWeight.Bold)
        if (subtitle != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (onClick != null) InsightChevron()
            }
        }
    }
}

/** Показывает прогноз или сравнение и открывает соответствующую шторку деталей. */
@Composable
fun CategoryBottomInsightCard(
    scope: ActiveInsightScope,
    insight: CategoryBottomInsight,
    limitMonthName: String,
    today: LocalDate,
    isBalanceHidden: Boolean,
    onBudgetClick: () -> Unit,
    onComparisonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = if (insight is CategoryBottomInsight.PaceForecast) onBudgetClick else onComparisonClick,
        modifier = modifier.fillMaxWidth(),
        shape = InsightCardShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        when (insight) {
            is CategoryBottomInsight.PaceForecast -> ForecastContent(insight, limitMonthName, isBalanceHidden)
            is CategoryBottomInsight.PeriodComparison -> ComparisonContent(scope, insight, today, isBalanceHidden)
        }
    }
}

/** Отображает дневной ориентир или перерасход, текущий темп и прогноз. */
@Composable
private fun ForecastContent(pace: CategoryBottomInsight.PaceForecast, monthName: String, isBalanceHidden: Boolean) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val tone = when {
        pace.remaining.isNegative -> InsightTone(colors.errorContainer, colors.error)
        pace.isProjectedOverLimit -> InsightTone(appColors.warnContainer, appColors.warn)
        else -> InsightTone(appColors.incomeContainer, appColors.income)
    }
    val exceeded = pace.remaining.isNegative
    val amount = if (exceeded) {
        stringResource(R.string.analytics_detail_insight_over_limit_amount, insightMoney(-pace.remaining, isBalanceHidden))
    } else {
        stringResource(R.string.analytics_detail_budget_sheet_up_to_per_day, insightMoney(pace.safeDailyAllowance, isBalanceHidden))
    }

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InsightIndicator(Icons.Default.Speed, tone)
            InsightSummaryText(
                amount = amount,
                subtitle = if (exceeded) {
                    stringResource(R.string.analytics_detail_insight_limit_exhausted, monthName)
                } else if (pace.isProjectedOverLimit) {
                    stringResource(R.string.analytics_detail_budget_sheet_to_stay_within_limit)
                } else {
                    stringResource(R.string.analytics_detail_insight_can_spend_within_limit)
                },
                modifier = Modifier.weight(1f),
            )
            InsightChevron()
        }
        HorizontalDivider(color = colors.outlineVariant)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            InsightStatColumn(
                title = stringResource(R.string.analytics_detail_insight_pace_today),
                amount = stringResource(R.string.analytics_detail_budget_sheet_per_day, insightMoney(pace.currentDailyPace, isBalanceHidden)),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            VerticalDivider(color = colors.outlineVariant)
            InsightStatColumn(
                title = stringResource(
                    if (exceeded) R.string.analytics_detail_insight_days_until_month_end else R.string.analytics_detail_insight_forecast,
                ),
                amount = if (exceeded) {
                    pluralStringResource(R.plurals.analytics_detail_days_plural, pace.remainingDays, pace.remainingDays)
                } else {
                    stringResource(R.string.analytics_detail_insight_approximate_amount, insightMoney(pace.projectedTotal, isBalanceHidden))
                },
                amountColor = tone.foreground,
                modifier = Modifier.weight(1f).fillMaxHeight().padding(start = 10.dp),
            )
        }
    }
}

/** Отображает изменение, ориентир сравнения и процент, когда предыдущая сумма известна. */
@Composable
private fun ComparisonContent(
    scope: ActiveInsightScope,
    comparison: CategoryBottomInsight.PeriodComparison,
    today: LocalDate,
    isBalanceHidden: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val tone = when (comparison.isPositiveOutcome) {
        true -> InsightTone(appColors.incomeContainer, appColors.income)
        false -> InsightTone(colors.errorContainer, colors.error)
        null -> InsightTone(colors.surfaceVariant, colors.onSurfaceVariant)
    }
    val change = comparison.diffPercent
    val labels = formatComparisonPeriodLabels(scope, comparison, today)
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InsightIndicator(
            icon = when {
                change == null || comparison.diff.isZero -> Icons.AutoMirrored.Filled.TrendingFlat
                comparison.diff.isPositive -> Icons.AutoMirrored.Filled.TrendingUp
                else -> Icons.AutoMirrored.Filled.TrendingDown
            },
            tone = tone,
        )
        InsightSummaryText(
            amount = when {
                change == null -> stringResource(R.string.analytics_detail_comparison_no_data)
                comparison.diff.isZero -> stringResource(R.string.analytics_detail_chart_badge_no_change)
                else -> insightMoney(comparison.diff, isBalanceHidden, signed = true)
            },
            subtitle = labels.previousTitle,
            modifier = Modifier.weight(1f),
        )
        if (change != null) {
            Text(
                text = insightChangePercent(change),
                style = MaterialTheme.typography.labelLarge,
                color = tone.foreground,
                fontWeight = FontWeight.SemiBold,
            )
        }
        InsightChevron()
    }
}

/** Цвет значка и его круглой подложки. */
private data class InsightTone(val background: Color, val foreground: Color)

/** Круглый индикатор перед суммой. */
@Composable
private fun InsightIndicator(icon: ImageVector, tone: InsightTone) {
    Box(Modifier.size(36.dp).background(tone.background, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp), tint = tone.foreground)
    }
}

/** Выделяет основное значение, затем показывает контекст результата. */
@Composable
private fun InsightSummaryText(amount: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Обозначает переход к подробностям той же области нажатия. */
@Composable
private fun InsightChevron() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Выбирает заголовок среднего по способу деления и типу категории. */
internal fun averageTitleRes(average: InsightAverageMetric, isIncome: Boolean): Int = when (average) {
    is InsightAverageMetric.Daily -> R.string.analytics_detail_insight_average_day
    is InsightAverageMetric.Monthly -> R.string.analytics_detail_insight_average_month
    is InsightAverageMetric.AverageCheck -> if (isIncome) {
        R.string.analytics_detail_insight_average_payout
    } else {
        R.string.analytics_detail_insight_average_check
    }
}

/** Возвращает денежное значение расчётной метрики среднего. */
internal fun InsightAverageMetric.amount(): Money = when (this) {
    is InsightAverageMetric.Daily -> amount
    is InsightAverageMetric.Monthly -> amount
    is InsightAverageMetric.AverageCheck -> amount
}

/** Форматирует сумму инсайта, сохраняя маску и знак изменения. */
@Composable
internal fun insightMoney(amount: Money, isBalanceHidden: Boolean, signed: Boolean = false): String =
    formatMoneyText(
        amount, isBalanceHidden, stringResource(R.string.analytics_hidden_amount), withPlusSign = signed,
    ).replace('-', '−').replace(' ', '\u00A0')

/** Форматирует направленное изменение в процентах. */
internal fun insightChangePercent(value: Int): String = when {
    value > 0 -> "+$value%"
    value < 0 -> "−${-value.toLong()}%"
    else -> "0%"
}

@Preview(name = "Инсайты расходов с прогнозом", widthDp = 360, locale = "ru")
@Composable
private fun CategoryInsightsForecastPreview() {
    val today = LocalDate.of(2026, 12, 21)
    InsightsPreview(
        today,
        CategoryBottomInsight.PaceForecast(
            limit = Money.ofMajor(25_000), spent = Money.ofMajor(21_000), remaining = Money.ofMajor(4_000),
            remainingDays = 10, currentDailyPace = Money.ofMajor(1_000), projectedTotal = Money.ofMajor(31_000),
            safeDailyAllowance = Money.ofMajor(400), isProjectedOverLimit = true,
        ),
        focused = false,
    )
}

@Preview(name = "Инсайты со сравнением и фокусом", widthDp = 360, locale = "ru", fontScale = 1.3f)
@Composable
private fun CategoryInsightsComparisonPreview() {
    val today = LocalDate.of(2026, 12, 21)
    InsightsPreview(
        today,
        CategoryBottomInsight.PeriodComparison(
            prevStartDate = LocalDate.of(2026, 10, 1), prevEndDate = LocalDate.of(2026, 10, 31),
            currentTotal = Money.ofMajor(19_000), previousTotal = Money.ofMajor(20_000),
            diff = Money.ofMajor(-1_000), diffPercent = -5, isPositiveOutcome = true,
        ),
        focused = true,
    )
}

@Composable
private fun InsightsPreview(today: LocalDate, bottomInsight: CategoryBottomInsight, focused: Boolean) {
    val end = if (focused) LocalDate.of(2026, 11, 30) else today
    FinancetrackerTheme(darkTheme = focused) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CategoryInsightsSection(
                insights = CategoryInsightSummary(
                    scope = ActiveInsightScope(end.withDayOfMonth(1), end, InsightScopeKind.MONTH, focused),
                    total = Money.ofMajor(21_000),
                    transactionCount = 18,
                    daysCount = end.dayOfMonth,
                    averageMetric = InsightAverageMetric.Daily(Money.ofMajor(1_000), end.dayOfMonth),
                    peakMetric = InsightPeakMetric.PeakDay(end, Money.ofMajor(4_200)),
                    bottomInsight = bottomInsight,
                ),
                scopeLabel = if (focused) "Ноябрь 2026" else "1–21 декабря 2026",
                limitMonthName = "декабрь",
                today = today,
                isIncome = false,
                isBalanceHidden = false,
                onClearFocus = {},
                onAverageClick = {},
                onPeakClick = {},
                onBudgetClick = {},
                onComparisonClick = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
