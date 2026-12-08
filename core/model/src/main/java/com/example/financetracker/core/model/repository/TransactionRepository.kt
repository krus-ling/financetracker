package com.example.financetracker.core.model.repository

import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Outcome
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionError
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun getRecentTransaction(limit: Int = 10): Flow<List<Transaction>>
    suspend fun addTransaction(transaction: Transaction): Outcome<TransactionError, Long>
    suspend fun getTransactionsByAccountId(accountId: String, limit: Int = 10): List<Transaction>

    // Подсчет доходов/расходов за период (все счета)
    fun getMonthlySummary(startTime: Long, endTime: Long): Flow<MonthlySummary>

    // Подсчет доходов/расходов за период для конкретного счета
    fun getMonthlySummaryByAccountId(accountId: String, startTime: Long, endTime: Long): Flow<MonthlySummary>

    // Обновление операции с атомарным пересчетом баланса
    suspend fun updateTransaction(transaction: Transaction): Outcome<TransactionError, Unit>

    // Мягкое удаление операции в корзину isDeleted=true, deletedAt=now
    suspend fun deleteTransaction(id: String): Outcome<TransactionError, Unit>

    // Возвращает true, если операция восстановлена
    suspend fun restoreTransaction(id: String): Outcome<TransactionError, Unit>

    // Безвозвратное удаление из корзины
    suspend fun purgeTransaction(id: String): Outcome<TransactionError, Unit>

    suspend fun purgeAllDeletedTransactions()

    // Поток вручную удаленных операций для TrashScreen
    fun getDeletedTransactions(): Flow<List<Transaction>>

    fun observeTransactionsByAccountId(accountId: String, limit: Int = 30): Flow<List<Transaction>>

    fun observeTransactionsInRange(startTime: Long, endTime: Long): Flow<List<Transaction>>
}