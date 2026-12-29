package com.example.financetracker.feature.analytics.presentation.dynamics

import com.example.financetracker.core.model.Money
import com.example.financetracker.feature.analytics.domain.DynamicsComparisonInsight
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AnalyticsDynamicsUiMapperTest {

    private val today = LocalDate.of(2026, 12, 25)

    private fun comparisonFor(
        currentStart: LocalDate,
        currentEnd: LocalDate,
        prevStart: LocalDate,
        prevEnd: LocalDate,
        kind: InsightScopeKind,
    ) = DynamicsComparisonInsight(
        currentStart = currentStart,
        currentEnd = currentEnd,
        prevStart = prevStart,
        prevEnd = prevEnd,
        scopeKind = kind,
        currentIncome = Money.ZERO,
        previousIncome = Money.ZERO,
        incomeDiff = Money.ZERO,
        incomeDiffPercent = null,
        currentExpense = Money.ZERO,
        previousExpense = Money.ZERO,
        expenseDiff = Money.ZERO,
        expenseDiffPercent = null,
        currentNet = Money.ZERO,
        previousNet = Money.ZERO,
        netDiff = Money.ZERO,
    )

    @Test
    fun formatDativeComparisonLabel_allTwelveMonthsCorrectlyDeclined() {
        val expected = listOf(
            "к январю",
            "к февралю",
            "к марту",
            "к апрелю",
            "к маю",
            "к июню",
            "к июлю",
            "к августу",
            "к сентябрю",
            "к октябрю",
            "к ноябрю",
            "к декабрю",
        )
        for (prevMonth in 1..12) {
            val prevStart = LocalDate.of(2026, prevMonth, 1)
            val prevEnd = prevStart.withDayOfMonth(prevStart.lengthOfMonth())
            val curStart = prevStart.plusMonths(1)
            val curEnd = curStart.withDayOfMonth(curStart.lengthOfMonth())
            val label = formatDativeComparisonLabel(
                comparisonFor(curStart, curEnd, prevStart, prevEnd, InsightScopeKind.MONTH),
                today,
            )
            val expectedLabel = if (curStart.year != prevStart.year) {
                "${expected[prevMonth - 1]} ${prevStart.year}"
            } else {
                expected[prevMonth - 1]
            }
            assertEquals(expectedLabel, label)
        }
    }

    @Test
    fun formatDativeComparisonLabel_yearWeekDay() {
        assertEquals(
            "к 2025 году",
            formatDativeComparisonLabel(
                comparisonFor(
                    LocalDate.of(2026, 1, 1),
                    LocalDate.of(2026, 12, 31),
                    LocalDate.of(2025, 1, 1),
                    LocalDate.of(2025, 12, 31),
                    InsightScopeKind.YEAR,
                ),
                today,
            ),
        )
        assertEquals(
            "к прошлой неделе",
            formatDativeComparisonLabel(
                comparisonFor(
                    LocalDate.of(2026, 12, 21),
                    LocalDate.of(2026, 12, 27),
                    LocalDate.of(2026, 12, 14),
                    LocalDate.of(2026, 12, 20),
                    InsightScopeKind.WEEK,
                ),
                today,
            ),
        )
        assertEquals(
            "к 24 декабря",
            formatDativeComparisonLabel(
                comparisonFor(
                    today,
                    today,
                    today.minusDays(1),
                    today.minusDays(1),
                    InsightScopeKind.DAY,
                ),
                today,
            ),
        )
    }

    @Test
    fun formatSignedAxisLabel_usesTypographicMinus() {
        assertEquals("0", formatSignedAxisLabel(Money.ZERO, "тыс.", "млн"))
        assertEquals("50 тыс.", formatSignedAxisLabel(Money.ofMajor(50_000), "тыс.", "млн"))
        assertEquals("−50 тыс.", formatSignedAxisLabel(Money.ofMajor(-50_000), "тыс.", "млн"))
        assertEquals("−1,5 млн", formatSignedAxisLabel(Money.ofMajor(-1_500_000), "тыс.", "млн"))
    }

    @Test
    fun formatInPeriodPhrase_andShortScopeLabel() {
        assertEquals(
            "за декабрь",
            formatInPeriodPhrase(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 25),
                InsightScopeKind.MONTH,
                today,
            ),
        )
        assertEquals(
            "за декабрь 2025",
            formatInPeriodPhrase(
                LocalDate.of(2025, 12, 1),
                LocalDate.of(2025, 12, 31),
                InsightScopeKind.MONTH,
                today,
            ),
        )
        assertEquals(
            "за 2025 год",
            formatInPeriodPhrase(
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31),
                InsightScopeKind.YEAR,
                today,
            ),
        )
        assertEquals(
            "Декабрь",
            formatShortScopeLabel(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 25), InsightScopeKind.MONTH),
        )
        assertEquals("−12%", formatSignedPercent(-12))
        assertEquals("+23%", formatSignedPercent(23))
        assertEquals("0%", formatSignedPercent(0))
    }
}
