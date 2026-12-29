package com.example.financetracker.feature.home.domain.history

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.feature.home.util.groupTransactionByDay
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** Фильтрует историю операций, сортирует результат и рассчитывает сводку. */
object TransactionHistoryFilterEngine {

    private val NUMERIC_QUERY_REGEX = Regex("""^\d+([.,]\d{1,2})?$""")

    /**
     * Распознаёт положительную числовую сумму в строке поиска (например, `500`, `1 500`, `250,50`).
     * Для текстовых запросов, нуля, отрицательных чисел и некорректного формата возвращает `null`.
     */
    fun parseNumericSearchQuery(query: String): Money? {
        val compact = query.trim().filterNot { it.isWhitespace() }
        if (!NUMERIC_QUERY_REGEX.matches(compact)) return null
        return Money.parseOrNull(compact.replace(',', '.'))?.takeIf { it.isPositive }
    }

    /**
     * Применяет фильтр к переданным операциям. Для переводов учитывает оба счёта,
     * а при поиске использует сохранённое имя счёта, если его нет в [accountsMap].
     *
     * @param transactions Операции, доступные для поиска.
     * @param filter Условия фильтрации и порядок выдачи.
     * @param categoriesMap Категории по идентификатору для поиска по названиям.
     * @param accountsMap Счета по идентификатору для поиска по названиям.
     * @param zoneId Часовой пояс для границ периода и группировки по дням.
     * @param today Дата расчёта периода, общая с запросом операций.
     * @return Отсортированные операции, группы при сортировке по дате и сводка.
     * Переводы учитываются только в количестве операций сводки.
     */
    fun apply(
        transactions: List<Transaction>,
        filter: TransactionHistoryFilter,
        categoriesMap: Map<String, Category>,
        accountsMap: Map<String, Account>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId),
    ): FilteredHistoryResult {
        val normalizedQuery = normalizeText(filter.query)
        val (startInclusive, endExclusive) = filter.period.toTimeRange(
            today = today,
            zoneId = zoneId,
        )

        val filtered = transactions.filter { tx ->
            val matchesType = filter.type == null || tx.type == filter.type
            val matchesAccount = filter.accountIds.isEmpty() ||
                    tx.accountId in filter.accountIds ||
                    tx.targetAccountId?.let { it in filter.accountIds } == true
            val matchesCategory = filter.categoryIds.isEmpty() ||
                    tx.categoryId in filter.categoryIds
            val matchesMinAmount = filter.minAmount?.let { tx.amount >= it } ?: true
            val matchesMaxAmount = filter.maxAmount?.let { tx.amount <= it } ?: true
            val matchesPeriod = tx.dateTime in startInclusive..<endExclusive

            matchesPeriod && matchesType && matchesAccount && matchesCategory && matchesMinAmount &&
                    matchesMaxAmount && (normalizedQuery.isEmpty() ||
                    matchesQuery(tx, normalizedQuery, categoriesMap, accountsMap))
        }

        val sorted = when (filter.sortOrder) {
            HistorySortOrder.NEWEST -> filtered.sortedByDescending { it.dateTime }
            HistorySortOrder.OLDEST -> filtered.sortedBy { it.dateTime }
            HistorySortOrder.AMOUNT_DESC -> filtered.sortedWith(
                compareByDescending<Transaction> { it.amount.minorUnits }
                    .thenByDescending { it.dateTime }
            )
            HistorySortOrder.AMOUNT_ASC -> filtered.sortedWith(
                compareBy<Transaction> { it.amount.minorUnits }
                    .thenByDescending { it.dateTime }
            )
        }

        var totalExpense = Money.ZERO
        var totalIncome = Money.ZERO
        for (tx in sorted) {
            when (tx.type) {
                TransactionType.EXPENSE -> totalExpense += tx.amount
                TransactionType.INCOME -> totalIncome += tx.amount
                TransactionType.TRANSFER -> Unit
            }
        }

        val groupedDays = if (filter.sortOrder.isDateSorted) {
            groupTransactionByDay(
                sorted,
                zoneId = zoneId,
                ascending = filter.sortOrder == HistorySortOrder.OLDEST,
                presorted = true,
            )
        } else {
            emptyList()
        }

        return FilteredHistoryResult(
            transactions = sorted,
            groupedDays = groupedDays,
            summary = FilteredHistorySummary(
                totalCount = sorted.size,
                totalExpense = totalExpense,
                totalIncome = totalIncome,
            ),
        )
    }

    private fun normalizeText(text: String): String =
        text.trim().lowercase(Locale.ROOT).replace('ё', 'е')

    private fun matchesQuery(
        tx: Transaction,
        query: String,
        categoriesMap: Map<String, Category>,
        accountsMap: Map<String, Account>,
    ): Boolean {
        val sourceName = tx.accountId?.let { accountsMap[it]?.name }
            ?: tx.accountNameSnapshot
        val targetName = tx.targetAccountId?.let { accountsMap[it]?.name }
            ?: tx.targetAccountNameSnapshot

        val categoryName = categoriesMap[tx.categoryId]?.name ?: tx.categoryNameSnapshot
        val fields = listOf(tx.note, categoryName, sourceName, targetName)
        if (fields.any { it != null && normalizeText(it).contains(query) }) return true

        val compactAmount = AmountFormatter.format(tx.amount).filterNot { it.isWhitespace() }
        val compactQuery = query.filterNot { it.isWhitespace() }.replace('.', ',')
        return compactAmount.contains(compactQuery)
    }
}