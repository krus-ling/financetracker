package com.example.financetracker.feature.home.domain.history

import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Регрессионные тесты фильтрации и группировки истории операций. */
class TransactionHistoryFilterEngineTest {

    /**
     * Проверяет, что недельный фильтр оставляет недавнюю операцию и исключает старые и будущие.
     */
    @Test
    fun apply_weekPeriod_excludesOlderAndFutureTransactions() {
        val today = LocalDate.now(ZoneOffset.UTC)
        val old = transaction("old", today.minusDays(14).atStartOfDay().toInstant(ZoneOffset.UTC))
        val recent = transaction("recent", today.minusDays(3).atStartOfDay().toInstant(ZoneOffset.UTC))
        val future = transaction("future", today.plusDays(3).atStartOfDay().toInstant(ZoneOffset.UTC))

        val result = TransactionHistoryFilterEngine.apply(
            transactions = listOf(old, recent, future),
            filter = TransactionHistoryFilter(period = HistoryPeriodFilter.WEEK),
            categoriesMap = emptyMap(),
            accountsMap = emptyMap(),
            zoneId = ZoneOffset.UTC,
        )

        assertEquals(listOf(recent), result.transactions)
        assertEquals(FilteredHistorySummary(totalCount = 1, totalExpense = recent.amount), result.summary)
    }

    /**
     * Проверяет порядок дней и операций от старых к новым и учёт перевода только в общем количестве.
     */
    @Test
    fun apply_oldest_ordersDaysAndTransactionsAndKeepsTransfersInCount() {
        val expense = transaction("expense", Instant.parse("2026-03-10T09:00:00Z"))
        val income = transaction("income", Instant.parse("2026-03-10T16:00:00Z"), TransactionType.INCOME)
        val transfer = transaction("transfer", Instant.parse("2026-03-11T09:00:00Z"), TransactionType.TRANSFER)

        val result = TransactionHistoryFilterEngine.apply(
            transactions = listOf(transfer, income, expense),
            filter = TransactionHistoryFilter(sortOrder = HistorySortOrder.OLDEST),
            categoriesMap = emptyMap(),
            accountsMap = emptyMap(),
            zoneId = ZoneOffset.UTC,
        )

        assertEquals(listOf(expense, income, transfer), result.transactions)
        assertEquals(listOf(listOf(expense, income), listOf(transfer)), result.groupedDays.map { it.transactions })
        assertEquals(
            FilteredHistorySummary(totalCount = 3, totalExpense = expense.amount, totalIncome = income.amount),
            result.summary,
        )
    }

    /**
     * Проверяет пересечение фильтров по типу, счёту, категории и включительным границам суммы.
     * Для перевода совпадение по счёту-получателю тоже учитывается.
     */
    @Test
    fun apply_filtersByTypeAccountIncludingTransferTargetCategoryAndAmountRange() {
        val time = Instant.parse("2026-03-10T09:00:00Z")
        val min = Money.ofMajor(500)
        val max = Money.ofMajor(1_000)
        val lower = transaction("lower", time).copy(accountId = "selected", amount = min)
        val upper = lower.copy(id = "upper", amount = max, dateTime = lower.dateTime + 1_000)
        val transfer = lower.copy(
            id = "transfer",
            type = TransactionType.TRANSFER,
            categoryId = "",
            accountId = "other",
            targetAccountId = "selected",
        )
        val transactions = listOf(
            lower,
            upper,
            lower.copy(id = "income", type = TransactionType.INCOME),
            lower.copy(id = "other-account", accountId = "other"),
            lower.copy(id = "other-category", categoryId = "other"),
            lower.copy(id = "below", amount = Money(min.minorUnits - 1)),
            upper.copy(id = "above", amount = Money(max.minorUnits + 1)),
            transfer,
            transfer.copy(id = "other-transfer", targetAccountId = "another"),
        )
        val expenseFilter = TransactionHistoryFilter(
            type = TransactionType.EXPENSE,
            accountIds = setOf("selected"),
            categoryIds = setOf(lower.categoryId),
            minAmount = min,
            maxAmount = max,
        )

        val expenses = TransactionHistoryFilterEngine.apply(
            transactions, expenseFilter, emptyMap(), emptyMap(), ZoneOffset.UTC,
        )
        val transfers = TransactionHistoryFilterEngine.apply(
            transactions,
            expenseFilter.copy(type = TransactionType.TRANSFER, categoryIds = emptySet()),
            emptyMap(),
            emptyMap(),
            ZoneOffset.UTC,
        )

        assertEquals(listOf(upper, lower), expenses.transactions)
        assertEquals(listOf(transfer), transfers.transactions)
    }

    /**
     * Проверяет поиск без учёта регистра и различия «ё» и «е», по названию категории,
     * сохранённому имени недоступного счёта и сумме с разделителем тысяч или без него.
     */
    @Test
    fun apply_queryMatchesCyrillicYoCaseInsensitiveCategoryAccountSnapshotAndAmount() {
        val time = Instant.parse("2026-03-10T09:00:00Z")
        val category = Category("food", "Продукты", CategoryType.EXPENSE, "ic_category_groceries")
        val note = transaction("note", time).copy(note = "Перекрёсток на неделю")
        val categorized = transaction("categorized", time).copy(categoryId = category.id)
        val snapshot = transaction("snapshot", time).copy(
            accountId = "deleted",
            accountNameSnapshot = "Старый кошелёк",
        )
        val deletedCategorySnapshot = transaction("deleted-cat", time).copy(
            categoryId = "",
            categoryNameSnapshot = "QA Книги",
        )
        val amount = transaction("amount", time).copy(amount = Money.ofMajor(1_450))
        val transactions = listOf(note, categorized, snapshot, deletedCategorySnapshot, amount)
        val expectedByQuery = mapOf(
            "перекресток" to note,
            "ПРОДУКТЫ" to categorized,
            "старый кошелек" to snapshot,
            "qa книги" to deletedCategorySnapshot,
            "1450" to amount,
            "1 450" to amount,
        )

        for ((query, expected) in expectedByQuery) {
            val result = TransactionHistoryFilterEngine.apply(
                transactions = transactions,
                filter = TransactionHistoryFilter(query = query),
                categoriesMap = mapOf(category.id to category),
                accountsMap = emptyMap(),
                zoneId = ZoneOffset.UTC,
            )

            assertEquals(query, listOf(expected), result.transactions)
        }
    }

    /**
     * Проверяет оба порядка сортировки по сумме, приоритет свежей операции при равных суммах
     * и отсутствие группировки по дням в этих режимах.
     */
    @Test
    fun apply_amountDescAndAsc_sortByAmountWithDateTieBreakerAndEmptyGroupedDays() {
        val time = Instant.parse("2026-03-10T09:00:00Z")
        val older = transaction("older", time)
        val newer = transaction("newer", time.plusSeconds(60))
        val small = older.copy(id = "small", amount = Money.ofMajor(50))
        val large = older.copy(id = "large", amount = Money.ofMajor(200))
        val transactions = listOf(older, small, newer, large)

        val descending = TransactionHistoryFilterEngine.apply(
            transactions = transactions,
            filter = TransactionHistoryFilter(sortOrder = HistorySortOrder.AMOUNT_DESC),
            categoriesMap = emptyMap(),
            accountsMap = emptyMap(),
            zoneId = ZoneOffset.UTC,
        )
        val ascending = TransactionHistoryFilterEngine.apply(
            transactions = transactions,
            filter = TransactionHistoryFilter(sortOrder = HistorySortOrder.AMOUNT_ASC),
            categoriesMap = emptyMap(),
            accountsMap = emptyMap(),
            zoneId = ZoneOffset.UTC,
        )

        assertEquals(listOf(large, newer, older, small), descending.transactions)
        assertEquals(listOf(small, newer, older, large), ascending.transactions)
        assertTrue(descending.groupedDays.isEmpty())
        assertTrue(ascending.groupedDays.isEmpty())
    }

    /**
     * Проверяет, что запрос активирует поиск без увеличения счётчика фильтров,
     * а две границы суммы образуют одно условие.
     */
    @Test
    fun filter_activeFilterCount_countsAmountRangeAsOneAndIgnoresQuery() {
        val searchOnly = TransactionHistoryFilter(query = "кофе")
        val amountRange = searchOnly.copy(minAmount = Money.ofMajor(100), maxAmount = Money.ofMajor(500))

        assertEquals(0, searchOnly.activeFilterCount)
        assertFalse(searchOnly.hasActiveFilters)
        assertTrue(searchOnly.isActive)
        assertEquals(1, amountRange.activeFilterCount)
        assertTrue(amountRange.hasActiveFilters)
    }

    /** Проверяет разбор числового поискового запроса и отсечение нечисловых строк. */
    @Test
    fun parseNumericSearchQuery_acceptsPositiveAmountsAndRejectsInvalidText() {
        assertEquals(Money.ofMajor(500), TransactionHistoryFilterEngine.parseNumericSearchQuery("500"))
        assertEquals(Money.ofMajor(1_500), TransactionHistoryFilterEngine.parseNumericSearchQuery(" 1 500 "))
        assertEquals(Money(250_50L), TransactionHistoryFilterEngine.parseNumericSearchQuery("250,50"))
        assertEquals(Money(500_50L), TransactionHistoryFilterEngine.parseNumericSearchQuery("500.5"))

        listOf("", "0", "500р", "-500", "abc", "12.345", "12,3,4").forEach { raw ->
            assertNull("Expected null for '$raw'", TransactionHistoryFilterEngine.parseNumericSearchQuery(raw))
        }
    }

    /** Проверяет, что точный фильтр `min == max` отсекает `50 000 ₽`, а подстрочный поиск находит обе суммы. */
    @Test
    fun apply_exactAmountFilterExcludesLargerSubstringMatches() {
        val time = Instant.parse("2026-03-10T09:00:00Z")
        val exact = transaction("exact", time).copy(amount = Money.ofMajor(500))
        val larger = transaction("larger", time.plusSeconds(60)).copy(amount = Money.ofMajor(50_000))

        val substringResult = TransactionHistoryFilterEngine.apply(
            transactions = listOf(exact, larger),
            filter = TransactionHistoryFilter(query = "500"),
            categoriesMap = emptyMap(),
            accountsMap = emptyMap(),
            zoneId = ZoneOffset.UTC,
        )
        val exactResult = TransactionHistoryFilterEngine.apply(
            transactions = listOf(exact, larger),
            filter = TransactionHistoryFilter(
                query = "500",
                minAmount = Money.ofMajor(500),
                maxAmount = Money.ofMajor(500),
            ),
            categoriesMap = emptyMap(),
            accountsMap = emptyMap(),
            zoneId = ZoneOffset.UTC,
        )

        assertEquals(listOf(larger, exact), substringResult.transactions)
        assertEquals(listOf(exact), exactResult.transactions)
    }

    private fun transaction(
        id: String,
        dateTime: Instant,
        type: TransactionType = TransactionType.EXPENSE,
    ): Transaction = Transaction(
        id = id,
        amount = Money.ofMajor(100),
        type = type,
        categoryId = "category",
        dateTime = dateTime.toEpochMilli(),
    )
}
