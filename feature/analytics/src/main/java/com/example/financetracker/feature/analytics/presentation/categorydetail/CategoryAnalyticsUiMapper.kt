package com.example.financetracker.feature.analytics.presentation.categorydetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.financetracker.core.model.Money
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.domain.ActiveInsightScope
import com.example.financetracker.feature.analytics.domain.CategoryBottomInsight
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.domain.ChartBucket
import com.example.financetracker.feature.analytics.domain.ChartWindowData
import com.example.financetracker.feature.analytics.domain.InsightScopeKind

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RuLocale: Locale = Locale.forLanguageTag("ru")

private val AxisThousand = BigDecimal.valueOf(1_000L)
private val AxisDecimalSeparator = DecimalFormatSymbols.getInstance(RuLocale).decimalSeparator
private val MonthFormatter = DateTimeFormatter.ofPattern("LLLL", RuLocale)
private val MonthYearFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", RuLocale)
private val DayMonthFormatter = DateTimeFormatter.ofPattern("d MMMM", RuLocale)
private val DayShortMonthFormatter = DateTimeFormatter.ofPattern("d MMM", RuLocale)
private val DayMonthNumericFormatter = DateTimeFormatter.ofPattern("dd.MM", RuLocale)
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

/** Возвращает название месяца строчными буквами для подписи месячного лимита. */
fun formatMonthNameLowercase(yearMonth: YearMonth): String =
    yearMonth.format(MonthFormatter).lowercase(RuLocale)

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
 * Форматирует сумму на оси графика с сокращением до тысяч или миллионов.
 *
 * @param amount Значение деления оси.
 * @param thousandSuffix Локализованное сокращение для тысяч.
 * @param millionSuffix Локализованное сокращение для миллионов.
 */
fun formatAxisLabel(amount: Money, thousandSuffix: String, millionSuffix: String): String {
    val rubles = amount.minorUnits.toBigDecimal().movePointLeft(2)
    if (rubles.abs() < AxisThousand) return formatAxisNumber(rubles)

    val thousands = rubles.movePointLeft(3).setScale(1, RoundingMode.HALF_UP)
    if (thousands.abs() < AxisThousand) return "${formatAxisNumber(thousands)} $thousandSuffix"

    val millions = rubles.movePointLeft(6).setScale(1, RoundingMode.HALF_UP)
    return "${formatAxisNumber(millions)} $millionSuffix"
}

/** Возвращает короткую подпись под столбцом [bucket] в масштабе [scale]. */
fun formatBucketTick(bucket: ChartBucket, scale: CategoryChartScale): String = when (scale) {
    CategoryChartScale.DAYS -> bucket.startDate.dayOfMonth.toString()
    CategoryChartScale.WEEKS -> bucket.startDate.format(DayMonthNumericFormatter)
    CategoryChartScale.MONTHS -> formatShortMonthLabel(YearMonth.from(bucket.startDate))
    CategoryChartScale.YEARS -> bucket.startDate.year.toString()
}

/**
 * Форматирует подпись выбранного столбца для шапки графика и чипа периода.
 *
 * @param bucket Выбранный столбец.
 * @param scale Масштаб, которому соответствует столбец.
 * @param periodEnd Правая календарная граница графика.
 * @param yearFormat Локализованный шаблон года, например `%1$d год`.
 */
fun formatBucketTitle(
    bucket: ChartBucket,
    scale: CategoryChartScale,
    periodEnd: LocalDate,
    yearFormat: String,
): String = formatBucketDates(bucket.startDate, bucket.endDate, scale, periodEnd, yearFormat)

/**
 * Форматирует подпись видимого окна [window] без буфера прокрутки.
 * Для дней и недель показывает диапазон; для месяцев и лет — правый (активный) месяц или год.
 * Год в короткой подписи добавляется при отличии от года [periodEnd].
 */
fun formatChartWindowTitle(
    window: ChartWindowData,
    periodEnd: LocalDate,
    yearFormat: String = "%1\$d год",
): String {
    val first = window.buckets.firstOrNull { it.isInVisibleWindow } ?: return ""
    val last = window.buckets.last { it.isInVisibleWindow }
    val start = first.startDate
    val end = minOf(last.endDate, periodEnd).coerceAtLeast(start)

    return when (window.scale) {
        CategoryChartScale.DAYS, CategoryChartScale.WEEKS ->
            formatCalendarRange(start, end, includeYear = start.year != periodEnd.year)
        CategoryChartScale.MONTHS -> formatMonthLabel(YearMonth.from(end))
        CategoryChartScale.YEARS -> String.format(RuLocale, yearFormat, end.year)
    }
}

/**
 * Форматирует полный диапазон видимых столбцов окна [window] для пояснения суммы в шторке «На графике».
 */
fun formatChartWindowRange(
    window: ChartWindowData,
    periodEnd: LocalDate,
): String {
    val first = window.buckets.firstOrNull { it.isInVisibleWindow } ?: return ""
    val last = window.buckets.last { it.isInVisibleWindow }
    val start = first.startDate
    val end = minOf(last.endDate, periodEnd).coerceAtLeast(start)

    return when (window.scale) {
        CategoryChartScale.DAYS, CategoryChartScale.WEEKS ->
            formatCalendarRange(start, end, includeYear = true)
        CategoryChartScale.MONTHS -> {
            val startYm = YearMonth.from(start)
            val endYm = YearMonth.from(end)
            when {
                startYm == endYm -> formatMonthLabel(endYm)
                startYm.year == endYm.year ->
                    "${formatMonthNameLowercase(startYm).replaceFirstChar { it.titlecase(RuLocale) }}–${formatMonthNameLowercase(endYm)} ${endYm.year}"
                else -> "${formatMonthLabel(startYm)} – ${formatMonthLabel(endYm)}"
            }
        }
        CategoryChartScale.YEARS ->
            if (start.year == end.year) "${end.year}" else "${start.year}–${end.year}"
    }
}

/**
 * Подписывает чип периода по базовому интервалу или выбранному столбцу.
 *
 * @param scope Активный календарный интервал.
 * @param periodEnd Правая календарная граница графика.
 * @param yearFormat Локализованный шаблон года, например `%1$d год`.
 */
fun formatScopeChipLabel(scope: ActiveInsightScope, periodEnd: LocalDate, yearFormat: String): String {
    val scale = if (scope.isFromChartFocus) {
        when (scope.kind) {
            InsightScopeKind.DAY -> CategoryChartScale.DAYS
            InsightScopeKind.WEEK -> CategoryChartScale.WEEKS
            InsightScopeKind.MONTH -> CategoryChartScale.MONTHS
            InsightScopeKind.YEAR -> CategoryChartScale.YEARS
            InsightScopeKind.CUSTOM -> null
        }
    } else {
        null
    }
    return if (scale == null) {
        formatCalendarRange(scope.startDate, scope.endDate, includeYear = true)
    } else {
        formatBucketDates(scope.startDate, scope.endDate, scale, periodEnd, yearFormat)
    }
}

/**
 * Заголовки и даты для двух строк шторки сравнения.
 *
 * @property currentTitle Название или календарный диапазон активного интервала.
 * @property previousTitle Название или календарный диапазон предыдущего интервала.
 * @property currentSubtitle Даты активного интервала, если он получил относительное название.
 * @property previousSubtitle Даты предыдущего интервала, если он получил относительное название.
 */
data class ComparisonPeriodLabels(
    val currentTitle: String,
    val previousTitle: String,
    val currentSubtitle: String? = null,
    val previousSubtitle: String? = null,
)

/**
 * Форматирует обе стороны [comparison] симметрично. Для текущих календарных периодов
 * использует пару относительных названий, для остальных показывает даты обеих сторон.
 *
 * @param scope Активный интервал сравнения.
 * @param comparison Результат сравнения с датами предыдущего интервала.
 * @param today Текущая локальная дата.
 */
@Composable
fun formatComparisonPeriodLabels(
    scope: ActiveInsightScope,
    comparison: CategoryBottomInsight.PeriodComparison,
    today: LocalDate,
): ComparisonPeriodLabels {
    val current = formatCalendarRange(scope.startDate, scope.endDate, includeYear = true)
    val previous = formatCalendarRange(comparison.prevStartDate, comparison.prevEndDate, includeYear = true)
    val relativeTitles = when {
        today !in scope.startDate..scope.endDate -> null
        scope.kind == InsightScopeKind.DAY ->
            R.string.analytics_detail_today to R.string.analytics_detail_yesterday
        scope.kind == InsightScopeKind.WEEK && scope.startDate == today.with(DayOfWeek.MONDAY) ->
            R.string.analytics_detail_comparison_this_week to R.string.analytics_detail_comparison_previous_week
        scope.kind == InsightScopeKind.MONTH && scope.startDate == today.withDayOfMonth(1) ->
            R.string.analytics_detail_comparison_this_month to R.string.analytics_detail_comparison_previous_month
        scope.kind == InsightScopeKind.YEAR && scope.startDate == today.withDayOfYear(1) ->
            R.string.analytics_detail_comparison_this_year to R.string.analytics_detail_comparison_previous_year
        else -> null
    } ?: return ComparisonPeriodLabels(current, previous)

    return ComparisonPeriodLabels(
        currentTitle = stringResource(relativeTitles.first),
        previousTitle = stringResource(relativeTitles.second),
        currentSubtitle = current,
        previousSubtitle = previous,
    )
}

/** Показывает число с русским десятичным разделителем и без незначащих нулей. */
private fun formatAxisNumber(amount: BigDecimal): String =
    amount.stripTrailingZeros().toPlainString().replace('.', AxisDecimalSeparator)

/** Форматирует даты одного столбца с учётом его масштаба. */
private fun formatBucketDates(
    start: LocalDate,
    end: LocalDate,
    scale: CategoryChartScale,
    periodEnd: LocalDate,
    yearFormat: String,
): String = when (scale) {
    CategoryChartScale.DAYS -> formatCalendarRange(start, start, includeYear = start.year != periodEnd.year)
    CategoryChartScale.WEEKS -> formatCalendarRange(
        start, minOf(end, periodEnd).coerceAtLeast(start), includeYear = true, shortMonth = true,
    )
    CategoryChartScale.MONTHS -> formatMonthLabel(YearMonth.from(start))
    CategoryChartScale.YEARS -> String.format(RuLocale, yearFormat, start.year)
}

/** Форматирует календарный диапазон для строк информационных шторок. */
internal fun formatCategoryDateRange(start: LocalDate, end: LocalDate, includeYear: Boolean = true): String =
    formatCalendarRange(start, end, includeYear = includeYear)

/** Форматирует включительный диапазон без повторения месяца и года внутри одного месяца. */
private fun formatCalendarRange(
    start: LocalDate,
    end: LocalDate,
    includeYear: Boolean,
    shortMonth: Boolean = false,
): String {
    val formatter = if (shortMonth) DayShortMonthFormatter else DayMonthFormatter
    fun label(date: LocalDate): String = date.format(formatter).trimEnd('.')

    if (start.year != end.year) return "${label(start)} ${start.year} – ${label(end)} ${end.year}"
    val dates = when {
        start == end -> label(start)
        start.month == end.month -> "${start.dayOfMonth}–${label(end)}"
        else -> "${label(start)} – ${label(end)}"
    }
    return if (includeYear) "$dates ${end.year}" else dates
}