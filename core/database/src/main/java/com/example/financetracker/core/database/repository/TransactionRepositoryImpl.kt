package com.example.financetracker.core.database.repository

import androidx.room.withTransaction
import com.example.financetracker.core.database.AppDatabase
import com.example.financetracker.core.database.dao.AccountDao
import com.example.financetracker.core.database.dao.TransactionDao
import com.example.financetracker.core.database.entity.TransactionEntity
import com.example.financetracker.core.database.mapper.toDomain
import com.example.financetracker.core.database.mapper.toEntity
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class TransactionRepositoryImpl(
    private val appDatabase: AppDatabase,
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao
) : TransactionRepository {
    override fun getRecentTransaction(limit: Int): Flow<List<Transaction>> {
        return transactionDao.getRecentTransaction(limit).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addTransaction(
        transaction: Transaction
    ): Long = appDatabase.withTransaction {
        val entity = transaction.toEntity()

        // 1. Сохраняем операцию
        val insertedId = transactionDao.insertTransaction(entity)

        // 2. Обновляем балансы счетов
        entity.accountId?.let { accountId ->
            applyBalanceDelta(entity, sign = 1)
        }

        insertedId
    }

    override suspend fun getTransactionsByAccountId(
        accountId: String,
        limit: Int
    ): List<Transaction> {
        val id = accountId.toLongOrNull() ?: return emptyList()
        return transactionDao
            .getTransactionsByAccountId(id, limit)
            .map { it.toDomain() }
    }

    override fun getMonthlySummary(startTime: Long, endTime: Long): Flow<MonthlySummary> {
        return transactionDao
            .getMonthlySummary(startTime, endTime)
            .map { it.toDomain() }
    }

    override fun getMonthlySummaryByAccountId(
        accountId: String,
        startTime: Long,
        endTime: Long
    ): Flow<MonthlySummary> {
        val id = accountId.toLongOrNull() ?: return flowOf(MonthlySummary())
        return transactionDao
            .getMonthlySummaryByAccountId(id, startTime, endTime)
            .map { it.toDomain() }
    }

    override suspend fun updateTransaction(transaction: Transaction) = appDatabase.withTransaction  {
        val txId = transaction.id.toLongOrNull() ?: return@withTransaction
        if (!transaction.amount.isPositive) return@withTransaction

        val oldEntity = transactionDao.getTransactionById(txId) ?: return@withTransaction
        if (oldEntity.isDeleted) return@withTransaction

        val isTransfer = transaction.type == TransactionType.TRANSFER
        val newEntity = transaction.toEntity().copy(
            id = oldEntity.id,
            categoryId = if (isTransfer) null else transaction.categoryId.toLongOrNull(),
            targetAccountId = if (isTransfer) transaction.targetAccountId?.toLongOrNull() else null,
            isDeleted = false,
            deletedAt = null,
            accountNameSnapshot = null,
            targetAccountNameSnapshot = null,
        )

        val newAccountId = newEntity.accountId ?: return@withTransaction
        val sourceAccount = accountDao.getAccountById(newAccountId)
        if (sourceAccount == null || sourceAccount.isDeleted) return@withTransaction

        if (isTransfer) {
            val targetId = newEntity.targetAccountId ?: return@withTransaction
            if (targetId == newAccountId) return@withTransaction
            val targetAccount = accountDao.getAccountById(targetId)
            if (targetAccount == null || targetAccount.isDeleted) return@withTransaction
        }

        applyBalanceDelta(oldEntity, sign = -1)
        transactionDao.updateTransaction(newEntity)
        applyBalanceDelta(newEntity, sign = 1)
    }

    override suspend fun deleteTransaction(id: String) = appDatabase.withTransaction {
        val txId = id.toLongOrNull() ?: return@withTransaction
        val entity = transactionDao.getTransactionById(txId) ?: return@withTransaction
        if (entity.isDeleted) return@withTransaction

        applyBalanceDelta(entity, sign = -1)
        transactionDao.softDeleteTransaction(txId, System.currentTimeMillis())
    }

    override suspend fun restoreTransaction(id: String): Boolean = appDatabase.withTransaction {
        val txId = id.toLongOrNull() ?: return@withTransaction false
        val entity = transactionDao.getTransactionById(txId) ?: return@withTransaction false
        if (!entity.isDeleted || entity.deletedAt == null) return@withTransaction false

        transactionDao.restoreTransaction(txId)
        applyBalanceDelta(entity, sign = 1)
        true
    }

    override suspend fun purgeTransaction(id: String) = appDatabase.withTransaction {
        val txId = id.toLongOrNull() ?: return@withTransaction
        val entity = transactionDao.getTransactionById(txId) ?: return@withTransaction
        if (!entity.isDeleted) return@withTransaction

        transactionDao.deletedTransactionById(txId)
    }

    override fun getDeletedTransactions(): Flow<List<Transaction>> {
        return transactionDao.getDeletedTransactions().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun purgeAllDeletedTransactions() {
        transactionDao.purgeAllDeletedTransactions()
    }

    // Применяет операцию к балансу
    private suspend fun applyBalanceDelta(entity: TransactionEntity, sign: Int) {
        val delta = entity.amount * sign
        when (entity.type) {
            TransactionType.EXPENSE ->{
                entity.accountId?.let { accountDao.updateBalance(it, -delta) }
            }
            TransactionType.INCOME -> {
                entity.accountId?.let { accountDao.updateBalance(it, delta) }
            }
            TransactionType.TRANSFER -> {
                entity.accountId?.let { accountDao.updateBalance(it, -delta) }
                entity.targetAccountId?.let { accountDao.updateBalance(it, delta)
                }
            }
        }
    }
}