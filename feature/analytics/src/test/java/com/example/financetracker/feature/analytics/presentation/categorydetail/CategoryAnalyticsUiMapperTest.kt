package com.example.financetracker.feature.analytics.presentation.categorydetail

import com.example.financetracker.core.model.Money
import com.example.financetracker.feature.analytics.domain.ActiveInsightScope
import com.example.financetracker.feature.analytics.domain.CategoryChartEngine
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.domain.ChartBucket
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** Проверяет русские подписи значений, столбцов, окна и чипа периода. */
class CategoryAnalyticsUiMapperTest {
    private val periodEnd = LocalDate.of(2026, 12, 21)

    /** Подпись оси использует десятичную запятую и сокращает тысячи и миллионы. */
    @Test
    fun axisLabel_usesCompactRussianNumbers() {
        assertEquals("0", formatAxisLabel(Money.ZERO, "тыс.", "млн"))
        assertEquals("5 тыс.", formatAxisLabel(Money.ofMajor(5000), "тыс.", "млн"))
        assertEquals("1,2 млн", formatAxisLabel(Money.ofMajor(1_200_000), "тыс.", "млн"))
    }

    /** Каждый масштаб имеет собственные короткие и полные подписи. */
    @Test
    fun bucketLabels_formatDatesAtEachScale() {
        val day = bucket(LocalDate.of(2026, 12, 19), CategoryChartScale.DAYS)
        val week = bucket(LocalDate.of(2026, 12, 8), CategoryChartScale.WEEKS)
        val month = bucket(LocalDate.of(2026, 11, 12), CategoryChartScale.MONTHS)
        val year = bucket(LocalDate.of(2025, 6, 14), CategoryChartScale.YEARS)

        assertEquals("19", formatBucketTick(day, CategoryChartScale.DAYS))
        assertEquals("07.12", formatBucketTick(week, CategoryChartScale.WEEKS))
        assertEquals("нояб", formatBucketTick(month, CategoryChartScale.MONTHS))
        assertEquals("2025", formatBucketTick(year, CategoryChartScale.YEARS))
        assertEquals("19 декабря", formatBucketTitle(day, CategoryChartScale.DAYS, periodEnd, "%1\$d год"))
        assertEquals("7–13 дек 2026", formatBucketTitle(week, CategoryChartScale.WEEKS, periodEnd, "%1\$d год"))
        assertEquals("Ноябрь 2026", formatBucketTitle(month, CategoryChartScale.MONTHS, periodEnd, "%1\$d год"))
        assertEquals("2025 год", formatBucketTitle(year, CategoryChartScale.YEARS, periodEnd, "%1\$d год"))
    }

    /** Подпись окна показывает диапазон для дней/недель и активный месяц или год для крупных масштабов. */
    @Test
    fun windowTitle_showsVisibleBucketsForDayMonthAndYearScales() {
        assertEquals("15–21 декабря", windowTitle(CategoryChartScale.DAYS))
        assertEquals("Декабрь 2026", windowTitle(CategoryChartScale.MONTHS))
        assertEquals("2026 год", windowTitle(CategoryChartScale.YEARS))

        val october = LocalDate.of(2026, 10, 1)
        assertEquals(
            "Октябрь 2026",
            windowTitle(CategoryChartScale.MONTHS, requestedDate = october, earliestDate = LocalDate.of(2025, 1, 1)),
        )
    }

    /** Чип базового периода показывает диапазон с годом на обеих сторонах при переходе границы года. */
    @Test
    fun scopeChipLabel_formatsDatesAcrossYearBoundary() {
        val scope = ActiveInsightScope(
            LocalDate.of(2025, 12, 29),
            LocalDate.of(2026, 1, 4),
            InsightScopeKind.CUSTOM,
            isFromChartFocus = false,
        )
        assertEquals("29 декабря 2025 – 4 января 2026", formatScopeChipLabel(scope, periodEnd, "%1\$d год"))
    }

    /** Диапазон видимого окна для шторки «На графике» всегда охватывает все видимые столбцы. */
    @Test
    fun windowRange_coversAllVisibleBucketsForEveryScale() {
        val earliest = LocalDate.of(2022, 1, 1)
        assertEquals("15–21 декабря 2026", windowRange(CategoryChartScale.DAYS, earliestDate = earliest))
        assertEquals("16 ноября – 21 декабря 2026", windowRange(CategoryChartScale.WEEKS, earliestDate = earliest))
        assertEquals("Июль–декабрь 2026", windowRange(CategoryChartScale.MONTHS, earliestDate = earliest))
        assertEquals(
            "Октябрь 2025 – Март 2026",
            windowRange(
                CategoryChartScale.MONTHS,
                requestedDate = LocalDate.of(2026, 3, 1),
                earliestDate = earliest,
            ),
        )
        assertEquals("2022–2026", windowRange(CategoryChartScale.YEARS, earliestDate = earliest))
    }

    private fun windowRange(
        scale: CategoryChartScale,
        requestedDate: LocalDate = periodEnd,
        earliestDate: LocalDate = periodEnd,
    ): String = formatChartWindowRange(
        CategoryChartEngine.buildChartWindow(
            categoryTransactions = emptyList(),
            scale = scale,
            requestedEndKey = CategoryChartEngine.bucketKey(requestedDate, scale),
            earliestDate = earliestDate,
            periodEnd = periodEnd,
            zoneId = ZoneOffset.UTC,
            isIncome = false,
        ),
        periodEnd,
    )

    private fun bucket(date: LocalDate, scale: CategoryChartScale): ChartBucket {
        val key = CategoryChartEngine.bucketKey(date, scale)
        return ChartBucket(
            key,
            CategoryChartEngine.bucketStart(key, scale),
            CategoryChartEngine.bucketEnd(key, scale, periodEnd),
            Money.ZERO,
            isOverLimit = false,
            isInVisibleWindow = true,
        )
    }

    private fun windowTitle(
        scale: CategoryChartScale,
        requestedDate: LocalDate = periodEnd,
        earliestDate: LocalDate = periodEnd,
    ): String = formatChartWindowTitle(
        CategoryChartEngine.buildChartWindow(
            categoryTransactions = emptyList(),
            scale = scale,
            requestedEndKey = CategoryChartEngine.bucketKey(requestedDate, scale),
            earliestDate = earliestDate,
            periodEnd = periodEnd,
            zoneId = ZoneOffset.UTC,
            isIncome = false,
        ),
        periodEnd,
    )
}
