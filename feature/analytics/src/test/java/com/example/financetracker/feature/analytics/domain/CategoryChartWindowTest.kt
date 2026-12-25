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
import java.time.LocalDate
import java.time.ZoneOffset

/** Проверяет начальный масштаб, границы окна, ось Y и привязку масштабирования к дате. */
class CategoryChartWindowTest {

    /** Фиксированные периоды выбирают масштаб независимо от длины диапазона. */
    @Test
    fun defaultScaleForPeriod_usesPresetScales() {
        val date = LocalDate.of(2026, 1, 21)
        val expected = mapOf(
            AnalyticsPeriodType.WEEK to CategoryChartScale.DAYS,
            AnalyticsPeriodType.MONTH to CategoryChartScale.MONTHS,
            AnalyticsPeriodType.YEAR to CategoryChartScale.MONTHS,
        )

        for ((period, scale) in expected) {
            assertEquals(scale, CategoryChartEngine.defaultScaleForPeriod(period, date, date))
        }
    }

    /** Пороги произвольного периода учитывают обе даты диапазона. */
    @Test
    fun defaultScaleForPeriod_countsCustomDaysInclusively() {
        val start = LocalDate.of(2024, 1, 1)
        val expected = mapOf(
            14L to CategoryChartScale.DAYS,
            15L to CategoryChartScale.WEEKS,
            60L to CategoryChartScale.WEEKS,
            61L to CategoryChartScale.MONTHS,
            730L to CategoryChartScale.MONTHS,
            731L to CategoryChartScale.YEARS,
        )

        for ((days, scale) in expected) {
            assertEquals(
                scale,
                CategoryChartEngine.defaultScaleForPeriod(AnalyticsPeriodType.CUSTOM, start, start.plusDays(days - 1)),
            )
        }
    }

    /** Ось сохраняет запас в копейках и учитывает лимит только при видимой линии. */
    @Test
    fun niceAxisTop_preservesHeadroomAndWholeRubleGrid() {
        val visible = Money(9_650)
        val limit = Money.ofMajor(100)
        assertEquals(Money.ofMajor(120),CategoryChartEngine.niceAxisTop(visible, null,
            showLimitLine = false,
            isIncome = false
        ))
        assertEquals(Money.ofMajor(4), CategoryChartEngine.niceAxisTop(Money(1), limit,
            showLimitLine = false,
            isIncome = false
        ))

        val withLimit = CategoryChartEngine.niceAxisTop(Money(1), limit,
            showLimitLine = true,
            isIncome = false
        )
        assertEquals(Money.ofMajor(120), withLimit)
        assertEquals(0L, withLimit.minorUnits % 400)
    }

    /** Пустые ряды имеют свой стартовый потолок, предельная сумма сохраняет шаг сетки. */
    @Test
    fun niceAxisTop_defaultsForEmptyDataAndStaysPositiveNearLongMax() {
        assertEquals(Money.ofMajor(2_000), CategoryChartEngine.niceAxisTop(Money.ZERO, null, false, false))
        assertEquals(Money.ofMajor(160_000), CategoryChartEngine.niceAxisTop(Money.ZERO, null, false, true))

        val largest = CategoryChartEngine.niceAxisTop(Money(Long.MAX_VALUE), null, false, false)
        assertEquals(Long.MAX_VALUE / 400 * 400, largest.minorUnits)
    }

    /** Суммы в буфере сохраняются для прокрутки, потолок строится по видимым столбцам. */
    @Test
    fun buildChartWindow_preservesBufferAndScalesUsingOnlyVisibleBuckets() {
        val end = LocalDate.of(2026, 1, 15)
        val earliest = LocalDate.of(2026, 1, 1)
        val latest = LocalDate.of(2026, 1, 24)
        val scale = CategoryChartScale.DAYS
        val history = listOf(
            transaction(end.minusDays(7), 99_000),
            transaction(end, 100),
            transaction(end, 7),
            transaction(end.plusDays(1), 88_000),
            transaction(end, 5_000).copy(isDeleted = true),
            transaction(end, 4_000, TransactionType.INCOME),
        )

        val window = chart(history, scale, end, earliest, latest)

        assertEquals(end.minusDays(6).toEpochDay(), window.windowStartKey)
        assertEquals(end.toEpochDay(), window.windowEndKey)
        assertEquals(scale.visibleCount, window.buckets.count { it.key < window.windowStartKey })
        assertEquals(scale.visibleCount, window.buckets.count { it.key > window.windowEndKey })
        assertEquals(earliest.plusDays(1), window.buckets.first().startDate)
        assertEquals(end.plusDays(7), window.buckets.last().endDate)
        val visible = window.buckets.filter { it.isInVisibleWindow }
        assertEquals(7, visible.size)
        assertEquals(Money.ZERO, visible.first().amount)
        assertEquals(Money.ofMajor(107), visible.last().amount)
        assertTrue(window.buckets.any { !it.isInVisibleWindow && it.amount == Money.ofMajor(99_000) })
        assertEquals(Money.ofMajor(120), window.yAxisTop)
        assertTrue(window.canPanPrev)
        assertTrue(window.canPanNext)
    }

    /** При короткой истории видимое окно каждого масштаба заполняется слева нулевыми столбцами. */
    @Test
    fun buildChartWindow_shortHistoryFillsVisibleWindowAtEveryScale() {
        val first = LocalDate.of(2026, 1, 20)
        val last = first.plusDays(1)
        for (scale in CategoryChartScale.entries) {
            val window = chart(listOf(transaction(last, 50)), scale, first, first, last)
            val endKey = key(last, scale)
            val expectedKeys = (endKey - scale.visibleCount + 1)..endKey

            assertEquals(expectedKeys.toList(), window.buckets.map { it.key })
            assertTrue(window.buckets.all { it.isInVisibleWindow })
            assertTrue(window.buckets.dropLast(1).all { it.amount == Money.ZERO })
            assertEquals(Money.ofMajor(50), window.buckets.last().amount)
            assertFalse(window.canPanPrev)
            assertFalse(window.canPanNext)
        }
    }

    /** Лимит применим только к месячным расходам. Равенство лимиту не считается превышением. */
    @Test
    fun buildChartWindow_limitOnlyAppliesToMonthlyExpenses() {
        val start = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2026, 2, 20)
        val limit = Money.ofMajor(100)
        val outgoings = listOf(transaction(start, 100), transaction(end, 101))
        val incomes = listOf(transaction(end, 101, TransactionType.INCOME))

        for (scale in CategoryChartScale.entries) {
            val expense = chart(outgoings, scale, end, start, end, limit = limit)
            val income = chart(incomes, scale, end, start, end, isIncome = true, limit = limit)
            val monthly = scale == CategoryChartScale.MONTHS
            assertEquals(monthly, expense.showLimitLine)
            assertEquals(if (monthly) listOf(Money.ofMajor(101)) else emptyList(),
                expense.buckets.filter { it.isOverLimit }.map { it.amount })
            assertFalse(income.showLimitLine)
            assertTrue(income.buckets.none { it.isOverLimit })
        }

        for (disabledLimit in listOf(null, Money.ZERO, Money.ofMajor(-100))) {
            val window = chart(outgoings, CategoryChartScale.MONTHS, end, start, end, limit = disabledLimit)
            assertFalse(window.showLimitLine)
            assertTrue(window.buckets.none { it.isOverLimit })
        }
    }

    /** Часовой пояс определяет месяц операции, незавершённый месяц заканчивается датой периода. */
    @Test
    fun buildChartWindow_usesLocalDatesAndExcludesAmountsAfterPeriodEnd() {
        val start = LocalDate.of(2026, 2, 1)
        val end = start.plusDays(9)
        val zone = ZoneOffset.ofHours(3)
        val atLocalMidnight = transaction(start, 500).copy(
            dateTime = start.atStartOfDay(zone).toInstant().toEpochMilli(),
        )
        val future = transaction(end.plusDays(1), 5_000)

        val window = chart(
            listOf(atLocalMidnight, future),
            CategoryChartScale.MONTHS, end, start, end, zoneId = zone,
        )

        val february = window.buckets.single { it.startDate == start }
        assertEquals(end, february.endDate)
        assertEquals(Money.ofMajor(500), february.amount)
        assertTrue(window.buckets.filter { it.startDate < start }.all { it.amount == Money.ZERO })
    }

    /** Фокус месяца в масштабе дней указывает на последний день этого месяца. */
    @Test
    fun zoomAnchored_preservesFocusedBucketAndPlacesItAtEquivalentPosition() {
        val earliest = LocalDate.of(2025, 1, 1)
        val end = LocalDate.of(2025, 12, 21)
        val focus = LocalDate.of(2025, 11, 12)
        val result = CategoryChartEngine.zoomAnchored(
            currentScale = CategoryChartScale.MONTHS,
            targetScale = CategoryChartScale.DAYS,
            currentEndKey = key(end, CategoryChartScale.MONTHS),
            earliestDate = earliest,
            periodEnd = end,
            focusedBucketKey = key(focus, CategoryChartScale.MONTHS),
        )

        assertEquals(CategoryChartScale.DAYS, result.scale)
        assertEquals(LocalDate.of(2025, 11, 30).toEpochDay(), result.focusKey)
        assertEquals(LocalDate.of(2025, 12, 1).toEpochDay(), result.endKey)
        assertNull(result.returnAnchor)
    }

    /** Положение щипка внутри месяца сохраняет день внутри его календарного интервала. */
    @Test
    fun zoomAnchored_interpolatesWithinTheSourceBucketAndKeepsFocusEmpty() {
        val end = LocalDate.of(2025, 12, 21)
        val result = CategoryChartEngine.zoomAnchored(
            currentScale = CategoryChartScale.MONTHS,
            targetScale = CategoryChartScale.DAYS,
            currentEndKey = key(end, CategoryChartScale.MONTHS),
            earliestDate = LocalDate.of(2025, 1, 1),
            periodEnd = end,
            anchorFraction = 3.5f / 6f,
        )

        val anchorDay = LocalDate.of(2025, 10, 16)
        // В семидневном окне якорь попадает в пятый столбец, справа остаются два дня.
        assertEquals(anchorDay.plusDays(2).toEpochDay(), result.endKey)
        assertNull(result.focusKey)
    }

    /** Обратный щипок возвращает исходный правый ключ и исходный фокус. */
    @Test
    fun zoomAnchored_reversePinchRestoresExactWindow() {
        val earliest = LocalDate.of(2025, 1, 1)
        val latest = LocalDate.of(2025, 12, 21)
        val endKey = LocalDate.of(2025, 11, 18).toEpochDay()
        val focusKey = endKey - 2
        val zoomed = CategoryChartEngine.zoomAnchored(
            currentScale = CategoryChartScale.DAYS,
            targetScale = CategoryChartScale.MONTHS,
            currentEndKey = endKey,
            earliestDate = earliest,
            periodEnd = latest,
            focusedBucketKey = focusKey,
            anchorFraction = 0.25f,
        )

        assertEquals(
            ZoomReturnAnchor(CategoryChartScale.DAYS, CategoryChartScale.MONTHS, endKey, focusKey),
            zoomed.returnAnchor,
        )
        val restored = CategoryChartEngine.zoomAnchored(
            currentScale = zoomed.scale,
            targetScale = CategoryChartScale.DAYS,
            currentEndKey = zoomed.endKey,
            earliestDate = earliest,
            periodEnd = latest,
            focusedBucketKey = zoomed.focusKey,
            anchorFraction = 0.8f,
            previousAnchor = zoomed.returnAnchor,
        )

        assertEquals(ZoomResult(CategoryChartScale.DAYS, endKey, focusKey, null), restored)
    }

    /** Крайние позиции щипка дают допустимый правый ключ даже на короткой истории. */
    @Test
    fun zoomAnchored_clampsToNewestKeyWhenHistoryIsShort() {
        val end = LocalDate.of(2026, 1, 21)
        val result = CategoryChartEngine.zoomAnchored(
            currentScale = CategoryChartScale.MONTHS,
            targetScale = CategoryChartScale.DAYS,
            currentEndKey = key(end, CategoryChartScale.MONTHS),
            earliestDate = end.minusDays(1),
            periodEnd = end,
            anchorFraction = 1f,
        )

        assertEquals(end.toEpochDay(), result.endKey)
    }

    /** Переключение вкладки масштаба из месяцев или лет в дни сохраняет последний день периода. */
    @Test
    fun zoomAnchored_scaleTabSwitchFromMonthsOrYearsEndsOnPeriodEnd() {
        val earliest = LocalDate.of(2024, 1, 1)
        val end = LocalDate.of(2026, 12, 25)

        val fromMonths = CategoryChartEngine.zoomAnchored(
            currentScale = CategoryChartScale.MONTHS,
            targetScale = CategoryChartScale.DAYS,
            currentEndKey = key(end, CategoryChartScale.MONTHS),
            earliestDate = earliest,
            periodEnd = end,
        )
        assertEquals(CategoryChartScale.DAYS, fromMonths.scale)
        assertEquals(end.toEpochDay(), fromMonths.endKey)
        assertNull(fromMonths.focusKey)
        assertNull(fromMonths.returnAnchor)

        val fromYears = CategoryChartEngine.zoomAnchored(
            currentScale = CategoryChartScale.YEARS,
            targetScale = CategoryChartScale.DAYS,
            currentEndKey = key(end, CategoryChartScale.YEARS),
            earliestDate = earliest,
            periodEnd = end,
        )
        assertEquals(CategoryChartScale.DAYS, fromYears.scale)
        assertEquals(end.toEpochDay(), fromYears.endKey)
        assertNull(fromYears.focusKey)
        assertNull(fromYears.returnAnchor)
    }

    /** Переключение вкладки в дни на пролистанном окне месяцев завершается последним днём правого месяца. */
    @Test
    fun zoomAnchored_scaleTabSwitchFromPastMonthEndsOnLastDayOfMonth() {
        val earliest = LocalDate.of(2024, 1, 1)
        val periodEnd = LocalDate.of(2026, 12, 25)
        val august = LocalDate.of(2026, 8, 1)

        val result = CategoryChartEngine.zoomAnchored(
            currentScale = CategoryChartScale.MONTHS,
            targetScale = CategoryChartScale.DAYS,
            currentEndKey = key(august, CategoryChartScale.MONTHS),
            earliestDate = earliest,
            periodEnd = periodEnd,
        )

        assertEquals(LocalDate.of(2026, 8, 31).toEpochDay(), result.endKey)
        assertNull(result.focusKey)
        assertNull(result.returnAnchor)
    }

    /** Собирает окно с параметрами тестового периода. */
    private fun chart(
        history: List<Transaction>,
        scale: CategoryChartScale,
        end: LocalDate,
        earliest: LocalDate,
        latest: LocalDate,
        isIncome: Boolean = false,
        limit: Money? = null,
        zoneId: ZoneOffset = ZoneOffset.UTC,
    ): ChartWindowData = CategoryChartEngine.buildChartWindow(
        categoryTransactions = history,
        scale = scale,
        requestedEndKey = key(end, scale),
        earliestDate = earliest,
        periodEnd = latest,
        zoneId = zoneId,
        isIncome = isIncome,
        limit = limit,
    )

    /** Сопоставляет дату с ключом указанного масштаба. */
    private fun key(date: LocalDate, scale: CategoryChartScale): Long =
        CategoryChartEngine.bucketKey(date, scale)

    /** Создаёт операцию на начало указанной даты в UTC. */
    private fun transaction(
        date: LocalDate,
        majorUnits: Long,
        type: TransactionType = TransactionType.EXPENSE,
    ): Transaction = Transaction(
        id = "$date-$majorUnits-$type",
        amount = Money.ofMajor(majorUnits),
        type = type,
        categoryId = "category",
        dateTime = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
}
