package com.example.financetracker.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.financetracker.core.database.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Кортеж для агрегации доходов и расходов в SQL-запросах.
 *
 * @property income Сумма доходов в минимальных единицах (копейках).
 * @property expense Сумма расходов в минимальных единицах (копейках).
 */
data class MonthlySummaryTuple(
    val income: Long = 0L,
    val expense: Long = 0L
)

/**
 * Кортеж частоты использований категорий за период.
 *
 * @property categoryId Id категории.
 * @property usageCount Количество не удаленных операций.
 */
data class CategoryUsageTuple(
    val categoryId: Long,
    val usageCount: Int
)

/**
 * Data Access Object для работы с таблицей транзакций (`transactions`).
 */
@Dao
interface TransactionDao {

    /** Возвращает не удалённые операции, отсортированные от новых к старым. */
    @Query("SELECT * FROM TRANSACTIONS WHERE isDeleted = 0 ORDER BY dateTime DESC, id DESC LIMIT :limit")
    fun getRecentTransaction(limit: Int = 10): Flow<List<TransactionEntity>>

    /** Лёгкий сигнал любого изменения таблицы транзакций для обновления открытого окна keyset-пагинации. */
    @Query("SELECT COUNT(*) FROM transactions")
    fun observeTransactionsVersion(): Flow<Int>

    /** Разовая загрузка первой страницы активных операций (для keyset-пагинации). */
    @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY dateTime DESC, id DESC LIMIT :limit")
    suspend fun getRecentTransactionsPage(limit: Int): List<TransactionEntity>

    /** Загрузка следующей страницы активных операций строго до курсора ([beforeDateTime], [beforeId]). */
    @Query(
        """
        SELECT * FROM transactions
        WHERE isDeleted = 0
          AND (dateTime < :beforeDateTime OR (dateTime = :beforeDateTime AND id < :beforeId))
        ORDER BY dateTime DESC, id DESC
        LIMIT :limit
        """
    )
    suspend fun getRecentTransactionsBefore(
        beforeDateTime: Long,
        beforeId: Long,
        limit: Int,
    ): List<TransactionEntity>

    /** Вставляет новую операцию или заменяет существующую при совпадении первичного ключа. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    /** Пакетно вставляет операции при восстановлении из резервной копии. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    /** Полностью очищает таблицу операций перед восстановлением из резервной копии. */
    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    /** Мягко скрывает все операции счёта при его удалении (`isDeleted = 1`, `deletedAt = NULL`). */
    @Query("UPDATE transactions SET isDeleted = 1 WHERE accountId = :accountId OR targetAccountId = :accountId")
    suspend fun softDeleteTransactionsByAccountId(accountId: Long)

    /** Восстанавливает операции, скрытые при удалении счёта (`isDeleted = 0`, где `deletedAt IS NULL`). */
    @Query("""
       UPDATE transactions SET isDeleted = 0 WHERE
        (accountId = :accountId OR targetAccountId = :accountId) AND deletedAt IS NULL
    """)
    suspend fun restoreTransactionsByAccountId(accountId: Long)

    /** Разовый выбор операций по конкретному счёту. */
    @Query("""
       SELECT * FROM transactions WHERE (accountId = :accountId OR targetAccountId = :accountId) AND
        deletedAt IS NULL ORDER BY dateTime DESC LIMIT :limit 
    """)
    suspend fun getTransactionsByAccountId(accountId: Long, limit: Int = 10): List<TransactionEntity>

    /**
     * Агрегирует суммы доходов и расходов за период по всем счетам.
     * Переводы (`TRANSFER`) автоматически исключаются через `CASE WHEN type = ...`.
     */
    @Query("""
        SELECT
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) AS income,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) AS expense
        FROM transactions
        WHERE isDeleted = 0
            AND dateTime >= :startTime AND dateTime < :endTime
    """)
    fun getMonthlySummary(startTime: Long, endTime: Long): Flow<MonthlySummaryTuple>

    /**
     * Агрегирует суммы доходов и расходов за период для одного конкретного счёта.
     * Учитываются операции, где счёт выступает отправителем (`accountId`) или получателем (`targetAccountId`).
     */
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

    /** Ищет операцию по первичному ключу. */
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    /** Обновляет поля сущности операции. */
    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    /** Помещает операцию в корзину с проставлением отметки времени [deletedAt]. */
    @Query("UPDATE transactions SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDeleteTransaction(id: Long, deletedAt: Long = System.currentTimeMillis())

    /** Извлекает операцию из корзины со сбросом `deletedAt`. */
    @Query("UPDATE transactions SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreTransaction(id: Long)

    /** Удаляет запись операции из таблицы по ID. */
    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deletedTransactionById(id: Long)

    /** Обновляет снимок имени счёта отправителя для исторических записей. */
    @Query("UPDATE transactions SET accountNameSnapshot = :accountName WHERE accountId = :accountId")
    suspend fun saveAccountNameSnapshot(accountId: Long, accountName: String)

    /** Обновляет снимок имени счёта получателя для исторических записей переводов. */
    @Query("UPDATE transactions SET targetAccountNameSnapshot = :accountName WHERE targetAccountId = :accountId")
    suspend fun saveTargetAccountNameSnapshot(accountId: Long, accountName: String)

    /** Безвозвратно удаляет скрытые операции при полном удалении счёта. */
    @Query(
        """
        DELETE FROM transactions
        WHERE (accountId = :accountId OR targetAccountId = :accountId)
          AND isDeleted = 1 AND deletedAt IS NULL
    """
    )
    suspend fun deleteHiddenTransactionsByAccountId(accountId: Long)

    /** Полная очистка корзины пользователя от всех удалённых операций. */
    @Query("DELETE FROM transactions WHERE isDeleted = 1 AND deletedAt IS NOT NULL")
    suspend fun purgeAllDeletedTransactions()

    /** Запрашивает поток вручную удалённых пользователем операций для корзины. */
    @Query("SELECT * FROM transactions WHERE isDeleted = 1 AND deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun getDeletedTransactions(): Flow<List<TransactionEntity>>

    /** Наблюдает за операциями конкретного счёта в реальном времени. */
    @Query("""
        SELECT * FROM transactions WHERE (accountId = :accountId OR targetAccountId = :accountId) AND
        deletedAt IS NULL ORDER BY dateTime DESC, id DESC LIMIT :limit
    """)
    fun observeTransactionsByAccountId(accountId: Long, limit: Int = 30): Flow<List<TransactionEntity>>

    /** Разовая загрузка первой страницы операций счёта (для keyset-пагинации). */
    @Query(
        """
        SELECT * FROM transactions
        WHERE (accountId = :accountId OR targetAccountId = :accountId)
          AND deletedAt IS NULL
        ORDER BY dateTime DESC, id DESC
        LIMIT :limit
        """
    )
    suspend fun getTransactionsByAccountPage(accountId: Long, limit: Int): List<TransactionEntity>

    /** Загрузка следующей страницы операций счёта строго до курсора ([beforeDateTime], [beforeId]). */
    @Query(
        """
        SELECT * FROM transactions
        WHERE (accountId = :accountId OR targetAccountId = :accountId)
          AND deletedAt IS NULL
          AND (dateTime < :beforeDateTime OR (dateTime = :beforeDateTime AND id < :beforeId))
        ORDER BY dateTime DESC, id DESC
        LIMIT :limit
        """
    )
    suspend fun getTransactionsByAccountBefore(
        accountId: Long,
        beforeDateTime: Long,
        beforeId: Long,
        limit: Int,
    ): List<TransactionEntity>

    /** Наблюдает за не удалёнными операциями в выбранном полуинтервале времени `[startTime, endTime)`. */
    @Query("""
        SELECT * FROM transactions
        WHERE isDeleted = 0
          AND dateTime >= :startTime AND dateTime < :endTime
        ORDER BY dateTime DESC
    """)
    fun observeTransactionsInRange(startTime: Long, endTime: Long): Flow<List<TransactionEntity>>

    /** Наблюдает за не удалёнными операциями конкретной категории в выбранном полуинтервале времени `[startTime, endTime)`. */
    @Query("""
        SELECT * FROM transactions
        WHERE isDeleted = 0
          AND categoryId = :categoryId
          AND dateTime >= :startTime AND dateTime < :endTime
        ORDER BY dateTime DESC
    """)
    fun observeTransactionsByCategoryInRange(
        categoryId: Long,
        startTime: Long,
        endTime: Long,
    ): Flow<List<TransactionEntity>>

    /** Наблюдает за количеством активных операций по каждой категории начиная с [sinceTime]. */
    @Query("""
        SELECT categoryId, COUNT(*) AS usageCount
        FROM transactions
        WHERE isDeleted = 0
            AND categoryId IS NOT NULL
            AND dateTime >= :sinceTime
        GROUP BY categoryId
    """)
    fun observeCategoryUsageCounts(sinceTime: Long): Flow<List<CategoryUsageTuple>>

    @Query("SELECT COUNT(*) FROM transactions WHERE isDeleted = 0")
    fun observeActiveTransactionCount(): Flow<Int>

    /** Сохраняет снимок названия и иконки категории во всех её операциях (включая корзину). */
    @Query(
        """
        UPDATE transactions
        SET categoryNameSnapshot = :categoryName,
            categoryIconResSnapshot = :categoryIconRes
        WHERE categoryId = :categoryId
        """
    )
    suspend fun saveCategorySnapshot(
        categoryId: Long,
        categoryName: String,
        categoryIconRes: String,
    )

    /** Считает активные операции в полуинтервале `[startTime, endTime)`. */
    @Query(
        """
        SELECT COUNT(*) FROM transactions
        WHERE isDeleted = 0
          AND dateTime >= :startTime AND dateTime < :endTime
        """
    )
    fun observeActiveTransactionCountInRange(startTime: Long, endTime: Long): Flow<Int>
}