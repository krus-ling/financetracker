package com.example.financetracker.feature.home.testing

import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Outcome
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionError
import com.example.financetracker.core.model.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTransactionRepository: TransactionRepository {
    private val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())
    private val changesFlow = MutableStateFlow(0)
    private val deletedFlow = MutableStateFlow<List<Transaction>>(emptyList())
    private val summaryFlow = MutableStateFlow(MonthlySummary())

    val requestedLimits = mutableListOf<Int>()
    val requestedCursors = mutableListOf<Pair<Long, String>>()
    val addedTransactions = mutableListOf<Transaction>()
    val requestedHistoryRanges = mutableListOf<Pair<Long, Long>>()
    val deletedTransactionIds = mutableListOf<String>()
    val restoredTransactionIds = mutableListOf<String>()

    var nextError: TransactionError? = null
    var exceptionToThrow: Throwable? = null

    fun setTransactions(list: List<Transaction>) {
        transactionsFlow.value = list
        changesFlow.value++
    }

    fun setDeletedTransactions(list: List<Transaction>) {
        deletedFlow.value = list
    }

    fun setMonthlySummary(summary: MonthlySummary) {
        summaryFlow.value = summary
    }

    override fun getRecentTransaction(limit: Int): Flow<List<Transaction>> {
        requestedLimits += limit
        return transactionsFlow.map { it.take(limit) }
    }

    override fun observeTransactionsChanges(): Flow<Unit> = changesFlow.map { }

    override suspend fun getRecentTransactionsPage(limit: Int): List<Transaction> {
        requestedLimits += limit
        return transactionsFlow.value
            .filter { !it.isDeleted }
            .sortedWith(compareByDescending<Transaction> { it.dateTime }.thenByDescending { it.id.toLongOrNull() ?: 0L })
            .take(limit)
    }

    override suspend fun getRecentTransactionsBefore(
        beforeDateTime: Long,
        beforeId: String,
        limit: Int,
    ): List<Transaction> {
        requestedCursors += beforeDateTime to beforeId
        val cursorId = beforeId.toLongOrNull() ?: Long.MAX_VALUE
        return transactionsFlow.value
            .filter { tx ->
                !tx.isDeleted && (
                    tx.dateTime < beforeDateTime ||
                        (tx.dateTime == beforeDateTime && (tx.id.toLongOrNull() ?: 0L) < cursorId)
                    )
            }
            .sortedWith(compareByDescending<Transaction> { it.dateTime }.thenByDescending { it.id.toLongOrNull() ?: 0L })
            .take(limit)
    }

    override suspend fun getAccountTransactionsPage(accountId: String, limit: Int): List<Transaction> {
        requestedLimits += limit
        return transactionsFlow.value
            .filter { it.accountId == accountId || it.targetAccountId == accountId }
            .sortedWith(compareByDescending<Transaction> { it.dateTime }.thenByDescending { it.id.toLongOrNull() ?: 0L })
            .take(limit)
    }

    override suspend fun getAccountTransactionsBefore(
        accountId: String,
        beforeDateTime: Long,
        beforeId: String,
        limit: Int,
    ): List<Transaction> {
        requestedCursors += beforeDateTime to beforeId
        val cursorId = beforeId.toLongOrNull() ?: Long.MAX_VALUE
        return transactionsFlow.value
            .filter { tx ->
                (tx.accountId == accountId || tx.targetAccountId == accountId) && (
                    tx.dateTime < beforeDateTime ||
                        (tx.dateTime == beforeDateTime && (tx.id.toLongOrNull() ?: 0L) < cursorId)
                    )
            }
            .sortedWith(compareByDescending<Transaction> { it.dateTime }.thenByDescending { it.id.toLongOrNull() ?: 0L })
            .take(limit)
    }

    override suspend fun addTransaction(transaction: Transaction): Outcome<TransactionError, Long> {
        exceptionToThrow?.let { throw it }
        nextError?.let { return Outcome.Failure(it) }
        addedTransactions += transaction
        val newId = (transactionsFlow.value.size + 1).toLong()
        transactionsFlow.value = listOf(transaction.copy(id = newId.toString())) + transactionsFlow.value
        changesFlow.value++
        return Outcome.Success(newId)
    }

    override suspend fun getTransactionsByAccountId(accountId: String, limit: Int): List<Transaction> =
        transactionsFlow.value
            .filter { it.accountId == accountId || it.targetAccountId == accountId }
            .take(limit)

    override fun getMonthlySummary(startTime: Long, endTime: Long): Flow<MonthlySummary> = summaryFlow

    override fun getMonthlySummaryByAccountId(accountId: String, startTime: Long, endTime: Long): Flow<MonthlySummary> = summaryFlow

    override suspend fun updateTransaction(transaction: Transaction): Outcome<TransactionError, Unit> {
        exceptionToThrow?.let { throw it }
        nextError?.let { return Outcome.Failure(it) }
        changesFlow.value++
        return Outcome.Success(Unit)
    }

    override suspend fun deleteTransaction(id: String): Outcome<TransactionError, Unit> {
        exceptionToThrow?.let { throw it }
        nextError?.let { return Outcome.Failure(it) }
        deletedTransactionIds += id
        changesFlow.value++
        return Outcome.Success(Unit)
    }

    override suspend fun restoreTransaction(id: String): Outcome<TransactionError, Unit> {
        exceptionToThrow?.let { throw it }
        nextError?.let { return Outcome.Failure(it) }
        restoredTransactionIds += id
        changesFlow.value++
        return Outcome.Success(Unit)
    }

    override suspend fun purgeTransaction(id: String): Outcome<TransactionError, Unit> {
        exceptionToThrow?.let { throw it }
        nextError?.let { return Outcome.Failure(it) }
        return Outcome.Success(Unit)
    }

    override suspend fun purgeAllDeletedTransactions() {
        deletedFlow.value = emptyList()
    }

    override fun getDeletedTransactions(): Flow<List<Transaction>> = deletedFlow

    override fun observeTransactionsByAccountId(accountId: String, limit: Int): Flow<List<Transaction>> {
        requestedLimits += limit
        return transactionsFlow.map { list ->
            list.filter { it.accountId == accountId || it.targetAccountId == accountId }.take(limit)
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

    override fun observeTransactionsInRange(
        startTime: Long,
        endTime: Long
    ): Flow<List<Transaction>> {
        requestedHistoryRanges += startTime to endTime
        return transactionsFlow.map { list ->
            list.filter { !it.isDeleted && it.dateTime in startTime..<endTime }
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
