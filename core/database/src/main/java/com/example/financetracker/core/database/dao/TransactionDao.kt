package com.example.financetracker.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.financetracker.core.database.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

data class MonthlySummaryTuple(
    val income: Long = 0L,
    val expense: Long = 0L
)

@Dao
interface TransactionDao {

    // Последние операции с лимитом, для гл экрана
    @Query("SELECT * FROM TRANSACTIONS WHERE isDeleted = 0 ORDER BY dateTime DESC LIMIT :limit")
    fun getRecentTransaction(limit: Int = 10): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    // Мягкое удаление и восстановление связанных операций счёта
    @Query("UPDATE transactions SET isDeleted = 1 WHERE accountId = :accountId OR targetAccountId = :accountId")
    suspend fun softDeleteTransactionsByAccountId(accountId: Long)

    // Восстанавливает только скрытые со счётом операции
    @Query("""
       UPDATE transactions SET isDeleted = 0 WHERE
        (accountId = :accountId OR targetAccountId = :accountId) AND deletedAt IS NULL
    """)
    suspend fun restoreTransactionsByAccountId(accountId: Long)

    @Query("""
       SELECT * FROM transactions WHERE (accountId = :accountId OR targetAccountId = :accountId) AND
        deletedAt IS NULL ORDER BY dateTime DESC LIMIT :limit 
    """)
    suspend fun getTransactionsByAccountId(accountId: Long, limit: Int = 10): List<TransactionEntity>

    // Доходы и расходы за период по всем счетам (переводы не учитываются в доходах/расходах)
    @Query("""
        SELECT
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) AS income,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) AS expense
        FROM transactions
        WHERE isDeleted = 0
            AND dateTime >= :startTime AND dateTime < :endTime
    """)
    fun getMonthlySummary(startTime: Long, endTime: Long): Flow<MonthlySummaryTuple>

    // Доходы и расходы за период для конкретного счёта
    @Query("""
        SELECT 
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) AS income,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) AS expense
        FROM transactions 
        WHERE isDeleted = 0 
          AND dateTime >= :startTime AND dateTime < :endTime
          AND (accountId = :accountId OR targetAccountId = :accountId)
    """)
    fun getMonthlySummaryByAccountId(accountId: Long, startTime: Long, endTime: Long): Flow<MonthlySummaryTuple>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("UPDATE transactions SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDeleteTransaction(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE transactions SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreTransaction(id: Long)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deletedTransactionById(id: Long)

    @Query("UPDATE transactions SET accountNameSnapshot = :accountName WHERE accountId = :accountId")
    suspend fun saveAccountNameSnapshot(accountId: Long, accountName: String)

    @Query("UPDATE transactions SET targetAccountNameSnapshot = :accountName WHERE targetAccountId = :accountId")
    suspend fun saveTargetAccountNameSnapshot(accountId: Long, accountName: String)

    @Query(
        """
        DELETE FROM transactions
        WHERE (accountId = :accountId OR targetAccountId = :accountId)
          AND isDeleted = 1 AND deletedAt IS NULL
    """
    )
    suspend fun deleteHiddenTransactionsByAccountId(accountId: Long)

    @Query("DELETE FROM transactions WHERE isDeleted = 1 AND deletedAt IS NOT NULL")
    suspend fun purgeAllDeletedTransactions()

    @Query("SELECT * FROM transactions WHERE isDeleted = 1 AND deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun getDeletedTransactions(): Flow<List<TransactionEntity>>

    @Query("""
        SELECT * FROM transactions WHERE (accountId = :accountId OR targetAccountId = :accountId) AND
        deletedAt IS NULL ORDER BY dateTime DESC LIMIT :limit
    """)
    fun observeTransactionsByAccountId(accountId: Long, limit: Int = 30): Flow<List<TransactionEntity>>

    @Query("""
        SELECT * FROM transactions
        WHERE isDeleted = 0
          AND dateTime >= :startTime AND dateTime < :endTime
        ORDER BY dateTime DESC
    """)
    fun observeTransactionsInRange(startTime: Long, endTime: Long): Flow<List<TransactionEntity>>
}