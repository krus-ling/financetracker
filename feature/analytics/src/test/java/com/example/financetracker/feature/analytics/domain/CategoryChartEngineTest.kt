package com.example.financetracker.feature.analytics.domain

import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

/** Проверяет календарные границы столбцов и ограничения навигации по истории. */
class CategoryChartEngineTest {

    /** День образует отдельный интервал из одной календарной даты. */
    @Test
    fun dayBucket_startsAndEndsOnTheSameDate() {
        val date = LocalDate.of(2026, 1, 1)
        val scale = CategoryChartScale.DAYS
        val key = CategoryChartEngine.bucketKey(date, scale)

        assertEquals(key + 1, CategoryChartEngine.bucketKey(date.plusDays(1), scale))
        assertEquals(date, CategoryChartEngine.bucketStart(key, scale))
        assertEquals(date, CategoryChartEngine.bucketEnd(key, scale, date.plusDays(2)))
    }

    /** Понедельник и воскресенье одной недели сохраняют общий ключ на стыке двух лет. */
    @Test
    fun weekBucket_crossesYearBoundaryFromMondayToSunday() {
        val monday = LocalDate.of(2025, 12, 29)
        val sunday = LocalDate.of(2026, 1, 4)
        val scale = CategoryChartScale.WEEKS
        val key = CategoryChartEngine.bucketKey(monday, scale)

        assertEquals(key, CategoryChartEngine.bucketKey(sunday, scale))
        assertEquals(key + 1, CategoryChartEngine.bucketKey(sunday.plusDays(1), scale))
        assertEquals(monday, CategoryChartEngine.bucketStart(key, scale))
        assertEquals(sunday, CategoryChartEngine.bucketEnd(key, scale, sunday.plusDays(1)))
    }

    /** Воскресенье перед опорным понедельником получает отрицательный ключ. */
    @Test
    fun weekBucket_beforeEpochMondayUsesPreviousKey() {
        val sunday = LocalDate.of(1970, 1, 4)
        val scale = CategoryChartScale.WEEKS
        val key = CategoryChartEngine.bucketKey(sunday, scale)

        assertEquals(-1L, key)
        assertEquals(LocalDate.of(1969, 12, 29), CategoryChartEngine.bucketStart(key, scale))
    }

    /** Помесячные ключи идут подряд через Новый год, конец января ограничен датой периода. */
    @Test
    fun monthBucket_rollsOverAtNewYearAndRespectsPeriodEnd() {
        val decemberStart = LocalDate.of(2025, 12, 1)
        val januaryStart = LocalDate.of(2026, 1, 1)
        val periodEnd = LocalDate.of(2026, 1, 21)
        val scale = CategoryChartScale.MONTHS
        val decemberKey = CategoryChartEngine.bucketKey(decemberStart, scale)
        val januaryKey = CategoryChartEngine.bucketKey(periodEnd, scale)

        assertEquals(decemberKey + 1, januaryKey)
        assertEquals(decemberStart, CategoryChartEngine.bucketStart(decemberKey, scale))
        assertEquals(januaryStart, CategoryChartEngine.bucketStart(januaryKey, scale))
        assertEquals(januaryStart.minusDays(1), CategoryChartEngine.bucketEnd(decemberKey, scale, periodEnd))
        assertEquals(periodEnd, CategoryChartEngine.bucketEnd(januaryKey, scale, periodEnd))
    }

    /** Годовой столбец охватывает календарный год включительно. */
    @Test
    fun yearBucket_usesCalendarYearBoundaries() {
        val date = LocalDate.of(2025, 10, 12)
        val scale = CategoryChartScale.YEARS
        val key = CategoryChartEngine.bucketKey(date, scale)

        assertEquals(2025L, key)
        assertEquals(LocalDate.of(2025, 1, 1), CategoryChartEngine.bucketStart(key, scale))
        assertEquals(LocalDate.of(2025, 12, 31), CategoryChartEngine.bucketEnd(key, scale, date.plusYears(1)))
    }

    /** При короткой истории обе границы навигации совпадают с правым ключом периода. */
    @Test
    fun clampWindowEndKey_shortHistoryPinsWindowToPeriodEnd() {
        val earliestDate = LocalDate.of(2026, 1, 20)
        val periodEnd = earliestDate.plusDays(1)
        val scale = CategoryChartScale.DAYS
        val newestKey = CategoryChartEngine.bucketKey(periodEnd, scale)

        assertEquals(
            newestKey,
            CategoryChartEngine.clampWindowEndKey(newestKey - 7, scale, earliestDate, periodEnd),
        )
        assertEquals(
            newestKey,
            CategoryChartEngine.clampWindowEndKey(newestKey + 7, scale, earliestDate, periodEnd),
        )
    }

    /** Старейшее окно начинается в первый день истории, допустимая позиция сохраняется. */
    @Test
    fun clampWindowEndKey_clampsToOldestFullWindow() {
        val earliestDate = LocalDate.of(2026, 1, 1)
        val periodEnd = LocalDate.of(2026, 1, 21)
        val scale = CategoryChartScale.DAYS
        val earliestKey = CategoryChartEngine.bucketKey(earliestDate, scale)
        val oldestEndKey = CategoryChartEngine.bucketKey(LocalDate.of(2026, 1, 7), scale)
        val requestedEndKey = CategoryChartEngine.bucketKey(LocalDate.of(2026, 1, 14), scale)

        assertEquals(
            oldestEndKey,
            CategoryChartEngine.clampWindowEndKey(earliestKey, scale, earliestDate, periodEnd),
        )
        assertEquals(
            requestedEndKey,
            CategoryChartEngine.clampWindowEndKey(requestedEndKey, scale, earliestDate, periodEnd),
        )
    }

    /** При первой операции в декабре окно включает пять пустых месяцев перед декабрём. */
    @Test
    fun buildChartWindow_firstMonthShowsJulyThroughDecember() {
        val first = LocalDate.of(2026, 12, 15)
        val end = LocalDate.of(2026, 12, 21)
        val scale = CategoryChartEngine.defaultScaleForPeriod(
            AnalyticsPeriodType.MONTH, end.withDayOfMonth(1), end,
        )
        val window = CategoryChartEngine.buildChartWindow(
            categoryTransactions = listOf(transaction(first, 5_000)),
            scale = scale,
            requestedEndKey = CategoryChartEngine.bucketKey(end, scale),
            earliestDate = first,
            periodEnd = end,
            zoneId = ZoneOffset.UTC,
            isIncome = false,
        )

        val visible = window.buckets.filter { it.isInVisibleWindow }
        assertEquals((7..12).map { LocalDate.of(2026, it, 1) }, visible.map { it.startDate })
        assertEquals(List(5) { Money.ZERO } + Money(5_000), visible.map { it.amount })
        assertEquals(end, visible.last().endDate)
        assertFalse(window.canPanPrev)
        assertFalse(window.canPanNext)
    }

    /** Запас 12% для лимита в 107,15 ₽ выводит потолок за границу 120 ₽ на одну копейку. */
    @Test
    fun niceAxisTop_visibleLimitRoundsUpAtOneKopeckBoundary() {
        fun top(limit: Money, showLimitLine: Boolean) = CategoryChartEngine.niceAxisTop(
            maxVisible = Money.ZERO,
            monthlyLimit = limit,
            showLimitLine = showLimitLine,
            isIncome = false,
        )

        assertEquals(Money.ofMajor(120), top(Money(10_714), showLimitLine = true))
        assertEquals(Money.ofMajor(160), top(Money(10_715), showLimitLine = true))
        assertEquals(Money.ofMajor(2_000), top(Money(10_715), showLimitLine = false))
    }

    /** При увеличении незавершённого месяца фокус попадает на последний доступный день. */
    @Test
    fun zoomAnchored_partialMonthFocusReturnsToOriginalKeyAfterReversePinch() {
        val first = LocalDate.of(2026, 12, 15)
        val end = LocalDate.of(2026, 12, 21)
        val months = CategoryChartScale.MONTHS
        val monthKey = CategoryChartEngine.bucketKey(end, months)
        val days = CategoryChartEngine.zoomAnchored(
            currentScale = months,
            targetScale = CategoryChartScale.DAYS,
            currentEndKey = monthKey,
            earliestDate = first,
            periodEnd = end,
            focusedBucketKey = monthKey,
            anchorFraction = 0.1f,
        )

        assertEquals(end.toEpochDay(), days.focusKey)
        assertEquals(end.toEpochDay(), days.endKey)
        val restored = CategoryChartEngine.zoomAnchored(
            currentScale = days.scale,
            targetScale = months,
            currentEndKey = days.endKey,
            earliestDate = first,
            periodEnd = end,
            focusedBucketKey = days.focusKey,
            anchorFraction = 0.9f,
            previousAnchor = days.returnAnchor,
        )
        assertEquals(ZoomResult(months, monthKey, monthKey, null), restored)
    }

    /** Фокус пересчитывает сводку по одному дню, сброс возвращает исходный месяц. */
    @Test
    fun buildInsights_focusUsesBucketAndClearingItRestoresPeriod() {
        val today = LocalDate.of(2026, 1, 21)
        val focusedDate = LocalDate.of(2025, 12, 31)
        val history = listOf(
            transaction(focusedDate.minusDays(1), 1_000),
            transaction(focusedDate, 500, note = "Хлеб"),
            transaction(focusedDate, 2_500, note = "Овощи"),
            transaction(focusedDate, 8_000).copy(isDeleted = true),
            transaction(today, 15_000),
            transaction(today.plusDays(1), 20_000),
        )
        val focused = insights(
            history, today.withDayOfMonth(1), today, InsightScopeKind.MONTH,
            scale = CategoryChartScale.DAYS,
            focusedBucketKey = CategoryChartEngine.bucketKey(focusedDate, CategoryChartScale.DAYS),
        )

        assertEquals(ActiveInsightScope(focusedDate, focusedDate, InsightScopeKind.DAY, true), focused.scope)
        assertEquals(Money(3_000), focused.total)
        assertEquals(2, focused.transactionCount)
        assertEquals(InsightAverageMetric.AverageCheck(Money(1_500), 2), focused.averageMetric)
        assertEquals(InsightPeakMetric.LargestTransaction("Овощи", Money(2_500), focusedDate), focused.peakMetric)
        val comparison = focused.bottomInsight as CategoryBottomInsight.PeriodComparison
        assertEquals(focusedDate.minusDays(1), comparison.prevStartDate)
        assertEquals(focusedDate.minusDays(1), comparison.prevEndDate)
        assertEquals(Money(1_000), comparison.previousTotal)

        val restored = insights(history, today.withDayOfMonth(1), today, InsightScopeKind.MONTH)
        assertEquals(ActiveInsightScope(today.withDayOfMonth(1), today, InsightScopeKind.MONTH, false), restored.scope)
        assertEquals(Money(15_000), restored.total)
    }

    /** Среднее за год включает пустые месяцы, пик определяется по сумме за месяц. */
    @Test
    fun buildInsights_yearAveragesAllCalendarMonthsAndFindsPeakMonth() {
        val start = LocalDate.of(2025, 1, 1)
        val end = LocalDate.of(2025, 12, 31)
        val history = listOf(
            transaction(start.minusDays(1), 6_000),
            transaction(start, 5_000),
            transaction(end.minusDays(1), 3_000),
            transaction(end, 4_000),
        )

        val summary = insights(history, start, end, InsightScopeKind.YEAR)

        assertEquals(InsightAverageMetric.Monthly(Money(1_000), 12), summary.averageMetric)
        assertEquals(InsightPeakMetric.PeakMonth(YearMonth.of(2025, 12), Money(7_000)), summary.peakMetric)
        val comparison = summary.bottomInsight as CategoryBottomInsight.PeriodComparison
        assertEquals(LocalDate.of(2024, 1, 1), comparison.prevStartDate)
        assertEquals(LocalDate.of(2024, 12, 31), comparison.prevEndDate)
    }

    /** Прогноз различает запас по лимиту, риск превышения и фактическое превышение. */
    @Test
    fun buildInsights_currentExpenseMonthProjectsPaceAndSafeAllowance() {
        val start = LocalDate.of(2026, 3, 1)
        val today = start.plusDays(9)
        val limit = Money(100_000)
        val expectedBySpend = mapOf(
            10_001L to (Money(31_003) to false),
            40_000L to (Money(124_000) to true),
            110_000L to (Money(341_000) to true),
        )

        for ((spent, expectation) in expectedBySpend) {
            val (projected, isProjectedOver) = expectation
            val summary = insights(
                listOf(transaction(start, spent)), start, today, InsightScopeKind.MONTH, limit = limit,
            )
            val forecast = summary.bottomInsight as CategoryBottomInsight.PaceForecast

            assertEquals(Money(spent), forecast.spent)
            assertEquals(limit - Money(spent), forecast.remaining)
            assertEquals(21, forecast.remainingDays)
            assertEquals(Money(spent / 10), forecast.currentDailyPace)
            assertEquals(projected, forecast.projectedTotal)
            assertEquals(Money((100_000 - spent).coerceAtLeast(0L) / 21), forecast.safeDailyAllowance)
            assertEquals(isProjectedOver, forecast.isProjectedOverLimit)
        }
    }

    /** Последний день месяца и закрытый месяц используют сравнение с предыдущим месяцем. */
    @Test
    fun buildInsights_lastDayAndClosedMonthCompareInsteadOfForecasting() {
        val start = LocalDate.of(2026, 2, 1)
        val end = LocalDate.of(2026, 2, 28)
        val previousStart = LocalDate.of(2026, 1, 1)
        val history = listOf(transaction(previousStart, 10_000), transaction(end, 7_500))

        for (today in listOf(end, end.plusDays(10))) {
            val summary = insights(
                history, start, end, InsightScopeKind.MONTH, today = today, limit = Money(100_000),
            )
            val comparison = summary.bottomInsight as CategoryBottomInsight.PeriodComparison

            assertEquals(previousStart, comparison.prevStartDate)
            assertEquals(start.minusDays(1), comparison.prevEndDate)
            assertEquals(Money(-2_500), comparison.diff)
            assertEquals(-25, comparison.diffPercent)
            assertEquals(true, comparison.isPositiveOutcome)
        }
    }

    /** Метрики доходов основаны на выплатах, а рост считается благоприятным. */
    @Test
    fun buildInsights_incomeMonthUsesIndividualPayoutsAndFavorsGrowth() {
        val start = LocalDate.of(2026, 4, 1)
        val today = start.plusDays(9)
        val income = TransactionType.INCOME
        val history = listOf(
            transaction(start.minusDays(1), 1_500, income),
            transaction(start, 800, income),
            transaction(start, 800, income),
            transaction(today, 900, income, note = "Премия"),
        )

        val summary = insights(
            history, start, today, InsightScopeKind.MONTH, isIncome = true, limit = Money(10_000),
        )

        assertEquals(InsightAverageMetric.AverageCheck(Money(833), 3), summary.averageMetric)
        assertEquals(InsightPeakMetric.LargestTransaction("Премия", Money(900), today), summary.peakMetric)
        val comparison = summary.bottomInsight as CategoryBottomInsight.PeriodComparison
        assertEquals(67, comparison.diffPercent)
        assertEquals(true, comparison.isPositiveOutcome)
    }

    /** Произвольный период сравнивается с предыдущим интервалом той же длины. */
    @Test
    fun buildInsights_customPeriodWithoutHistoryHasNoComparisonPercent() {
        val start = LocalDate.of(2026, 4, 5)
        val end = start.plusDays(2)
        val summary = insights(listOf(transaction(end, 301)), start, end, InsightScopeKind.CUSTOM)

        assertEquals(3, summary.daysCount)
        assertEquals(InsightAverageMetric.Daily(Money(100), 3), summary.averageMetric)
        assertEquals(InsightPeakMetric.PeakDay(end, Money(301)), summary.peakMetric)
        val comparison = summary.bottomInsight as CategoryBottomInsight.PeriodComparison
        assertEquals(start.minusDays(3), comparison.prevStartDate)
        assertEquals(start.minusDays(1), comparison.prevEndDate)
        assertNull(comparison.diffPercent)
        assertNull(comparison.isPositiveOutcome)
    }

    /** Календарный столбец сохраняет начало месяца, а столбец целиком до истории сбрасывает фокус. */
    @Test
    fun buildInsights_focusKeepsCalendarMonthAndIgnoresPaddingBeforeHistory() {
        val first = LocalDate.of(2026, 4, 8)
        val today = first.plusDays(2)
        val start = today.withDayOfMonth(1)
        val history = listOf(transaction(first, 200))
        val scale = CategoryChartScale.MONTHS
        val focused = insights(
            history, start, today, InsightScopeKind.MONTH,
            earliestDate = first, scale = scale,
            focusedBucketKey = CategoryChartEngine.bucketKey(first, scale),
            limit = Money(1_000),
        )
        val padding = insights(
            history, start, today, InsightScopeKind.MONTH,
            earliestDate = first, scale = scale,
            focusedBucketKey = CategoryChartEngine.bucketKey(first.minusMonths(1), scale),
        )

        assertEquals(ActiveInsightScope(start, today, InsightScopeKind.MONTH, true), focused.scope)
        assertTrue(focused.bottomInsight is CategoryBottomInsight.PaceForecast)
        assertEquals(ActiveInsightScope(start, today, InsightScopeKind.MONTH, false), padding.scope)

        val closedMonth = insights(
            history, start, LocalDate.of(2026, 4, 30), InsightScopeKind.MONTH,
            today = LocalDate.of(2026, 5, 1),
            earliestDate = first, scale = scale,
            focusedBucketKey = CategoryChartEngine.bucketKey(first, scale),
            limit = Money(1_000),
        )
        val comparison = closedMonth.bottomInsight as CategoryBottomInsight.PeriodComparison
        assertEquals(LocalDate.of(2026, 3, 1), comparison.prevStartDate)
        assertEquals(LocalDate.of(2026, 3, 31), comparison.prevEndDate)
    }

    /** Перевод часов назад сводит будущий период к одной исходной дате. */
    @Test
    fun buildInsights_clockBeforePeriodStartNormalizesToSingleDay() {
        val start = LocalDate.of(2026, 4, 5)
        val summary = insights(
            emptyList(), start, start.plusDays(3), InsightScopeKind.CUSTOM,
            earliestDate = start, today = start.minusDays(1),
        )

        assertEquals(ActiveInsightScope(start, start, InsightScopeKind.CUSTOM, false), summary.scope)
        assertEquals(1, summary.daysCount)
    }

    /** Пустой день даёт нулевой средний чек, без пиковой операции. */
    @Test
    fun buildInsights_emptyDayHasNoPeakAndNoComparisonOutcome() {
        val date = LocalDate.of(2026, 4, 5)
        val summary = insights(emptyList(), date, date, InsightScopeKind.DAY, earliestDate = date)

        assertEquals(Money.ZERO, summary.total)
        assertEquals(0, summary.transactionCount)
        assertEquals(InsightAverageMetric.AverageCheck(Money.ZERO, 0), summary.averageMetric)
        assertNull(summary.peakMetric)
        val comparison = summary.bottomInsight as CategoryBottomInsight.PeriodComparison
        assertNull(comparison.diffPercent)
        assertNull(comparison.isPositiveOutcome)
    }

    /** Собирает сводку для тестового периода и неизменного часового пояса. */
    private fun insights(
        history: List<Transaction>,
        start: LocalDate,
        end: LocalDate,
        kind: InsightScopeKind,
        today: LocalDate = end,
        earliestDate: LocalDate = history.minOf {
            Instant.ofEpochMilli(it.dateTime).atZone(ZoneOffset.UTC).toLocalDate()
        },
        scale: CategoryChartScale = CategoryChartScale.MONTHS,
        focusedBucketKey: Long? = null,
        isIncome: Boolean = false,
        limit: Money? = null,
    ): CategoryInsightSummary = CategoryChartEngine.buildInsights(
        categoryTransactions = history,
        period = start..end,
        periodKind = kind,
        earliestDate = earliestDate,
        scale = scale,
        today = today,
        zoneId = ZoneOffset.UTC,
        isIncome = isIncome,
        focusedBucketKey = focusedBucketKey,
        limit = limit,
    )

    /** Создаёт операцию на начало указанного дня в UTC. */
    private fun transaction(
        date: LocalDate,
        minorUnits: Long,
        type: TransactionType = TransactionType.EXPENSE,
        note: String? = null,
    ): Transaction = Transaction(
        id = "$date-$minorUnits-$type",
        amount = Money(minorUnits),
        type = type,
        categoryId = "category",
        dateTime = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        note = note,
    )
}
