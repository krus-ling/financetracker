package com.example.financetracker.core.database.repository

import androidx.room.withTransaction
import com.example.financetracker.core.database.AppDatabase
import com.example.financetracker.core.database.dao.AccountDao
import com.example.financetracker.core.database.dao.TransactionDao
import com.example.financetracker.core.database.entity.TransactionEntity
import com.example.financetracker.core.database.mapper.toDomain
import com.example.financetracker.core.database.mapper.toEntity
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Outcome
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionError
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

    override fun observeTransactionsChanges(): Flow<Unit> =
        transactionDao.observeTransactionsVersion().map { Unit }

    override suspend fun getRecentTransactionsPage(limit: Int): List<Transaction> =
        transactionDao.getRecentTransactionsPage(limit).map { it.toDomain() }

    override suspend fun getRecentTransactionsBefore(
        beforeDateTime: Long,
        beforeId: String,
        limit: Int,
    ): List<Transaction> {
        val cursorId = beforeId.toLongOrNull() ?: return emptyList()
        return transactionDao
            .getRecentTransactionsBefore(beforeDateTime, cursorId, limit)
            .map { it.toDomain() }
    }

    override suspend fun getTransactionById(id: String): Transaction? {
        val txId = id.toLongOrNull() ?: return null
        return transactionDao.getTransactionById(txId)?.toDomain()
    }

    override suspend fun getAccountTransactionsPage(
        accountId: String,
        limit: Int,
    ): List<Transaction> {
        val accId = accountId.toLongOrNull() ?: return emptyList()
        return transactionDao
            .getTransactionsByAccountPage(accId, limit)
            .map { it.toDomain() }
    }

    override suspend fun getAccountTransactionsBefore(
        accountId: String,
        beforeDateTime: Long,
        beforeId: String,
        limit: Int,
    ): List<Transaction> {
        val accId = accountId.toLongOrNull() ?: return emptyList()
        val cursorId = beforeId.toLongOrNull() ?: return emptyList()
        return transactionDao
            .getTransactionsByAccountBefore(accId, beforeDateTime, cursorId, limit)
            .map { it.toDomain() }
    }

    override suspend fun addTransaction(
        transaction: Transaction
    ): Outcome<TransactionError, Long> = appDatabase.withTransaction {
        val entity = when (val validated = validateAndNormalizedEntity(transaction)) {
            is Outcome.Failure -> return@withTransaction validated
            is Outcome.Success -> validated.data.copy(id = 0L)
        }

        // 1. Сохраняем операцию
        val insertedId = transactionDao.insertTransaction(entity)

        // 2. Обновляем балансы счетов
        applyBalanceDelta(entity, sign = 1)

        Outcome.Success(insertedId)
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

    override suspend fun updateTransaction(
        transaction: Transaction
    ): Outcome<TransactionError, Unit> = appDatabase.withTransaction  {
        val txId = transaction.id.toLongOrNull()
            ?: return@withTransaction Outcome.Failure(TransactionError.NotFound)
        val oldEntity = transactionDao.getTransactionById(txId)
            ?: return@withTransaction Outcome.Failure(TransactionError.NotFound)

        if (oldEntity.isDeleted) {
            return@withTransaction Outcome.Failure(TransactionError.AlreadyDeleted)
        }

        val newEntity = when (val validated = validateAndNormalizedEntity(transaction)) {
            is Outcome.Failure -> return@withTransaction validated
            is Outcome.Success -> validated.data.copy(id = oldEntity.id)
        }

        applyBalanceDelta(oldEntity, sign = -1)
        transactionDao.updateTransaction(newEntity)
        applyBalanceDelta(newEntity, sign = 1)
        Outcome.Success(Unit)
    }

    override suspend fun deleteTransaction(
        id: String
    ): Outcome<TransactionError, Unit> = appDatabase.withTransaction {
        val txId = id.toLongOrNull()
            ?: return@withTransaction Outcome.Failure(TransactionError.NotFound)
        val entity = transactionDao.getTransactionById(txId)
            ?: return@withTransaction Outcome.Failure(TransactionError.NotFound)

        if (entity.isDeleted) {
            return@withTransaction Outcome.Failure(TransactionError.AlreadyDeleted)
        }

        applyBalanceDelta(entity, sign = -1)
        transactionDao.softDeleteTransaction(txId, System.currentTimeMillis())
        Outcome.Success(Unit)
    }

    override suspend fun restoreTransaction(
        id: String
    ): Outcome<TransactionError, Unit> = appDatabase.withTransaction {
        val txId = id.toLongOrNull()
            ?: return@withTransaction Outcome.Failure(TransactionError.NotFound)
        val entity = transactionDao.getTransactionById(txId)
            ?: return@withTransaction Outcome.Failure(TransactionError.NotFound)

        if (!entity.isDeleted) {
            return@withTransaction Outcome.Failure(TransactionError.NotFound)
        }
        if (entity.deletedAt == null) {
            return@withTransaction Outcome.Failure(TransactionError.CannotRestoreHidden)
        }

        transactionDao.restoreTransaction(txId)
        applyBalanceDelta(entity, sign = 1)
        Outcome.Success(Unit)
    }

    override suspend fun purgeTransaction(
        id: String
    ): Outcome<TransactionError, Unit> = appDatabase.withTransaction {
        val txId = id.toLongOrNull()
            ?: return@withTransaction Outcome.Failure(TransactionError.NotFound)
        val entity = transactionDao.getTransactionById(txId)
            ?: return@withTransaction Outcome.Failure(TransactionError.NotFound)

        if (!entity.isDeleted)
            return@withTransaction Outcome.Failure(TransactionError.NotFound)

        transactionDao.deletedTransactionById(txId)
        Outcome.Success(Unit)
    }

    override fun getDeletedTransactions(): Flow<List<Transaction>> {
        return transactionDao.getDeletedTransactions().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun purgeAllDeletedTransactions() {
        transactionDao.purgeAllDeletedTransactions()
    }

    override fun observeTransactionsByAccountId(
        accountId: String,
        limit: Int
    ): Flow<List<Transaction>> {
        val accId = accountId.toLongOrNull() ?: return flowOf(emptyList())
        return transactionDao.observeTransactionsByAccountId(accId, limit)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun observeTransactionsInRange(
        startTime: Long,
        endTime: Long
    ): Flow<List<Transaction>> {
        return transactionDao.observeTransactionsInRange(startTime, endTime)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun observeTransactionsByCategoryIdByRange(
        categoryId: String,
        startTime: Long,
        endTime: Long
    ): Flow<List<Transaction>> {
        val catId = categoryId.toLongOrNull() ?: return flowOf(emptyList())
        return transactionDao.observeTransactionsByCategoryInRange(catId, startTime, endTime)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun observeCategoryUsageCounts(sinceTime: Long): Flow<Map<String, Int>> =
        transactionDao.observeCategoryUsageCounts(sinceTime).map { tuples ->
            tuples.associate { it.categoryId.toString() to it.usageCount }
        }

    override fun observeActiveTransactionCount(): Flow<Int> = transactionDao.observeActiveTransactionCount()

    override fun observeActiveTransactionCountInRange(
        startTime: Long,
        endTime: Long,
    ): Flow<Int> = transactionDao.observeActiveTransactionCountInRange(startTime, endTime)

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

    private suspend fun validateAndNormalizedEntity(
        transaction: Transaction
    ): Outcome<TransactionError, TransactionEntity> {
        if (!transaction.amount.isPositive) {
            return Outcome.Failure(TransactionError.InvalidAmount)
        }

        val sourceAccountId = transaction.accountId?.toLongOrNull()
            ?: return Outcome.Failure(TransactionError.SourceAccountUnavailable)
        val sourceAccount = accountDao.getAccountById(sourceAccountId)
        if (sourceAccount == null || sourceAccount.isDeleted) {
            return Outcome.Failure(TransactionError.SourceAccountUnavailable)
        }

        val isTransfer = transaction.type == TransactionType.TRANSFER
        val targetAccountId = if (isTransfer) {
            val targetId = transaction.targetAccountId?.toLongOrNull()
                ?: return Outcome.Failure(TransactionError.TargetAccountUnavailable)
            if (targetId == sourceAccountId) {
                return Outcome.Failure(TransactionError.SameAccountTransfer)
            }
            val targetAccount = accountDao.getAccountById(targetId)
            if (targetAccount == null || targetAccount.isDeleted) {
                return Outcome.Failure(TransactionError.TargetAccountUnavailable)
            }
            targetId
        } else {
            null
        }

        val resolvedCategoryId = if (isTransfer) null else transaction.categoryId.toLongOrNull()
        val keepCategorySnapshot = !isTransfer && resolvedCategoryId == null

        val normalized = transaction.toEntity().copy(
            accountId = sourceAccountId,
            targetAccountId = targetAccountId,
            categoryId = resolvedCategoryId,
            isDeleted = false,
            deletedAt = null,
            accountNameSnapshot = null,
            targetAccountNameSnapshot = null,
            categoryNameSnapshot = if (keepCategorySnapshot) transaction.categoryNameSnapshot else null,
            categoryIconResSnapshot = if (keepCategorySnapshot) transaction.categoryIconResSnapshot else null,
        )
        return Outcome.Success(normalized)
    }
}