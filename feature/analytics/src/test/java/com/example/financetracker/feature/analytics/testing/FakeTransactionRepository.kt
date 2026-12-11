package com.example.financetracker.feature.analytics.testing

import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Outcome
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionError
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.sumOfMoney
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory реализация [TransactionRepository] для тестирования сценариев аналитики.
 *
 * Отслеживает количество подписок через [rangeRequestCount], чтобы в тестах можно было
 * проверять отсутствие лишних запросов при переключении вкладок и выборе секторов.
 */
class FakeTransactionRepository : TransactionRepository {
    private val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())

    /** Количество вызовов [observeTransactionsInRange]. */
    var rangeRequestCount: Int = 0
        private set

    /** Обновляет текущий список операций в памяти. */
    fun setTransactions(list: List<Transaction>) {
        transactionsFlow.value = list
    }

    override fun getRecentTransaction(limit: Int): Flow<List<Transaction>> =
        transactionsFlow.map { list ->
            list.filterNot { it.isDeleted }
                .sortedByDescending { it.dateTime }
                .take(limit)
        }

    override suspend fun addTransaction(transaction: Transaction): Outcome<TransactionError, Long> {
        val newId = (transactionsFlow.value.size + 1).toLong()
        transactionsFlow.value = listOf(transaction.copy(id = newId.toString())) + transactionsFlow.value
        return Outcome.Success(newId)
    }

    override suspend fun getTransactionsByAccountId(accountId: String, limit: Int): List<Transaction> =
        transactionsFlow.value
            .filter { !it.isDeleted && (it.accountId == accountId || it.targetAccountId == accountId) }
            .sortedByDescending { it.dateTime }
            .take(limit)

    override fun getMonthlySummary(startTime: Long, endTime: Long): Flow<MonthlySummary> =
        transactionsFlow.map { list ->
            val inRange = list.filter { !it.isDeleted && it.dateTime in startTime..<endTime }
            MonthlySummary(
                income = inRange.filter { it.type == TransactionType.INCOME }.sumOfMoney { it.amount },
                expense = inRange.filter { it.type == TransactionType.EXPENSE }.sumOfMoney { it.amount },
            )
        }

    override fun getMonthlySummaryByAccountId(
        accountId: String,
        startTime: Long,
        endTime: Long,
    ): Flow<MonthlySummary> =
        transactionsFlow.map { list ->
            val inRange = list.filter {
                !it.isDeleted &&
                    it.dateTime in startTime..<endTime &&
                    (it.accountId == accountId || it.targetAccountId == accountId)
            }
            MonthlySummary(
                income = inRange.filter { it.type == TransactionType.INCOME }.sumOfMoney { it.amount },
                expense = inRange.filter { it.type == TransactionType.EXPENSE }.sumOfMoney { it.amount },
            )
        }

    override suspend fun updateTransaction(transaction: Transaction): Outcome<TransactionError, Unit> {
        transactionsFlow.value = transactionsFlow.value.map {
            if (it.id == transaction.id) transaction else it
        }
        return Outcome.Success(Unit)
    }

    override suspend fun deleteTransaction(id: String): Outcome<TransactionError, Unit> {
        transactionsFlow.value = transactionsFlow.value.map {
            if (it.id == id) it.copy(isDeleted = true, deletedAt = System.currentTimeMillis()) else it
        }
        return Outcome.Success(Unit)
    }

    override suspend fun restoreTransaction(id: String): Outcome<TransactionError, Unit> {
        transactionsFlow.value = transactionsFlow.value.map {
            if (it.id == id) it.copy(isDeleted = false, deletedAt = null) else it
        }
        return Outcome.Success(Unit)
    }

    override suspend fun purgeTransaction(id: String): Outcome<TransactionError, Unit> {
        transactionsFlow.value = transactionsFlow.value.filterNot { it.id == id }
        return Outcome.Success(Unit)
    }

    override suspend fun purgeAllDeletedTransactions() {
        transactionsFlow.value = transactionsFlow.value.filterNot { it.isDeleted }
    }

    override fun getDeletedTransactions(): Flow<List<Transaction>> =
        transactionsFlow.map { list -> list.filter { it.isDeleted } }

    override fun observeTransactionsByAccountId(accountId: String, limit: Int): Flow<List<Transaction>> =
        transactionsFlow.map { list ->
            list.filter { !it.isDeleted && (it.accountId == accountId || it.targetAccountId == accountId) }
                .sortedByDescending { it.dateTime }
                .take(limit)
        }

    override fun observeTransactionsInRange(startTime: Long, endTime: Long): Flow<List<Transaction>> {
        rangeRequestCount++
        return transactionsFlow.map { list ->
            list.filter { !it.isDeleted && it.dateTime in startTime..<endTime }
                .sortedByDescending { it.dateTime }
        }
    }

    override fun observeTransactionsByCategoryIdByRange(
        categoryId: String,
        startTime: Long,
        endTime: Long
    ): Flow<List<Transaction>> {
        return transactionsFlow.map { list ->
            list
                .filter { !it.isDeleted && it.categoryId == categoryId && it.dateTime in startTime..<endTime }
                .sortedByDescending { it.dateTime }
        }
    }

    override fun observeCategoryUsageCounts(sinceTime: Long): Flow<Map<String, Int>> =
        transactionsFlow.map { list ->
            list.asSequence()
                .filter { !it.isDeleted && it.dateTime >= sinceTime && it.categoryId.isNotBlank() }
                .groupingBy { it.categoryId }
                .eachCount()
        }
}
