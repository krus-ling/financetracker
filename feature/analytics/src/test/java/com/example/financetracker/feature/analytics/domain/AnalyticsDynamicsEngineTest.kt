package com.example.financetracker.feature.analytics.domain

import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.feature.analytics.presentation.AnalyticsViewModel
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class AnalyticsDynamicsEngineTest {

    private val utc = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 25)

    private fun tx(
        id: String,
        rubles: Long,
        type: TransactionType,
        date: LocalDate,
        categoryId: String = "food",
        isDeleted: Boolean = false,
        note: String? = null,
    ) = Transaction(
        id = id,
        amount = Money.ofMajor(rubles),
        type = type,
        categoryId = categoryId,
        dateTime = date.atTime(12, 0).toInstant(utc).toEpochMilli(),
        note = note,
        isDeleted = isDeleted,
    )

    @Test
    fun nativeScaleFor_andSelectableFlag_matchPeriodTypes() {
        assertEquals(
            CategoryChartScale.WEEKS,
            AnalyticsDynamicsEngine.nativeScaleFor(
                AnalyticsPeriodType.WEEK,
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 27),
            ),
        )
        assertEquals(
            CategoryChartScale.MONTHS,
            AnalyticsDynamicsEngine.nativeScaleFor(
                AnalyticsPeriodType.MONTH,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
            ),
        )
        assertEquals(
            CategoryChartScale.YEARS,
            AnalyticsDynamicsEngine.nativeScaleFor(
                AnalyticsPeriodType.YEAR,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
            ),
        )
        assertEquals(
            CategoryChartScale.DAYS,
            AnalyticsDynamicsEngine.nativeScaleFor(
                AnalyticsPeriodType.CUSTOM,
                LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 12, 25),
            ),
        )
        assertEquals(
            CategoryChartScale.WEEKS,
            AnalyticsDynamicsEngine.nativeScaleFor(
                AnalyticsPeriodType.CUSTOM,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 12, 15),
            ),
        )
        assertEquals(
            CategoryChartScale.MONTHS,
            AnalyticsDynamicsEngine.nativeScaleFor(
                AnalyticsPeriodType.CUSTOM,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 25),
            ),
        )
        assertEquals(
            CategoryChartScale.YEARS,
            AnalyticsDynamicsEngine.nativeScaleFor(
                AnalyticsPeriodType.CUSTOM,
                LocalDate.of(2022, 1, 1),
                LocalDate.of(2026, 12, 25),
            ),
        )

        assertTrue(AnalyticsDynamicsEngine.isNativeSelectablePeriod(AnalyticsPeriodType.WEEK, CategoryChartScale.WEEKS))
        assertTrue(AnalyticsDynamicsEngine.isNativeSelectablePeriod(AnalyticsPeriodType.MONTH, CategoryChartScale.MONTHS))
        assertTrue(AnalyticsDynamicsEngine.isNativeSelectablePeriod(AnalyticsPeriodType.YEAR, CategoryChartScale.YEARS))
        assertFalse(AnalyticsDynamicsEngine.isNativeSelectablePeriod(AnalyticsPeriodType.MONTH, CategoryChartScale.DAYS))
        assertFalse(AnalyticsDynamicsEngine.isNativeSelectablePeriod(AnalyticsPeriodType.CUSTOM, CategoryChartScale.DAYS))
    }

    @Test
    fun buildWindow_ignoresTransfersAndDeleted_andBuildsSymmetricAndPairedAxes() {
        val earliest = LocalDate.of(2026, 1, 1)
        val transactions = listOf(
            tx("1", 100_000, TransactionType.INCOME, LocalDate.of(2026, 12, 5)),
            tx("2", 40_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 10)),
            tx("3", 90_000, TransactionType.EXPENSE, LocalDate.of(2026, 11, 10)),
            tx("4", 20_000, TransactionType.INCOME, LocalDate.of(2026, 11, 15)),
            tx("5", 500_000, TransactionType.TRANSFER, LocalDate.of(2026, 12, 12)),
            tx("6", 500_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 12), isDeleted = true),
        )
        val endKey = CategoryChartEngine.bucketKey(today, CategoryChartScale.MONTHS)

        val window = AnalyticsDynamicsEngine.buildWindow(
            transactions = transactions,
            scale = CategoryChartScale.MONTHS,
            mode = DynamicsChartMode.NET,
            requestedEndKey = endKey,
            earliestDate = earliest,
            maxDate = today,
            zoneId = utc,
        )

        val dec = window.buckets.first { it.key == endKey }
        val nov = window.buckets.first { it.key == endKey - 1 }
        assertEquals(Money.ofMajor(100_000), dec.income)
        assertEquals(Money.ofMajor(40_000), dec.expense)
        assertEquals(Money.ofMajor(60_000), dec.net)
        assertEquals(Money.ofMajor(-70_000), nov.net)
        assertTrue(window.yAxisTop >= Money.ofMajor(100_000))
        assertEquals(0L, window.yAxisTop.minorUnits % (4 * Money.MINOR_FACTOR))
        assertTrue(window.yAxisHalfRange >= Money.ofMajor(70_000))
        assertEquals(0L, window.yAxisHalfRange.minorUnits % (2 * Money.MINOR_FACTOR))
        // Буферные месяцы слева присутствуют
        assertTrue(window.buckets.any { !it.isInVisibleWindow && it.key < window.windowStartKey })
    }

    @Test
    fun niceSymmetricAxisHalf_emptyDataReturnsPositiveFallback() {
        val half = AnalyticsDynamicsEngine.niceSymmetricAxisHalf(Money.ZERO)
        assertEquals(Money.ofMajor(2_000), half)
        assertEquals(0L, half.minorUnits % (2 * Money.MINOR_FACTOR))
    }

    @Test
    fun buildSummary_handlesSurplusDeficitEmptyAndPeakKinds() {
        val decStart = LocalDate.of(2026, 12, 1)
        val decEnd = LocalDate.of(2026, 12, 25)
        val surplus = AnalyticsDynamicsEngine.buildSummary(
            transactions = listOf(
                tx("1", 200_000, TransactionType.INCOME, LocalDate.of(2026, 12, 1)),
                tx("2", 20_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 5)),
                tx("3", 15_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 5)),
                tx("4", 15_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 12)),
            ),
            scopeStart = decStart,
            scopeEnd = decEnd,
            scopeKind = InsightScopeKind.MONTH,
            zoneId = utc,
        )
        assertEquals(Money.ofMajor(150_000), surplus.net)
        assertEquals(75, surplus.savingsPercent)
        assertEquals(25, surplus.spentPercent)
        assertEquals(25, surplus.daysCount)
        assertEquals(Money.ofMajor(2_000), surplus.averageDailyExpense)
        assertEquals(
            DynamicsPeakMetric.PeakDay(LocalDate.of(2026, 12, 5), Money.ofMajor(35_000)),
            surplus.peakExpense,
        )

        val deficit = AnalyticsDynamicsEngine.buildSummary(
            transactions = listOf(
                tx("1", 50_000, TransactionType.INCOME, LocalDate.of(2026, 12, 1)),
                tx("2", 80_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 3)),
            ),
            scopeStart = decStart,
            scopeEnd = decEnd,
            scopeKind = InsightScopeKind.MONTH,
            zoneId = utc,
        )
        assertEquals(Money.ofMajor(-30_000), deficit.net)
        assertNull(deficit.savingsPercent)
        assertEquals(0, deficit.spentPercent)

        val empty = AnalyticsDynamicsEngine.buildSummary(
            transactions = emptyList(),
            scopeStart = decStart,
            scopeEnd = decEnd,
            scopeKind = InsightScopeKind.MONTH,
            zoneId = utc,
        )
        assertNull(empty.savingsPercent)
        assertNull(empty.peakExpense)

        val yearSummary = AnalyticsDynamicsEngine.buildSummary(
            transactions = listOf(
                tx("1", 10_000, TransactionType.EXPENSE, LocalDate.of(2026, 3, 2)),
                tx("2", 25_000, TransactionType.EXPENSE, LocalDate.of(2026, 10, 4)),
                tx("3", 15_000, TransactionType.EXPENSE, LocalDate.of(2026, 10, 9)),
            ),
            scopeStart = LocalDate.of(2026, 1, 1),
            scopeEnd = today,
            scopeKind = InsightScopeKind.YEAR,
            zoneId = utc,
        )
        assertEquals(
            DynamicsPeakMetric.PeakMonth(YearMonth.of(2026, 10), Money.ofMajor(40_000)),
            yearSummary.peakExpense,
        )

        val daySummary = AnalyticsDynamicsEngine.buildSummary(
            transactions = listOf(
                tx("1", 1_200, TransactionType.EXPENSE, today, note = "Обед"),
                tx("2", 4_500, TransactionType.EXPENSE, today, note = "Продукты"),
            ),
            scopeStart = today,
            scopeEnd = today,
            scopeKind = InsightScopeKind.DAY,
            zoneId = utc,
        )
        assertEquals(
            DynamicsPeakMetric.LargestExpense("Продукты", Money.ofMajor(4_500), today),
            daySummary.peakExpense,
        )
    }

    @Test
    fun buildComparison_computesDiffsAndHandlesZeroPrevious() {
        val comparison = AnalyticsDynamicsEngine.buildComparison(
            transactions = listOf(
                tx("1", 100_000, TransactionType.INCOME, LocalDate.of(2026, 11, 5)),
                tx("2", 125_000, TransactionType.INCOME, LocalDate.of(2026, 12, 5)),
                tx("3", 30_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 10)),
            ),
            scopeStart = LocalDate.of(2026, 12, 1),
            scopeEnd = today,
            scopeKind = InsightScopeKind.MONTH,
            zoneId = utc,
        )

        assertEquals(LocalDate.of(2026, 11, 1), comparison.prevStart)
        assertEquals(LocalDate.of(2026, 11, 30), comparison.prevEnd)
        assertEquals(Money.ofMajor(25_000), comparison.incomeDiff)
        assertEquals(25, comparison.incomeDiffPercent)
        assertEquals(Money.ofMajor(30_000), comparison.expenseDiff)
        assertNull(comparison.expenseDiffPercent)
        assertEquals(Money.ofMajor(-5_000), comparison.netDiff)
    }

    @Test
    fun buildTopMovers_sortsByAbsoluteDiffFiltersZeroAndHandlesNewCategories() {
        val categories = mapOf(
            "food" to Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"),
            "cafe" to Category("cafe", "Кафе", CategoryType.EXPENSE, "ic_cafe"),
            "taxi" to Category("taxi", "Такси", CategoryType.EXPENSE, "ic_taxi"),
            "home" to Category("home", "Дом", CategoryType.EXPENSE, "ic_home"),
            "new_cat" to Category("new_cat", "Подарки", CategoryType.EXPENSE, "ic_gift"),
        )
        val transactions = listOf(
            // food: 20k -> 35k (+15k)
            tx("1", 20_000, TransactionType.EXPENSE, LocalDate.of(2026, 11, 5), "food"),
            tx("2", 35_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 5), "food"),
            // cafe: 18k -> 8k (-10k)
            tx("3", 18_000, TransactionType.EXPENSE, LocalDate.of(2026, 11, 6), "cafe"),
            tx("4", 8_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 6), "cafe"),
            // new_cat: 0 -> 20k (+20k, новая)
            tx("5", 20_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 7), "new_cat"),
            // home: 10k -> 10k (0 — отфильтровывается)
            tx("6", 10_000, TransactionType.EXPENSE, LocalDate.of(2026, 11, 8), "home"),
            tx("7", 10_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 8), "home"),
            // uncategorized: 0 -> 5k
            tx("8", 5_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 9), ""),
            // taxi: 2k -> 3k (+1k, 5-е место — не попадёт в limit = 4)
            tx("9", 2_000, TransactionType.EXPENSE, LocalDate.of(2026, 11, 9), "taxi"),
            tx("10", 3_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 9), "taxi"),
            // ignored income / transfer / deleted
            tx("11", 500_000, TransactionType.INCOME, LocalDate.of(2026, 12, 9), "salary"),
            tx("12", 500_000, TransactionType.TRANSFER, LocalDate.of(2026, 12, 9), "food"),
            tx("13", 500_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 9), "taxi", isDeleted = true),
        )

        val movers = AnalyticsDynamicsEngine.buildTopMovers(
            transactions = transactions,
            categoriesById = categories,
            currentRange = LocalDate.of(2026, 12, 1)..today,
            prevRange = LocalDate.of(2026, 11, 1)..LocalDate.of(2026, 11, 30),
            zoneId = utc,
            limit = 4,
        )

        assertEquals(
            listOf("new_cat", "food", "cafe", AnalyticsViewModel.UNCATEGORIZED_ID),
            movers.map { it.categoryId },
        )
        assertNull(movers[0].diffPercent)
        assertEquals(75, movers[1].diffPercent)
        assertEquals(-56, movers[2].diffPercent)
    }
}
