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
    presorted: Boolean = false,
): List<TransactionDayGroup> {
    if (transactions.isEmpty()) return emptyList()

    val today = LocalDate.now(zoneId)

    // Группируем транзакции по календарному дню через LocalDate (groupBy сохраняет порядок в LinkedHashMap)
    val groupedByDay = transactions.groupBy { transaction ->
        Instant.ofEpochMilli(transaction.dateTime).atZone(zoneId).toLocalDate()
    }

    // Если вход уже отсортирован по dateTime (Room / FilterEngine), пропускаем обе повторные сортировки
    val dayEntries = when {
        presorted -> groupedByDay.entries
        ascending -> groupedByDay.entries.sortedBy { it.key }
        else -> groupedByDay.entries.sortedByDescending { it.key }
    }

    return dayEntries.map { (date, dayTransactions) ->
        var incomeTotal = Money.ZERO
        var expenseTotal = Money.ZERO

        // Считаем суммы в один проход без создания промежуточных списков
        for ((_, amount, type) in dayTransactions) {
            when (type) {
                TransactionType.INCOME -> incomeTotal += amount
                TransactionType.EXPENSE -> expenseTotal += amount
                TransactionType.TRANSFER -> {} // Переводы не меняют общий баланс
            }
        }

        val orderedTransactions = when {
            presorted -> dayTransactions
            ascending -> dayTransactions.sortedBy { it.dateTime }
            else -> dayTransactions.sortedByDescending { it.dateTime }
        }

        TransactionDayGroup(
            dateTitle = formatDayTitle(date, today),
            dailyTotal = incomeTotal - expenseTotal,
            transactions = orderedTransactions,
        )
    }
}

/**
 * Доклеивает новую страницу групп [appended] в конец [existing] за O(appended.size),
 * объединяя граничный день при совпадении заголовка.
 */
fun mergeTransactionDayGroups(
    existing: List<TransactionDayGroup>,
    appended: List<TransactionDayGroup>,
): List<TransactionDayGroup> {
    if (existing.isEmpty()) return appended
    if (appended.isEmpty()) return existing

    val lastExisting = existing.last()
    val firstAppended = appended.first()
    if (lastExisting.dateTitle != firstAppended.dateTitle) {
        return existing + appended
    }

    val mergedBoundary = TransactionDayGroup(
        dateTitle = lastExisting.dateTitle,
        dailyTotal = lastExisting.dailyTotal + firstAppended.dailyTotal,
        transactions = lastExisting.transactions + firstAppended.transactions,
    )
    return buildList(existing.size + appended.size - 1) {
        addAll(existing.subList(0, existing.lastIndex))
        add(mergedBoundary)
        addAll(appended.subList(1, appended.size))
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