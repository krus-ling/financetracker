package com.example.financetracker.feature.analytics.presentation.dynamics

import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.domain.DynamicsChartBucket
import com.example.financetracker.feature.analytics.domain.DynamicsChartWindow
import com.example.financetracker.feature.analytics.domain.DynamicsComparisonInsight
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatAxisLabel
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatMonthLabel
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatMonthNameLowercase
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatShortMonthLabel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RuLocale: Locale = Locale.forLanguageTag("ru")
private val DayMonthFullFormatter = DateTimeFormatter.ofPattern("d MMMM", RuLocale)
private val DayMonthShortFormatter = DateTimeFormatter.ofPattern("d MMM", RuLocale)
private val DayMonthNumericFormatter = DateTimeFormatter.ofPattern("dd.MM", RuLocale)
private val TypographicMinus = "−"

private val DativeMonths = listOf(
    "январю",
    "февралю",
    "марту",
    "апрелю",
    "маю",
    "июню",
    "июлю",
    "августу",
    "сентябрю",
    "октябрю",
    "ноябрю",
    "декабрю",
)

/**
 * Форматирует сумму с типографским минусом `−` для отрицательных значений и `+` для положительных.
 */
fun formatDynamicsSignedMoney(
    amount: Money,
    isHidden: Boolean,
    hiddenPlaceholder: String,
): String {
    if (isHidden) return hiddenPlaceholder
    val absFormatted = "${AmountFormatter.format(amount.abs())} ₽"
    return when {
        amount.isPositive -> "+$absFormatted"
        amount.isNegative -> "$TypographicMinus$absFormatted"
        else -> "0 ₽"
    }
}

/**
 * Форматирует подпись деления симметричной оси Y для режима «Разница» (`NET`).
 * Для нуля возвращает `"0"`, для отрицательных делений — строку с типографским минусом `−`.
 */
fun formatSignedAxisLabel(
    amount: Money,
    thousandSuffix: String,
    millionSuffix: String,
): String {
    if (amount.isZero) return "0"
    val absText = formatAxisLabel(amount.abs(), thousandSuffix, millionSuffix)
    return if (amount.isNegative) "$TypographicMinus$absText" else absText
}

/** Форматирует короткую подпись под столбцом графика динамики. */
fun formatDynamicsBucketTick(bucket: DynamicsChartBucket, scale: CategoryChartScale): String = when (scale) {
    CategoryChartScale.DAYS -> bucket.startDate.dayOfMonth.toString()
    CategoryChartScale.WEEKS -> bucket.startDate.format(DayMonthNumericFormatter)
    CategoryChartScale.MONTHS -> formatShortMonthLabel(YearMonth.from(bucket.startDate))
    CategoryChartScale.YEARS -> bucket.startDate.year.toString()
}

/**
 * Форматирует заголовок видимого окна графика динамики.
 * Для месяцев и лет показывает активный (правый) месяц/год, для дней и недель — диапазон.
 */
fun formatDynamicsWindowTitle(
    window: DynamicsChartWindow,
    maxDate: LocalDate,
    yearFormat: String,
): String {
    val first = window.buckets.firstOrNull { it.isInVisibleWindow } ?: return ""
    val last = window.buckets.last { it.isInVisibleWindow }
    val start = first.startDate
    val end = minOf(last.endDate, maxDate).coerceAtLeast(start)
    return when (window.scale) {
        CategoryChartScale.DAYS, CategoryChartScale.WEEKS ->
            formatDynamicsRange(start, end, includeYear = start.year != maxDate.year, shortMonth = false)
        CategoryChartScale.MONTHS -> formatMonthLabel(YearMonth.from(end))
        CategoryChartScale.YEARS -> String.format(RuLocale, yearFormat, end.year)
    }
}

/**
 * Форматирует заголовок конкретного интервала (используется для чипа временного фокуса и шапки графика).
 */
fun formatDynamicsScopeTitle(
    start: LocalDate,
    end: LocalDate,
    kind: InsightScopeKind,
    maxDate: LocalDate,
    yearFormat: String,
): String = when (kind) {
    InsightScopeKind.DAY -> formatDynamicsRange(start, start, includeYear = start.year != maxDate.year, shortMonth = false)
    InsightScopeKind.WEEK -> formatDynamicsRange(start, end, includeYear = end.year != maxDate.year, shortMonth = true)
    InsightScopeKind.MONTH -> formatMonthLabel(YearMonth.from(start))
    InsightScopeKind.YEAR -> String.format(RuLocale, yearFormat, start.year)
    InsightScopeKind.CUSTOM -> formatDynamicsRange(start, end, includeYear = end.year != maxDate.year, shortMonth = true)
}

/**
 * Возвращает подпись сравнения в правильном русском дательном падеже:
 * `«к ноябрю»`, `«к декабрю 2025»`, `«к 2025 году»`, `«к прошлой неделе»`, `«к 24 декабря»`.
 */
fun formatDativeComparisonLabel(
    comparison: DynamicsComparisonInsight,
    today: LocalDate,
): String = when (comparison.scopeKind) {
    InsightScopeKind.MONTH -> {
        val monthDative = DativeMonths[comparison.prevStart.monthValue - 1]
        if (comparison.prevStart.year != comparison.currentStart.year) {
            "к $monthDative ${comparison.prevStart.year}"
        } else {
            "к $monthDative"
        }
    }
    InsightScopeKind.YEAR -> "к ${comparison.prevStart.year} году"
    InsightScopeKind.WEEK -> {
        if (comparison.currentStart == today.with(DayOfWeek.MONDAY)) {
            "к прошлой неделе"
        } else {
            val range = formatDynamicsRange(
                comparison.prevStart,
                comparison.prevEnd,
                includeYear = comparison.prevEnd.year != comparison.currentEnd.year,
                shortMonth = true,
            )
            "к $range"
        }
    }
    InsightScopeKind.DAY -> {
        val date = formatDynamicsRange(
            comparison.prevStart,
            comparison.prevStart,
            includeYear = comparison.prevStart.year != comparison.currentStart.year,
            shortMonth = false,
        )
        "к $date"
    }
    InsightScopeKind.CUSTOM -> {
        val range = formatDynamicsRange(
            comparison.prevStart,
            comparison.prevEnd,
            includeYear = comparison.prevEnd.year != comparison.currentEnd.year,
            shortMonth = true,
        )
        "к $range"
    }
}

/**
 * Форматирует предложную фразу периода для подзаголовка карточки «Итоги»:
 * `«за декабрь»`, `«за 2026 год»`, `«за 21–25 дек»`, `«за 21 декабря»`.
 */
fun formatInPeriodPhrase(
    scopeStart: LocalDate,
    scopeEnd: LocalDate,
    scopeKind: InsightScopeKind,
    today: LocalDate,
): String = when (scopeKind) {
    InsightScopeKind.MONTH -> {
        val month = formatMonthNameLowercase(YearMonth.from(scopeStart))
        if (scopeStart.year != today.year) "за $month ${scopeStart.year}" else "за $month"
    }
    InsightScopeKind.YEAR -> "за ${scopeStart.year} год"
    InsightScopeKind.DAY -> {
        val date = formatDynamicsRange(
            scopeStart,
            scopeStart,
            includeYear = scopeStart.year != today.year,
            shortMonth = false,
        )
        "за $date"
    }
    InsightScopeKind.WEEK, InsightScopeKind.CUSTOM -> {
        val range = formatDynamicsRange(
            scopeStart,
            scopeEnd,
            includeYear = scopeEnd.year != today.year,
            shortMonth = true,
        )
        "за $range"
    }
}

/**
 * Короткая подпись периода для строк горизонтальных полос сравнения и заголовков шторок:
 * `«Декабрь»`, `«Ноябрь»`, `«2026»`, `«21–25 дек»`, `«25 дек»`.
 */
fun formatShortScopeLabel(
    start: LocalDate,
    end: LocalDate,
    kind: InsightScopeKind,
): String = when (kind) {
    InsightScopeKind.MONTH -> formatMonthNameLowercase(YearMonth.from(start))
        .replaceFirstChar { it.titlecase(RuLocale) }
    InsightScopeKind.YEAR -> start.year.toString()
    InsightScopeKind.DAY -> start.format(DayMonthShortFormatter).trimEnd('.')
    InsightScopeKind.WEEK, InsightScopeKind.CUSTOM ->
        formatDynamicsRange(start, end, includeYear = false, shortMonth = true)
}

/** Форматирует процент со знаком (`+23%`, `−15%`, `0%`). */
fun formatSignedPercent(percent: Int): String = when {
    percent > 0 -> "+$percent%"
    percent < 0 -> "$TypographicMinus${-percent}%"
    else -> "0%"
}

/** Форматирует календарный диапазон без дублирования месяца и года внутри одного месяца. */
internal fun formatDynamicsRange(
    start: LocalDate,
    end: LocalDate,
    includeYear: Boolean,
    shortMonth: Boolean,
): String {
    val formatter = if (shortMonth) DayMonthShortFormatter else DayMonthFullFormatter
    fun label(date: LocalDate): String = date.format(formatter).trimEnd('.')

    if (start.year != end.year) {
        return "${label(start)} ${start.year} – ${label(end)} ${end.year}"
    }
    val dates = when {
        start == end -> label(start)
        start.month == end.month -> "${start.dayOfMonth}–${label(end)}"
        else -> "${label(start)} – ${label(end)}"
    }
    return if (includeYear) "$dates ${end.year}" else dates
}
