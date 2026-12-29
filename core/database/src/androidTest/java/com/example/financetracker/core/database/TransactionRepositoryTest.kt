package com.example.financetracker.core.database

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.financetracker.core.database.entity.AccountEntity
import com.example.financetracker.core.database.entity.CategoryEntity
import com.example.financetracker.core.database.entity.TransactionEntity
import com.example.financetracker.core.database.repository.AccountRepositoryImpl
import com.example.financetracker.core.database.repository.TransactionRepositoryImpl
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Outcome
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionError
import com.example.financetracker.core.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Интеграционные Android-тесты репозитория операций [TransactionRepositoryImpl] с реальной in-memory базой данных Room.
 * Проверяют атомарный пересчёт балансов в ACID-транзакциях, мягкое и безвозвратное удаление,
 * валидацию бизнес-ошибок через [Outcome] и точность расчётов копеек.
 */
@RunWith(AndroidJUnit4::class)
class TransactionRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var transactionRepo: TransactionRepositoryImpl
    private lateinit var accountRepo: AccountRepositoryImpl
    private var accountAId: Long = 0L
    private var accountBId: Long = 0L
    private var expenseCategoryId: Long = 0L
    private var incomeCategoryId: Long = 0L

    @Before
    fun setUp() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(connection: SQLiteConnection) {
                    connection.execSQL("PRAGMA foreign_keys = ON;")
                }
            })
            .build()

        transactionRepo = TransactionRepositoryImpl(db, db.transactionDao(), db.accountDao())
        accountRepo = AccountRepositoryImpl(db.accountDao(), db.transactionDao(), db)

        accountAId = db.accountDao().insertAccount(
            AccountEntity(
                name = "Счёт А",
                balance = 10_000_00L
            )
        )
        accountBId = db.accountDao().insertAccount(
            AccountEntity(
                name = "Счёт Б",
                balance = 5_000_00L
            )
        )
        expenseCategoryId = db.categoryDao().insertCategory(
            CategoryEntity(
                name = "Продукты",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_groceries"
            )
        )
        incomeCategoryId = db.categoryDao().insertCategory(
            CategoryEntity(
                name = "Зарплата",
                type = CategoryType.INCOME,
                iconRes = "ic_category_salary"
            )
        )
    }

    /**
     * Проверяет корректность откатов и повторного применения разниц балансов при редактировании операции (расход -> доход на другой счёт).
     */
    @Test
    fun updateTransaction_changeAmountAndAccountAndType_recalculatesBalances() = runBlocking {
        // 1. Создаём и добавляем исходный расход 500.00 ₽ на Счёт А
        val initialTx = Transaction(
            id = "0",
            amount = Money.ofMajor(500),
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val insertedId = (transactionRepo.addTransaction(initialTx) as Outcome.Success).data

        // Проверяем, что на Счёте А осталось 9 500.00 ₽ (из начальных 10 000.00 ₽)
        val balanceAAfterExpense = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(9500), balanceAAfterExpense)

        // 2. Обновляем операцию: меняем на доход 1000.00 ₽ на Счёт Б
        val updatedTx = Transaction(
            id = insertedId.toString(),
            amount = Money.ofMajor(1000),
            type = TransactionType.INCOME,
            categoryId = incomeCategoryId.toString(),
            accountId = accountBId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val updateResult = transactionRepo.updateTransaction(updatedTx)
        assertTrue(updateResult is Outcome.Success)

        // 3. Проверяем балансы обоих счетов
        val finalBalanceA = accountRepo.getAccountById(accountAId)?.balance
        val finalBalanceB = accountRepo.getAccountById(accountBId)?.balance

        // Счёт А должен вернуть свои 10 000.00 ₽ (так как расход отменился)
        assertEquals(Money.ofMajor(10000), finalBalanceA)

        // Счёт Б должен стать 6 000.00 ₽ (5 000.00 ₽ начальный + 1 000.00 ₽ доход)
        assertEquals(Money.ofMajor(6000), finalBalanceB)
    }

    /**
     * Проверяет очистку неиспользуемых полей (categoryId/targetAccountId) и пересчёт двух счетов при смене типа с расхода на перевод и обратно.
     */
    @Test
    fun updateTransaction_expenseToTransferAndBack_clearsUnusedFieldsAndUpdatesBothAccounts() = runBlocking {
        // 1. Создаём и добавляем исходный расход 500.00 ₽ на Счёт А
        val initialTx = Transaction(
            id = "0",
            amount = Money.ofMajor(500),
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val insertedId = (transactionRepo.addTransaction(initialTx) as Outcome.Success).data

        // 2. Обновляем на перевод 1200.00 ₽ с А на Б
        val transferTx = Transaction(
            id = insertedId.toString(),
            amount = Money.ofMajor(1200),
            type = TransactionType.TRANSFER,
            categoryId = "",
            accountId = accountAId.toString(),
            targetAccountId = accountBId.toString(),
            dateTime = System.currentTimeMillis()
        )
        assertTrue(transactionRepo.updateTransaction(transferTx) is Outcome.Success)

        // Проверяем балансы: А = 8 800.00 ₽, Б = 6 200.00 ₽
        val balanceA1 = accountRepo.getAccountById(accountAId)?.balance
        val balanceB1 = accountRepo.getAccountById(accountBId)?.balance
        assertEquals(Money.ofMajor(8800), balanceA1)
        assertEquals(Money.ofMajor(6200), balanceB1)

        // Проверяем, что в сущности БД categoryId == null
        val transferEntity = db.transactionDao().getTransactionById(insertedId)
        assertNull(transferEntity?.categoryId)

        // 3. Обновляем обратно на расход 300.00 ₽ на Счёте Б
        val expenseTx = Transaction(
            id = insertedId.toString(),
            amount = Money.ofMajor(300),
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountBId.toString(),
            targetAccountId = null,
            dateTime = System.currentTimeMillis()
        )
        assertTrue(transactionRepo.updateTransaction(expenseTx) is Outcome.Success)

        // Проверяем балансы: А = 10 000.00 ₽ (вернулся к началу), Б = 4 700.00 ₽
        val balanceA2 = accountRepo.getAccountById(accountAId)?.balance
        val balanceB2 = accountRepo.getAccountById(accountBId)?.balance
        assertEquals(Money.ofMajor(10000), balanceA2)
        assertEquals(Money.ofMajor(4700), balanceB2)

        // Проверяем, что в сущности БД targetAccountId == null
        val expenseEntity = db.transactionDao().getTransactionById(insertedId)
        assertNull(expenseEntity?.targetAccountId)
    }

    /**
     * Проверяет идемпотентность мягкого удаления в корзину и корректный возврат балансов при восстановлении операции.
     */
    @Test
    fun deleteAndRestoreTransaction_rollsBackAndReappliesBalanceWithoutDoubleApply() = runBlocking {
        // 1. Создаём расход 400.00 ₽ на Счёт А
        val initialTx = Transaction(
            id = "0",
            amount = Money.ofMajor(400),
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val insertedId = (transactionRepo.addTransaction(initialTx) as Outcome.Success).data
        val txIdStr = insertedId.toString()

        // Проверяем баланс Счёта А = 9 600.00 ₽
        val balance1 = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(9600), balance1)

        // 2. Вызываем deleteTransaction дважды подряд
        assertTrue(transactionRepo.deleteTransaction(txIdStr) is Outcome.Success)
        val secondDelete = transactionRepo.deleteTransaction(txIdStr)
        assertEquals(Outcome.Failure(TransactionError.AlreadyDeleted), secondDelete)

        // Баланс А должен стать ровно 10 000.00 ₽ (идемпотентность: не 10 400.00 ₽!)
        val balanceAfterDelete = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(10000), balanceAfterDelete)

        // Операция должна появиться в корзине
        val deletedTransactions1 = transactionRepo.getDeletedTransactions().first()
        assertTrue(deletedTransactions1.any { it.id == txIdStr })

        // 3. Восстановление операции
        val restoreResult1 = transactionRepo.restoreTransaction(txIdStr)
        assertTrue(restoreResult1 is Outcome.Success)

        // Баланс А снова 9 600.00 ₽
        val balanceAfterRestore = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(9600), balanceAfterRestore)

        // Корзина больше не содержит эту операцию
        val deletedTransactions2 = transactionRepo.getDeletedTransactions().first()
        assertTrue(deletedTransactions2.none { it.id == txIdStr })

        // 4. Повторное восстановление должно вернуть Failure(AlreadyDeleted)
        val restoreResult2 = transactionRepo.restoreTransaction(txIdStr)
        assertEquals(Outcome.Failure(TransactionError.NotFound), restoreResult2)
    }

    /**
     * Проверяет, что восстановление счёта из корзины не «воскрешает» операции, которые пользователь ранее закинул в корзину вручную.
     */
    @Test
    fun restoreAccount_doesNotResurrectManuallyDeletedTransaction() = runBlocking {
        val tx1 = Transaction(
            id = "0",
            amount = Money.ofMajor(300),
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val tx1Id = (transactionRepo.addTransaction(tx1) as Outcome.Success).data

        val tx2 = Transaction(
            id = "0",
            amount = Money.ofMajor(700),
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val tx2Id = (transactionRepo.addTransaction(tx2) as Outcome.Success).data

        // Проверяем начальный баланс А = 10 000 - 300 - 700 = 9 000.00 ₽
        val balance1 = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(9000), balance1)

        // 2. Вручную удаляем tx1 в корзину
        assertTrue(transactionRepo.deleteTransaction(tx1Id.toString()) is Outcome.Success)

        // Баланс А становится 9 300.00 ₽ (300 отменилось)
        val balanceAfterTx1Delete = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(9300), balanceAfterTx1Delete)

        // 3. Мягко удаляем Счёт А вместе с его операциями
        accountRepo.deleteAccount(accountAId.toString(), deleteTransactions = true)

        // 4. Восстанавливаем Счёт А
        accountRepo.restoreAccount(accountAId.toString())

        // 5. Проверяем результаты после восстановления счёта:
        // Активные операции счёта содержат только tx2
        val activeTransactions = transactionRepo.getTransactionsByAccountId(accountAId.toString(), 10)
        assertTrue(activeTransactions.any { it.id == tx2Id.toString() })
        assertTrue(activeTransactions.none { it.id == tx1Id.toString() })

        // Ручная операция tx1 осталась удалённой в корзине (isDeleted = true)
        val tx1Entity = db.transactionDao().getTransactionById(tx1Id)
        assertEquals(true, tx1Entity?.isDeleted)

        // Баланс Счёта А остался 9 300.00 ₽
        val finalBalanceA = accountRepo.getAccountById(accountAId.toString())?.balance
        assertEquals(Money.ofMajor(9300), finalBalanceA)
    }

    /**
     * Проверяет физическую очистку операции из БД без повторного списания или начисления денег на счёт.
     */
    @Test
    fun purgeTransaction_deletesRowWithoutChangingBalance() = runBlocking {
        // 1. Создаём расход 300.00 ₽ на Счёт А
        val tx = Transaction(
            id = "0",
            amount = Money.ofMajor(300),
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val txId = (transactionRepo.addTransaction(tx) as Outcome.Success).data
        val txIdStr = txId.toString()

        // 2. Мягко удаляем операцию в корзину
        assertTrue(transactionRepo.deleteTransaction(txIdStr) is Outcome.Success)

        // Проверяем, что баланс откатился обратно к 10 000.00 ₽
        val balanceAfterDelete = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(10000), balanceAfterDelete)

        // 3. Полностью удаляем (очищаем/purge) операцию из БД
        assertTrue(transactionRepo.purgeTransaction(txIdStr) is Outcome.Success)

        // 4. Проверяем:
        // Запись физически больше не существует в БД (вернёт null)
        val purgedEntity = db.transactionDao().getTransactionById(txId)
        assertNull(purgedEntity)

        // Баланс Счёта А остался 10 000.00 ₽ (не изменился повторно)
        val balanceAfterPurge = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(10000), balanceAfterPurge)
    }

    /**
     * Проверяет возможность восстановления операции из корзины, даже если сам счёт находится в корзине.
     */
    @Test
    fun restoreTransaction_whenAccountInTrash_restoresAndRecalculatesBalance() = runBlocking {
        val txId = (transactionRepo.addTransaction(
            Transaction(
                id = "0",
                amount = Money.ofMajor(300),
                type = TransactionType.EXPENSE,
                categoryId = expenseCategoryId.toString(),
                accountId = accountAId.toString(),
                dateTime = System.currentTimeMillis()
            )
        ) as Outcome.Success).data

        // Удаляем Счёт А без удаления операций (баланс 9 700.00 ₽)
        accountRepo.deleteAccount(accountAId.toString(), deleteTransactions = false)

        // Удаляем операцию вручную -> баланс счёта в корзине становится 10 000.00 ₽
        assertTrue(transactionRepo.deleteTransaction(txId.toString()) is Outcome.Success)
        assertEquals(Money.ofMajor(10000), accountRepo.getAccountById(accountAId)?.balance)

        // Восстанавливаем операцию -> разрешено, баланс снова 9 700.00 ₽
        val restoreResult = transactionRepo.restoreTransaction(txId.toString())
        assertTrue(restoreResult is Outcome.Success)
        assertEquals(Money.ofMajor(9700), accountRepo.getAccountById(accountAId)?.balance)
    }

    /**
     * Проверяет сохранение снимка имени счёта при окончательном удалении счёта и каскадную очистку его скрытых операций.
     */
    @Test
    fun purgeAccount_savesNameSnapshot_deletesHiddenOnly_andKeepsTransferBalanceAccurate() = runBlocking {
        val activeExpenseId = (transactionRepo.addTransaction(
            Transaction(
                id = "0",
                amount = Money.ofMajor(500),
                type = TransactionType.EXPENSE,
                categoryId = expenseCategoryId.toString(),
                accountId = accountAId.toString(),
                dateTime = System.currentTimeMillis()
            )
        ) as Outcome.Success).data

        val transferId = (transactionRepo.addTransaction(
            Transaction(
                id = "0",
                amount = Money.ofMajor(1000),
                type = TransactionType.TRANSFER,
                categoryId = "",
                accountId = accountAId.toString(),
                targetAccountId = accountBId.toString(),
                dateTime = System.currentTimeMillis()
            )
        ) as Outcome.Success).data

        // Скрытая вместе со счётом операция (isDeleted = true, deletedAt = null)
        val hiddenId = db.transactionDao().insertTransaction(
            TransactionEntity(
                accountId = accountAId,
                categoryId = expenseCategoryId,
                amount = 200_00L,
                type = TransactionType.EXPENSE,
                isDeleted = true,
                deletedAt = null
            )
        )
        // Баланс живого Счёта Б = 5 000.00 + 1 000.00 = 6 000.00 ₽
        assertEquals(Money.ofMajor(6000), accountRepo.getAccountById(accountBId)?.balance)

        // Окончательно удаляем Счёт А
        accountRepo.purgeAccount(accountAId.toString())

        // 1. Скрытая операция удалена физически
        assertNull(db.transactionDao().getTransactionById(hiddenId))

        // 2. Активный расход выжил со снимком имени и accountId == null
        val survivedExpense = db.transactionDao().getTransactionById(activeExpenseId)
        assertNull(survivedExpense?.accountId)
        assertEquals("Счёт А", survivedExpense?.accountNameSnapshot)

        // 3. Перевод выжил: accountId == null, snapshot == "Счёт А", targetAccountId == accountBId
        val survivedTransfer = db.transactionDao().getTransactionById(transferId)
        assertNull(survivedTransfer?.accountId)
        assertEquals("Счёт А", survivedTransfer?.accountNameSnapshot)
        assertEquals(accountBId, survivedTransfer?.targetAccountId)
        assertNull(survivedTransfer?.targetAccountNameSnapshot)

        // 4. Удаление и восстановление такого перевода корректно пересчитывает баланс живого Счёта Б
        assertTrue(transactionRepo.deleteTransaction(transferId.toString()) is Outcome.Success)
        assertEquals(Money.ofMajor(5000), accountRepo.getAccountById(accountBId)?.balance)

        assertTrue(transactionRepo.restoreTransaction(transferId.toString()) is Outcome.Success)
        assertEquals(Money.ofMajor(6000), accountRepo.getAccountById(accountBId)?.balance)
    }

    /**
     * Проверяет абсолютную точность суммирования копеек в Room без накопления погрешностей чисел с плавающей точкой (0.10 + 0.20 = 0.30).
     */
    @Test
    fun exactKopecksPrecisionInRoom_addingDecimalKopecks_preservesExactMinorUnits() = runBlocking {
        // Добавляем две небольшие операции с копейками: +0.10 ₽ (10 копеек) и +0.20 ₽ (20 копеек)
        val tx1 = Transaction(
            id = "0",
            amount = Money(10L), // 0.10 ₽
            type = TransactionType.INCOME,
            categoryId = incomeCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val tx2 = Transaction(
            id = "0",
            amount = Money(20L), // 0.20 ₽
            type = TransactionType.INCOME,
            categoryId = incomeCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )

        assertTrue(transactionRepo.addTransaction(tx1) is Outcome.Success)
        assertTrue(transactionRepo.addTransaction(tx2) is Outcome.Success)

        // 1. Проверяем баланс Счёта А: 10 000.00 ₽ + 0.30 ₽ = 10 000.30 ₽ (ровно 1_000_030 копеек)
        val finalBalance = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money(1_000_030L), finalBalance)

        // 2. Проверяем помесячную сводку доходов через getMonthlySummary
        val summary = transactionRepo.getMonthlySummary(0L, System.currentTimeMillis() + 86400000L).first()
        assertEquals(Money(30L), summary.income)
    }

    /**
     * Проверяет отклонение создания операции с нулевой суммой с возвратом [TransactionError.InvalidAmount] и сохранением баланса.
     */
    @Test
    fun addTransaction_withZeroAmount_returnsInvalidAmountFailureAndPreservesBalance() = runBlocking {
        val zeroTx = Transaction(
            id = "0",
            amount = Money.ZERO,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val result = transactionRepo.addTransaction(zeroTx)
        assertEquals(Outcome.Failure(TransactionError.InvalidAmount), result)

        val balance = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(10000), balance)
    }

    /**
     * Проверяет отклонение создания перевода на тот же самый счёт с возвратом [TransactionError.SameAccountTransfer].
     */
    @Test
    fun addTransaction_transferToSameAccount_returnsSameAccountTransferFailure() = runBlocking {
        val sameAccountTransferTx = Transaction(
            id = "0",
            amount = Money.ofMajor(500),
            type = TransactionType.TRANSFER,
            categoryId = "",
            accountId = accountAId.toString(),
            targetAccountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val result = transactionRepo.addTransaction(sameAccountTransferTx)
        assertEquals(Outcome.Failure(TransactionError.SameAccountTransfer), result)

        val balance = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(Money.ofMajor(10000), balance)
    }

    /**
     * Проверяет отклонение создания операции для счёта, находящегося в корзине, с возвратом [TransactionError.SourceAccountUnavailable].
     */
    @Test
    fun addTransaction_withDeletedSourceAccount_returnsSourceAccountUnavailableFailure() = runBlocking {
        // Мягко удаляем Счёт А в корзину
        accountRepo.deleteAccount(accountAId.toString(), deleteTransactions = false)

        val tx = Transaction(
            id = "0",
            amount = Money.ofMajor(500),
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val result = transactionRepo.addTransaction(tx)
        assertEquals(Outcome.Failure(TransactionError.SourceAccountUnavailable), result)
    }

    @After
    fun tearDown() {
        db.close()
    }
}
