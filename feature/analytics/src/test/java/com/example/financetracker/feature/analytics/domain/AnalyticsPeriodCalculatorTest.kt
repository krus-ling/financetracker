package com.example.financetracker.feature.analytics.domain

import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Юнит-тесты калькулятора временных интервалов [AnalyticsPeriodCalculator].
 *
 * Проверяют точность границ полуинтервала `[startMillis, endMillis)`, обработку високосных годов,
 * нормализацию произвольных дат и ограничения навигации в будущее.
 */
class AnalyticsPeriodCalculatorTest {

    private val utcZone = ZoneOffset.UTC

    /**
     * Проверяет расчёт недели: для воскресенья возвращается диапазон с понедельника по воскресенье,
     * а `endMillis` соответствует полуночи следующего понедельника (полуинтервал `[start, end)`).
     */
    @Test
    fun rangeFor_week_returnsMondayToSundayAndExclusiveEndMillis() {
        val sunday = LocalDate.of(2026, 5, 24)

        val range = AnalyticsPeriodCalculator.rangeFor(
            type = AnalyticsPeriodType.WEEK,
            anchorDate = sunday,
            zoneId = utcZone,
        )

        assertEquals(LocalDate.of(2026, 5, 18), range.startDate)
        assertEquals(LocalDate.of(2026, 5, 24), range.endDate)
        assertEquals(
            LocalDate.of(2026, 5, 18).atStartOfDay(utcZone).toInstant().toEpochMilli(),
            range.startMillis,
        )
        assertEquals(
            LocalDate.of(2026, 5, 25).atStartOfDay(utcZone).toInstant().toEpochMilli(),
            range.endMillis,
        )
    }

    /**
     * Проверяет точные границы для [AnalyticsPeriodType.MONTH] (включая високосный и обычный февраль)
     * и [AnalyticsPeriodType.YEAR].
     */
    @Test
    fun rangeFor_monthAndYear_returnExactBoundaries() {
        val leapFeb = AnalyticsPeriodCalculator.rangeFor(
            type = AnalyticsPeriodType.MONTH,
            anchorDate = LocalDate.of(2024, 2, 15),
            zoneId = utcZone,
        )
        val regularFeb = AnalyticsPeriodCalculator.rangeFor(
            type = AnalyticsPeriodType.MONTH,
            anchorDate = LocalDate.of(2026, 2, 10),
            zoneId = utcZone,
        )
        val year = AnalyticsPeriodCalculator.rangeFor(
            type = AnalyticsPeriodType.YEAR,
            anchorDate = LocalDate.of(2026, 5, 15),
            zoneId = utcZone,
        )

        assertEquals(LocalDate.of(2024, 2, 1), leapFeb.startDate)
        assertEquals(LocalDate.of(2024, 2, 29), leapFeb.endDate)
        assertEquals(LocalDate.of(2026, 2, 1), regularFeb.startDate)
        assertEquals(LocalDate.of(2026, 2, 28), regularFeb.endDate)
        assertEquals(LocalDate.of(2026, 1, 1), year.startDate)
        assertEquals(LocalDate.of(2026, 12, 31), year.endDate)
    }

    /**
     * Проверяет режим [AnalyticsPeriodType.CUSTOM]: перевёрнутые даты упорядочиваются по возрастанию,
     * а при отсутствии пользовательских границ выполняется откат к месяцу опорной даты.
     */
    @Test
    fun rangeFor_custom_normalizesInvertedDatesAndFallsBackToMonthWhenNull() {
        val anchor = LocalDate.of(2026, 5, 15)

        val normalized = AnalyticsPeriodCalculator.rangeFor(
            type = AnalyticsPeriodType.CUSTOM,
            anchorDate = anchor,
            customStart = LocalDate.of(2026, 5, 20),
            customEnd = LocalDate.of(2026, 5, 10),
            zoneId = utcZone,
        )
        val fallback = AnalyticsPeriodCalculator.rangeFor(
            type = AnalyticsPeriodType.CUSTOM,
            anchorDate = anchor,
            customStart = null,
            customEnd = null,
            zoneId = utcZone,
        )

        assertEquals(LocalDate.of(2026, 5, 10), normalized.startDate)
        assertEquals(LocalDate.of(2026, 5, 20), normalized.endDate)
        assertEquals(LocalDate.of(2026, 5, 1), fallback.startDate)
        assertEquals(LocalDate.of(2026, 5, 31), fallback.endDate)
    }

    /**
     * Проверяет разрешение перехода вперёд: навигация разрешена только если конец периода
     * находится строго до сегодняшнего дня.
     */
    @Test
    fun canNavigateForward_blocksCurrentAndFuturePeriodsAndAllowsPast() {
        val today = LocalDate.of(2026, 5, 15)

        assertTrue(AnalyticsPeriodCalculator.canNavigateForward(LocalDate.of(2026, 5, 14), today))
        assertFalse(AnalyticsPeriodCalculator.canNavigateForward(LocalDate.of(2026, 5, 15), today))
        assertFalse(AnalyticsPeriodCalculator.canNavigateForward(LocalDate.of(2026, 5, 31), today))
    }

    /**
     * Проверяет сдвиг месяца через границу года (январь -> декабрь прошлого года), сдвиг года
     * и блокировку перехода вперёд из текущего периода.
     */
    @Test
    fun shift_monthAndYear_crossesYearBoundaryAndBlocksForwardIntoFuture() {
        val today = LocalDate.of(2026, 5, 15)

        val prevMonth = AnalyticsPeriodCalculator.shift(
            type = AnalyticsPeriodType.MONTH,
            currentStart = LocalDate.of(2026, 1, 1),
            currentEnd = LocalDate.of(2026, 1, 31),
            direction = -1,
            today = today,
        )
        val prevYear = AnalyticsPeriodCalculator.shift(
            type = AnalyticsPeriodType.YEAR,
            currentStart = LocalDate.of(2026, 1, 1),
            currentEnd = LocalDate.of(2026, 12, 31),
            direction = -1,
            today = today,
        )
        val blockedForward = AnalyticsPeriodCalculator.shift(
            type = AnalyticsPeriodType.MONTH,
            currentStart = LocalDate.of(2026, 5, 1),
            currentEnd = LocalDate.of(2026, 5, 31),
            direction = 1,
            today = today,
        )

        assertEquals(LocalDate.of(2025, 12, 1) to LocalDate.of(2025, 12, 31), prevMonth)
        assertEquals(LocalDate.of(2025, 1, 1) to LocalDate.of(2025, 12, 31), prevYear)
        assertEquals(LocalDate.of(2026, 5, 1) to LocalDate.of(2026, 5, 31), blockedForward)
    }

    /**
     * Проверяет сдвиг однодневного пользовательского диапазона ровно на 1 день назад и вперёд
     * без перескакивания через сутки.
     */
    @Test
    fun shift_customSingleDay_movesByOneDayWithoutSkipping() {
        val today = LocalDate.of(2026, 5, 15)
        val singleDay = LocalDate.of(2026, 5, 10)

        val backward = AnalyticsPeriodCalculator.shift(
            type = AnalyticsPeriodType.CUSTOM,
            currentStart = singleDay,
            currentEnd = singleDay,
            direction = -1,
            today = today,
        )
        val forward = AnalyticsPeriodCalculator.shift(
            type = AnalyticsPeriodType.CUSTOM,
            currentStart = singleDay,
            currentEnd = singleDay,
            direction = 1,
            today = today,
        )

        assertEquals(LocalDate.of(2026, 5, 9) to LocalDate.of(2026, 5, 9), backward)
        assertEquals(LocalDate.of(2026, 5, 11) to LocalDate.of(2026, 5, 11), forward)
    }

    /**
     * Проверяет сдвиг произвольного интервала вперёд рядом с сегодняшней датой:
     * правая граница прижимается к `today`, а длина интервала сохраняется.
     */
    @Test
    fun shift_customForward_clampsToTodayPreservingLength() {
        val today = LocalDate.of(2026, 5, 15)

        val shifted = AnalyticsPeriodCalculator.shift(
            type = AnalyticsPeriodType.CUSTOM,
            currentStart = LocalDate.of(2026, 5, 9),
            currentEnd = LocalDate.of(2026, 5, 13),
            direction = 1,
            today = today,
        )

        assertEquals(LocalDate.of(2026, 5, 11) to LocalDate.of(2026, 5, 15), shifted)
    }
}
