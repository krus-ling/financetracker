package com.example.financetracker.feature.home.util

import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TransactionGrouperTest {

    private val zone = ZoneOffset.UTC
    private val day1 = LocalDate.of(2026, 12, 20)
    private val day2 = LocalDate.of(2026, 12, 19)

    private fun tx(id: String, date: LocalDate, hour: Int, amountMajor: Long, type: TransactionType = TransactionType.EXPENSE) =
        Transaction(
            id = id,
            amount = Money.ofMajor(amountMajor),
            categoryId = "1",
            accountId = "1",
            type = type,
            dateTime = date.atTime(hour, 0).toInstant(zone).toEpochMilli(),
        )

    @Test
    fun groupTransactionByDay_presortedMatchesSortedOrder() {
        val sortedDesc = listOf(
            tx("1", day1, 18, 500),
            tx("2", day1, 12, 300),
            tx("3", day2, 20, 1000, TransactionType.INCOME),
        )
        val fromPresorted = groupTransactionByDay(sortedDesc, zoneId = zone, presorted = true)
        val fromRegular = groupTransactionByDay(sortedDesc.shuffled(), zoneId = zone, presorted = false)

        assertEquals(fromRegular, fromPresorted)
        assertEquals(Money.ofMajor(-800), fromPresorted[0].dailyTotal)
        assertEquals(Money.ofMajor(1000), fromPresorted[1].dailyTotal)
    }

    @Test
    fun mergeTransactionDayGroups_mergesBoundaryDayAndTotals() {
        val page1 = groupTransactionByDay(
            listOf(
                tx("1", day1, 18, 500),
                tx("2", day2, 20, 200),
            ),
            zoneId = zone,
            presorted = true,
        )
        val page2 = groupTransactionByDay(
            listOf(
                tx("3", day2, 10, 700, TransactionType.INCOME),
            ),
            zoneId = zone,
            presorted = true,
        )

        val merged = mergeTransactionDayGroups(page1, page2)

        assertEquals(2, merged.size)
        assertEquals(listOf("2", "3"), merged[1].transactions.map { it.id })
        assertEquals(Money.ofMajor(500), merged[1].dailyTotal)
    }
}
