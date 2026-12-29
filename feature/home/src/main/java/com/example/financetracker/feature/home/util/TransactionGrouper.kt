package com.example.financetracker.feature.home.util

import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionDayGroup
import com.example.financetracker.core.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RU_LOCALE = Locale.forLanguageTag("ru")
private val DATE_FORMATTED_SAME_YEAR = DateTimeFormatter.ofPattern("d MMMM, EEEE", RU_LOCALE)
private val DATE_FORMATTED_WITH_YEAR = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", RU_LOCALE)

fun groupTransactionByDay(
    transactions: List<Transaction>,
    zoneId: ZoneId = ZoneId.systemDefault(),
    ascending: Boolean = false,
): List<TransactionDayGroup> {
    if (transactions.isEmpty()) return emptyList()

    val today = LocalDate.now(zoneId)

    // Группируем транзакции по календарному дню через LocalDate
    val groupedByDay = transactions.groupBy { transaction ->
        Instant.ofEpochMilli(transaction.dateTime).atZone(zoneId).toLocalDate()
    }

    // Сортируем дни от новых к старым и формируем группы
    return if (ascending) {
            groupedByDay.entries.sortedBy { it.key }
        } else {
            groupedByDay.entries.sortedByDescending { it.key }
        }
        .map { (date, dayTransactions) ->
            var incomeTotal = Money.ZERO
            var expenseTotal = Money.ZERO

            // Считаем суммы в один проход без создания промежуточных списков
            for ((_, amount, type) in dayTransactions) {
                when (type) {
                    TransactionType.INCOME -> incomeTotal += amount
                    TransactionType.EXPENSE -> expenseTotal += amount
                    TransactionType.TRANSFER -> {} // Переводы не меняю общий баланс
                }
            }

            TransactionDayGroup(
                dateTitle = formatDayTitle(date, today),
                dailyTotal = incomeTotal - expenseTotal,
                // Сортируем операции внутри дня от самых новых к более старым если нет фильтров
                transactions = if (ascending) {
                    dayTransactions.sortedBy { it.dateTime }
                } else {
                    dayTransactions.sortedByDescending { it.dateTime }
                }
            )
        }
}

private fun formatDayTitle(date: LocalDate, today: LocalDate): String {
    return when {
        date.isEqual(today) -> "Сегодня"
        date.isEqual(today.minusDays(1)) -> "Вчера"
        date.year == today.year -> date.format(DATE_FORMATTED_SAME_YEAR)
        else -> date.format(DATE_FORMATTED_WITH_YEAR)
    }
}