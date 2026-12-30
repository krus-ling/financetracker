package com.example.financetracker.core.model.repository

import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Outcome
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Единый репозиторий для управления финансовыми операциями (доходы, расходы, переводы).
 *
 * Отвечает за:
 * - добавление, изменение, мягкое удаление и полную очистку транзакций;
 * - атомарное обновление балансов счетов в транзакциях БД;
 * - формирование сводки доходов/расходов за временные периоды;
 * - реактивные потоки ([Flow]) операций для UI экрана Home, детальной карточки счёта,
 *   корзины и аналитики.
 */
interface TransactionRepository {

    /**
     * Реактивный поток последних активных (не удалённых) операций.
     *
     * @param limit Максимальное количество возвращаемых операций (по умолчанию 10).
     */
    fun getRecentTransaction(limit: Int = 10): Flow<List<Transaction>>

    /** Лёгкий сигнал изменений таблицы транзакций для обновления открытого окна keyset-пагинации. */
    fun observeTransactionsChanges(): Flow<Unit> = getRecentTransaction(limit = 1).map { Unit }

    /** Загружает первую страницу активных операций от новых к старым. */
    suspend fun getRecentTransactionsPage(limit: Int): List<Transaction> =
        getRecentTransaction(limit).first()

    /** Загружает следующую страницу активных операций строго до курсора ([beforeDateTime], [beforeId]). */
    suspend fun getRecentTransactionsBefore(
        beforeDateTime: Long,
        beforeId: String,
        limit: Int,
    ): List<Transaction> = emptyList()

    /** Возвращает активную или удалённую операцию по идентификатору (или `null`, если не найдена). */
    suspend fun getTransactionById(id: String): Transaction? = null

    /** Загружает первую страницу операций конкретного счёта от новых к старым. */
    suspend fun getAccountTransactionsPage(accountId: String, limit: Int): List<Transaction> =
        getTransactionsByAccountId(accountId, limit)

    /** Загружает следующую страницу операций счёта строго до курсора ([beforeDateTime], [beforeId]). */
    suspend fun getAccountTransactionsBefore(
        accountId: String,
        beforeDateTime: Long,
        beforeId: String,
        limit: Int,
    ): List<Transaction> = emptyList()
    suspend fun addTransaction(transaction: Transaction): Outcome<TransactionError, Long>
    suspend fun getTransactionsByAccountId(accountId: String, limit: Int = 10): List<Transaction>

    /**
     * Возвращает поток сводных сумм доходов и расходов за период по всем счетам.
     * Переводы между счетами исключаются из сводки.
     *
     * @param startTime Начало периода в миллисекундах включительно.
     * @param endTime Конец периода в миллисекундах (полуинтервал `[startTime, endTime)`).
     */
    fun getMonthlySummary(startTime: Long, endTime: Long): Flow<MonthlySummary>
    fun getMonthlySummaryByAccountId(accountId: String, startTime: Long, endTime: Long): Flow<MonthlySummary>
    suspend fun updateTransaction(transaction: Transaction): Outcome<TransactionError, Unit>

    /**
     * Помещает операцию в корзину (мягкое удаление `isDeleted = true`, `deletedAt = now`)
     * и атомарно откатывает её влияние на баланс счёта.
     *
     * @param id Идентификатор удаляемой операции.
     */
    suspend fun deleteTransaction(id: String): Outcome<TransactionError, Unit>

    /**
     * Восстанавливает операцию из корзины и повторно применяет её влияние на баланс счёта.
     *
     * @param id Идентификатор восстанавливаемой операции.
     */
    suspend fun restoreTransaction(id: String): Outcome<TransactionError, Unit>

    /**
     * Безвозвратно удаляет операцию из БД без влияния на текущий баланс счетов.
     *
     * @param id Идентификатор очищаемой операции.
     */
    suspend fun purgeTransaction(id: String): Outcome<TransactionError, Unit>
    suspend fun purgeAllDeletedTransactions()

    /** Возвращает поток вручную удалённых операций для экрана корзины. */
    fun getDeletedTransactions(): Flow<List<Transaction>>

    /**
     * Реактивный поток последних операций по конкретному счёту.
     *
     * @param accountId Идентификатор счёта.
     * @param limit Максимальное количество записей (по умолчанию 30).
     */
    fun observeTransactionsByAccountId(accountId: String, limit: Int = 30): Flow<List<Transaction>>

    /**
     * Реактивный поток активных (не удалённых) операций за интервал дат.
     *
     * @param startTime Начало периода в миллисекундах включительно.
     * @param endTime Конец периода в миллисекундах (полуинтервал `[startTime, endTime)`).
     */
    fun observeTransactionsInRange(startTime: Long, endTime: Long): Flow<List<Transaction>>

    /**
     * Реактивный поток активных операций конкретной категории за интервал дат.
     *
     * @param categoryId Идентификатор категории.
     * @param startTime Начало периода в миллисекундах включительно.
     * @param endTime Конец периода в миллисекундах (полуинтервал `[startTime, endTime)`).
     */
    fun observeTransactionsByCategoryIdByRange(
        categoryId: String,
        startTime: Long,
        endTime: Long,
    ): Flow<List<Transaction>>

    /** Возвращает карту "ID категории -> количество операций за период начиная с [sinceTime]". */
    fun observeCategoryUsageCounts(sinceTime: Long): Flow<Map<String, Int>>

    /** Возвращает количество активных операций. */
    fun observeActiveTransactionCount(): Flow<Int> = flowOf(0)

    /** Возвращает количество активных операций в полуинтервале `[startTime, endTime)`. */
    fun observeActiveTransactionCountInRange(startTime: Long, endTime: Long): Flow<Int> = flowOf(0)
}