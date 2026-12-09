package com.example.financetracker.feature.analytics.presentation.categorydetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.ChartDeltaTone
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.SixMonthBarUi
import com.example.financetracker.feature.analytics.presentation.formatMoneyText
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RuLocale: Locale = Locale.forLanguageTag("ru")

private val MonthYearFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", RuLocale)
private val ShortMonthFormatter = DateTimeFormatter.ofPattern("LLL", RuLocale)
private val DayMonthDayOfWeekFormatter = DateTimeFormatter.ofPattern("d MMMM, EEEE", RuLocale)

/**
 * Форматирует [YearMonth] в полное название месяца и года с заглавной буквы.
 *
 * @param yearMonth Месяц и год для форматирования.
 * @return Строка формата `"LLLL yyyy"` с заглавной буквы (например, `"Май 2026"`, `"Декабрь 2025"`).
 */
fun formatMonthLabel(yearMonth: YearMonth): String {
    return yearMonth.format(MonthYearFormatter).replaceFirstChar { it.titlecase(RuLocale) }
}

/**
 * Форматирует [YearMonth] в краткое название месяца в нижнем регистре без точки на конце.
 *
 * @param yearMonth Месяц и год для форматирования.
 * @return Краткая строка месяца (например, `"май"`, `"дек"`, `"янв"`).
 */
fun formatShortMonthLabel(yearMonth: YearMonth): String {
    return yearMonth.format(ShortMonthFormatter).lowercase(RuLocale).trimEnd('.')
}

/**
 * Форматирует дату группы операций в заголовок дневной секции списка.
 *
 * Сравнивает [date] с [today]:
 * - совпадает с [today] → возвращает [todayLabel] (например, `"Сегодня"`);
 * - вчерашняя дата (`today.minusDays(1)`) → возвращает [yesterdayLabel] (например, `"Вчера"`);
 * - остальные даты → форматирует в виде `"d MMMM, EEEE"` (например, `"12 мая, четверг"`).
 *
 * @param date Дата группы операций.
 * @param today Текущая опорная дата.
 * @param todayLabel Локализованный текст для сегодняшнего дня.
 * @param yesterdayLabel Локализованный текст для вчерашнего дня.
 * @return Сформированная строка заголовка для группы операций за день.
 */
fun formatDayGroupTitle(
    date: LocalDate,
    today: LocalDate,
    todayLabel: String,
    yesterdayLabel: String,
): String {
    return when (date) {
        today -> todayLabel
        today.minusDays(1) -> yesterdayLabel
        else -> date.format(DayMonthDayOfWeekFormatter)
    }
}

/**
 * Преобразует список 6-месячных столбцов текущего состояния в список UI-моделей [SixMonthBarUi].
 *
 * @param isBalanceHidden Признак скрытия сумм маской.
 * @return Список моделей [SixMonthBarUi] для отрисовки гистограммы расходов/доходов по месяцам.
 */
@Composable
fun CategoryAnalyticsUiState.toSixMonthBarsUi(
    isBalanceHidden: Boolean,
): List<SixMonthBarUi> {
    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    val isIncome = category?.type == CategoryType.INCOME

    return monthlyBars.mapIndexed { index, bar ->
        val (badgeText, badgeTone) = resolveBarBadge(bar = bar, index = index, isIncome = isIncome)
        SixMonthBarUi(
            shortLabel = formatShortMonthLabel(bar.yearMonth),
            fullLabel = formatMonthLabel(bar.yearMonth),
            amountMinorUnits = bar.amount.minorUnits,
            amountText = formatMoneyText(bar.amount, isBalanceHidden, hiddenPlaceholder),
            isOverLimit = bar.isOverLimit,
            badgeText = badgeText,
            badgeTone = badgeTone,
        )
    }
}

/**
 * Вычисляет текст и цветовой тон бейджа динамики для конкретного столбца гистограммы.
 *
 * Приоритет веток:
 * 1. Превышение лимита [CategoryMonthBar.isOverLimit] → бейдж «Превышен лимит», тон `NEGATIVE`.
 * 2. Первый столбец (`index == 0`) → бейдж «Базовый месяц», тон `NEUTRAL`.
 * 3. Отсутствие разницы (`deltaPercent == null`) → если есть траты, бейдж «Первые операции», тон `NEUTRAL`.
 * 4. Нулевая динамика (`deltaPercent == 0`) → бейдж «Без изменений», тон `NEUTRAL`.
 * 5. Положительная динамика (`deltaPercent > 0`) → бейдж `"+X% к прошл.мес."`, тон `POSITIVE` для доходов, `NEGATIVE` для расходов.
 * 6. Отрицательная динамика (`deltaPercent < 0`) → бейдж `"-X% к прошл.мес."`, тон `NEGATIVE` для доходов, `POSITIVE` для расходов.
 *
 * @param bar Модель данных за месяц.
 * @param index Индекс столбца в списке (от 0 до 5).
 * @param isIncome `true`, если категория является доходной.
 * @return Пара из отформатированной строки бейджа и его цвета [ChartDeltaTone].
 */
@Composable
private fun resolveBarBadge(
    bar: CategoryMonthBar,
    index: Int,
    isIncome: Boolean,
): Pair<String, ChartDeltaTone> {
    val delta = bar.deltaPercent

    return when {
        bar.isOverLimit -> {
            stringResource(R.string.analytics_detail_chart_badge_exceeded) to ChartDeltaTone.NEGATIVE
        }
        index == 0 -> {
            stringResource(R.string.analytics_detail_chart_badge_base) to ChartDeltaTone.NEUTRAL
        }
        delta == null -> {
            if (bar.amount.isPositive) {
                stringResource(R.string.analytics_detail_chart_badge_first) to ChartDeltaTone.NEUTRAL
            } else {
                "" to ChartDeltaTone.NEUTRAL
            }
        }
        delta == 0 -> {
            stringResource(R.string.analytics_detail_chart_badge_no_change) to ChartDeltaTone.NEUTRAL
        }
        delta > 0 -> {
            val prevShortLabel = formatShortMonthLabel(bar.yearMonth.minusMonths(1))
            val text = stringResource(R.string.analytics_detail_chart_badge_delta_pos, delta, prevShortLabel)
            val tone = if (isIncome) ChartDeltaTone.POSITIVE else ChartDeltaTone.NEGATIVE
            text to tone
        }
        else -> {
            val prevShortLabel = formatShortMonthLabel(bar.yearMonth.minusMonths(1))
            val text = stringResource(R.string.analytics_detail_chart_badge_delta_neg, delta, prevShortLabel)
            val tone = if (isIncome) ChartDeltaTone.NEGATIVE else ChartDeltaTone.POSITIVE
            text to tone
        }
    }
}