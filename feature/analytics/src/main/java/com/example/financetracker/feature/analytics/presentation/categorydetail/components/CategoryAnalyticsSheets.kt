package com.example.financetracker.feature.analytics.presentation.categorydetail.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.domain.ActiveInsightScope
import com.example.financetracker.feature.analytics.domain.CategoryBottomInsight
import com.example.financetracker.feature.analytics.domain.CategoryInsightSummary
import com.example.financetracker.feature.analytics.domain.InsightAverageMetric
import com.example.financetracker.feature.analytics.presentation.AnalyticsDateRangeDialog
import com.example.financetracker.feature.analytics.presentation.BudgetLimitProgress
import com.example.financetracker.feature.analytics.presentation.categorydetail.CategoryPeriodPreset
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatCategoryDateRange
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatComparisonPeriodLabels
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import java.time.LocalDate

/**
 * Общая оболочка информационных шторок с заголовком, кнопкой закрытия и прокручиваемым содержимым.
 *
 * @param title Заголовок шторки.
 * @param onDismiss Закрывает шторку.
 * @param content Строки данных и действия шторки.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailInfoSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    if (LocalInspectionMode.current) {
        Surface(color = colors.background) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Surface(shape = shape, color = colors.surface) {
                    CategoryInfoSheetBody(title, onDismiss, content)
                }
            }
        }
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = shape,
        containerColor = colors.surface,
        dragHandle = null,
    ) {
        CategoryInfoSheetBody(title, onDismiss, content)
    }
}

/** Содержимое шторки с закреплённой шапкой и прокручиваемыми деталями. */
@Composable
private fun CategoryInfoSheetBody(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.analytics_detail_sheet_close_cd),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

/**
 * Выбирает базовый период через пресет или диалог диапазона.
 *
 * @param basePeriodType Тип сохранённого базового периода.
 * @param basePeriodStartDate Начало сохранённого периода.
 * @param basePeriodEndDate Конец сохранённого периода.
 * @param today Последняя доступная дата для выбора.
 * @param onPresetSelected Применяет выбранный пресет.
 * @param onCustomPeriodSelected Применяет обе даты произвольного периода включительно.
 * @param onDismiss Закрывает шторку.
 */
@Composable
fun CategoryPeriodPickerSheet(
    basePeriodType: AnalyticsPeriodType,
    basePeriodStartDate: LocalDate,
    basePeriodEndDate: LocalDate,
    today: LocalDate,
    onPresetSelected: (CategoryPeriodPreset) -> Unit,
    onCustomPeriodSelected: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val activeRange = basePeriodStartDate..minOf(basePeriodEndDate, today).coerceAtLeast(basePeriodStartDate)
    val selectedPreset = CategoryPeriodPreset.entries.firstOrNull {
        it.periodType == basePeriodType && it.rangeAt(today) == activeRange
    }

    CategoryDetailInfoSheet(stringResource(R.string.analytics_detail_preset_title), onDismiss) {
        val presets = CategoryPeriodPreset.entries
        val custom = basePeriodType == AnalyticsPeriodType.CUSTOM && selectedPreset == null
        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetGroupCard {
                presets.forEachIndexed { index, preset ->
                    val range = preset.rangeAt(today)
                    PeriodOptionRow(
                        title = stringResource(
                            when (preset) {
                                CategoryPeriodPreset.THIS_MONTH -> R.string.analytics_detail_preset_this_month
                                CategoryPeriodPreset.LAST_15_DAYS -> R.string.analytics_detail_preset_last_15_days
                                CategoryPeriodPreset.LAST_7_DAYS -> R.string.analytics_detail_preset_last_7_days
                                CategoryPeriodPreset.PREVIOUS_MONTH -> R.string.analytics_detail_preset_previous_month
                                CategoryPeriodPreset.THIS_YEAR -> R.string.analytics_detail_preset_this_year
                            },
                        ),
                        dates = formatCategoryDateRange(range.start, range.endInclusive),
                        selected = selectedPreset == preset,
                        onClick = {
                            onPresetSelected(preset)
                            onDismiss()
                        },
                    )
                    if (index < presets.lastIndex) SheetRowDivider()
                }
            }
            SheetGroupCard {
                PeriodOptionRow(
                    title = stringResource(R.string.analytics_detail_preset_custom),
                    dates = if (custom) formatCategoryDateRange(activeRange.start, activeRange.endInclusive) else null,
                    selected = custom,
                    leadingIcon = Icons.Outlined.DateRange,
                    opensDialog = true,
                    onClick = { showDatePicker = true },
                )
            }
        }
    }

    if (showDatePicker) {
        AnalyticsDateRangeDialog(
            initialStartDate = activeRange.start,
            initialEndDate = activeRange.endInclusive,
            today = today,
            onConfirm = { start, end ->
                showDatePicker = false
                onCustomPeriodSelected(start, end)
                onDismiss()
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

/** Показывает фактический расход за месяц лимита и прогноз, когда он доступен. */
@Composable
fun CategoryBudgetDetailsSheet(
    monthName: String,
    limitProgress: BudgetLimitProgress,
    paceForecast: CategoryBottomInsight.PaceForecast?,
    isBalanceHidden: Boolean,
    onEditLimitClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val exceeded = limitProgress.remaining.isNegative
    val title = stringResource(R.string.analytics_detail_budget_sheet_title, monthName)

    CategoryDetailInfoSheet(title, onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SheetSectionLabel(stringResource(R.string.analytics_detail_budget_sheet_actual))
            SheetGroupCard {
                SheetMetricRow(
                    stringResource(R.string.analytics_detail_budget_sheet_limit),
                    insightMoney(limitProgress.limit, isBalanceHidden),
                )
                SheetRowDivider()
                SheetMetricRow(
                    stringResource(R.string.analytics_detail_budget_sheet_spent),
                    insightMoney(limitProgress.spent, isBalanceHidden),
                )
                SheetRowDivider()
                SheetMetricRow(
                    title = when {
                        exceeded -> stringResource(R.string.analytics_detail_budget_sheet_exceeded)
                        paceForecast != null -> stringResource(
                            R.string.analytics_detail_budget_sheet_remaining_days,
                            pluralStringResource(
                                R.plurals.analytics_detail_days_plural,
                                paceForecast.remainingDays,
                                paceForecast.remainingDays,
                            ),
                        )
                        else -> stringResource(R.string.analytics_detail_budget_sheet_remaining)
                    },
                    value = insightMoney(limitProgress.remaining.abs(), isBalanceHidden),
                    valueColor = if (exceeded) colors.error else colors.onSurface,
                    emphasizeValue = exceeded,
                )
            }
        }
        if (paceForecast != null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SheetSectionLabel(stringResource(R.string.analytics_detail_budget_sheet_pace_forecast))
                SheetGroupCard {
                    SheetMetricRow(
                        title = stringResource(R.string.analytics_detail_budget_sheet_current_pace),
                        value = stringResource(
                            R.string.analytics_detail_budget_sheet_per_day,
                            insightMoney(paceForecast.currentDailyPace, isBalanceHidden),
                        ),
                    )
                    SheetRowDivider()
                    SheetMetricRow(
                        title = stringResource(R.string.analytics_detail_budget_sheet_projected_total),
                        value = stringResource(
                            R.string.analytics_detail_insight_approximate_amount,
                            insightMoney(paceForecast.projectedTotal, isBalanceHidden),
                        ),
                        valueColor = when {
                            exceeded -> colors.error
                            paceForecast.isProjectedOverLimit -> appColors.warn
                            else -> appColors.income
                        },
                        emphasizeValue = true,
                    )
                    if (!paceForecast.remaining.isNegative) {
                        SheetRowDivider()
                        SheetMetricRow(
                            title = stringResource(
                                if (paceForecast.isProjectedOverLimit) R.string.analytics_detail_budget_sheet_to_stay_within_limit
                                else R.string.analytics_detail_budget_sheet_safe_daily,
                            ),
                            value = stringResource(
                                R.string.analytics_detail_budget_sheet_up_to_per_day,
                                insightMoney(paceForecast.safeDailyAllowance, isBalanceHidden),
                            ),
                            valueColor = colors.primary,
                            emphasizeValue = true,
                        )
                    }
                }
            }
        }

        AppSecondaryButton(
            text = stringResource(R.string.analytics_detail_limit_edit_action),
            onClick = onEditLimitClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Сравнивает активный интервал с предыдущим и показывает изменение по сумме и проценту. */
@Composable
fun CategoryComparisonDetailsSheet(
    scope: ActiveInsightScope,
    comparison: CategoryBottomInsight.PeriodComparison,
    today: LocalDate,
    isBalanceHidden: Boolean,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val labels = formatComparisonPeriodLabels(scope, comparison, today)
    val changeColor = when (comparison.isPositiveOutcome) {
        true -> MaterialTheme.appColors.income
        false -> colors.error
        null -> colors.onSurfaceVariant
    }
    CategoryDetailInfoSheet(stringResource(R.string.analytics_detail_comparison_title), onDismiss) {
        SheetGroupCard {
            SheetMetricRow(
                title = labels.currentTitle,
                subtitle = labels.currentSubtitle,
                value = insightMoney(comparison.currentTotal, isBalanceHidden),
            )
            SheetRowDivider()
            SheetMetricRow(
                title = labels.previousTitle,
                subtitle = labels.previousSubtitle,
                value = insightMoney(comparison.previousTotal, isBalanceHidden),
            )
        }
        SheetGroupCard {
            SheetMetricRow(
                title = stringResource(R.string.analytics_detail_comparison_difference),
                value = insightMoney(comparison.diff, isBalanceHidden, signed = true),
                valueColor = changeColor,
                emphasizeValue = true,
            )
            SheetRowDivider()
            SheetMetricRow(
                title = stringResource(R.string.analytics_detail_comparison_change),
                value = comparison.diffPercent?.let(::insightChangePercent)
                    ?: stringResource(R.string.analytics_detail_comparison_no_data),
                valueColor = changeColor,
                emphasizeValue = true,
            )
        }
    }
}

/** Раскрывает числитель, знаменатель и результат среднего для активного интервала. */
@Composable
fun CategoryAverageDetailsSheet(
    insights: CategoryInsightSummary,
    isIncome: Boolean,
    isBalanceHidden: Boolean,
    onDismiss: () -> Unit,
) {
    val average = insights.averageMetric
    val scope = insights.scope
    val (count, countLabel, explanation) = when (average) {
        is InsightAverageMetric.Daily ->
            Triple(average.daysCount, R.string.analytics_detail_average_days, R.string.analytics_detail_average_days_explanation)
        is InsightAverageMetric.Monthly ->
            Triple(average.monthsCount, R.string.analytics_detail_average_months, R.string.analytics_detail_average_months_explanation)
        is InsightAverageMetric.AverageCheck -> if (isIncome) {
            Triple(average.txCount, R.string.analytics_detail_average_payouts, R.string.analytics_detail_average_payouts_explanation)
        } else {
            Triple(average.txCount, R.string.analytics_detail_operations_count, R.string.analytics_detail_average_operations_explanation)
        }
    }

    CategoryDetailInfoSheet(stringResource(averageTitleRes(average, isIncome)), onDismiss) {
        SheetGroupCard {
            SheetMetricRow(
                stringResource(R.string.analytics_detail_insight_period),
                formatCategoryDateRange(scope.startDate, scope.endDate),
            )
            SheetRowDivider()
            SheetMetricRow(
                stringResource(if (isIncome) R.string.analytics_detail_insight_received else R.string.analytics_detail_insight_spent),
                insightMoney(insights.total, isBalanceHidden),
            )
            SheetRowDivider()
            SheetMetricRow(stringResource(countLabel), count.toString())
        }
        SheetGroupCard {
            SheetMetricRow(
                stringResource(R.string.analytics_detail_insight_average),
                insightMoney(average.amount(), isBalanceHidden),
                emphasizeValue = true,
            )
        }
        Text(
            text = stringResource(explanation),
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Показывает итог видимого окна, итог базового периода и действие возврата к его концу. */
@Composable
fun CategoryChartWindowSheet(
    windowTitle: String,
    visibleWindowTotal: Money,
    basePeriodTotal: Money,
    isBalanceHidden: Boolean,
    onJumpToEnd: () -> Unit,
    onDismiss: () -> Unit,
) {
    CategoryDetailInfoSheet(stringResource(R.string.analytics_detail_chart_window_title), onDismiss) {
        SheetGroupCard {
            SheetMetricRow(
                title = stringResource(R.string.analytics_detail_chart_window_total),
                subtitle = windowTitle,
                value = insightMoney(visibleWindowTotal, isBalanceHidden),
                emphasizeValue = true,
            )
            SheetRowDivider()
            SheetMetricRow(
                title = stringResource(R.string.analytics_detail_chart_window_base_period),
                value = insightMoney(basePeriodTotal, isBalanceHidden),
            )
        }
        AppSecondaryButton(
            text = stringResource(R.string.analytics_detail_chart_window_return_to_end),
            onClick = {
                onJumpToEnd()
                onDismiss()
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Объясняет прокрутку, фокус, зум и сброс выбранного столбца. */
@Composable
fun CategoryChartHelpSheet(onDismiss: () -> Unit) {
    CategoryDetailInfoSheet(stringResource(R.string.analytics_detail_help_title), onDismiss) {
        SheetGroupCard {
            SheetHelpRow(
                Icons.Default.SwapHoriz,
                R.string.analytics_detail_help_swipe_title,
                R.string.analytics_detail_help_swipe_description,
            )
            SheetRowDivider()
            SheetHelpRow(
                Icons.Default.TouchApp,
                R.string.analytics_detail_help_tap_title,
                R.string.analytics_detail_help_tap_description,
            )
            SheetRowDivider()
            SheetHelpRow(
                Icons.Default.ZoomOutMap,
                R.string.analytics_detail_help_zoom_title,
                R.string.analytics_detail_help_zoom_description,
            )
            SheetRowDivider()
            SheetHelpRow(
                Icons.Default.Close,
                R.string.analytics_detail_help_reset_title,
                R.string.analytics_detail_help_reset_description,
            )
        }
    }
}

/** Сгруппированная карточка строк внутри шторки деталей. */
@Composable
internal fun SheetGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/** Тонкий разделитель между строками внутри [SheetGroupCard]. */
@Composable
internal fun SheetRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

/** Вариант выбора периода с подписью дат и отметкой текущего выбора. */
@Composable
private fun PeriodOptionRow(
    title: String,
    dates: String?,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
    opensDialog: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val rowBackground = if (selected) colors.primaryContainer.copy(alpha = 0.55f) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (selected) colors.primary else colors.onSurfaceVariant,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) colors.primary else colors.onSurface,
            )
            if (dates != null) {
                Text(dates, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.primary)
        } else if (opensDialog) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.onSurfaceVariant,
            )
        }
    }
}

/** Строка данных с подписью под заголовком и правым выравниванием значения. */
@Composable
internal fun SheetMetricRow(
    title: String,
    value: String,
    subtitle: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    emphasizeValue: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            text = value,
            textAlign = TextAlign.End,
            style = if (emphasizeValue) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasizeValue) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor,
        )
    }
}

/** Заголовок раздела внутри шторки деталей. */
@Composable
internal fun SheetSectionLabel(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
    )
}

/** Иконка жеста, заголовок и краткое описание его результата. */
@Composable
private fun SheetHelpRow(icon: ImageVector, titleRes: Int, descriptionRes: Int) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(colors.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.primary,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                stringResource(descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "Выбор периода — светлая", widthDp = 360, heightDp = 640, locale = "ru")
@Composable
private fun CategoryPeriodPickerSheetPreview() {
    val today = LocalDate.of(2026, 12, 21)
    FinancetrackerTheme(darkTheme = false) {
        CategoryPeriodPickerSheet(
            basePeriodType = AnalyticsPeriodType.MONTH,
            basePeriodStartDate = today.withDayOfMonth(1),
            basePeriodEndDate = today,
            today = today,
            onPresetSelected = {},
            onCustomPeriodSelected = { _, _ -> },
            onDismiss = {},
        )
    }
}

@Preview(name = "Детали лимита — тёмная", widthDp = 360, heightDp = 720, locale = "ru")
@Composable
private fun CategoryBudgetDetailsSheetPreview() {
    val limit = Money.ofMajor(25_000)
    val spent = Money.ofMajor(21_000)
    FinancetrackerTheme(darkTheme = true) {
        CategoryBudgetDetailsSheet(
            monthName = "декабрь",
            limitProgress = BudgetLimitProgress(
                categoryId = "groceries",
                name = "Продукты",
                iconRes = "ic_category_groceries",
                spent = spent,
                limit = limit,
                remaining = limit - spent,
                percent = 84,
                progress = 0.84f,
                status = BudgetLimitStatus.WARNING,
            ),
            paceForecast = CategoryBottomInsight.PaceForecast(
                limit = limit,
                spent = spent,
                remaining = limit - spent,
                remainingDays = 10,
                currentDailyPace = Money.ofMajor(1_000),
                projectedTotal = Money.ofMajor(31_000),
                safeDailyAllowance = Money.ofMajor(400),
                isProjectedOverLimit = true,
            ),
            isBalanceHidden = false,
            onEditLimitClick = {},
            onDismiss = {},
        )
    }
}
