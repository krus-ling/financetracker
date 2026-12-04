package com.example.financetracker.core.database

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.financetracker.core.database.entity.AccountEntity
import com.example.financetracker.core.database.entity.CategoryEntity
import com.example.financetracker.core.database.repository.AccountRepositoryImpl
import com.example.financetracker.core.database.repository.TransactionRepositoryImpl
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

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
                balance = 10_000.0
            )
        )
        accountBId = db.accountDao().insertAccount(
            AccountEntity(
                name = "Счёт Б",
                balance = 5_000.0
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

    @Test
    fun updateTransaction_changeAmountAndAccountAndType_recalculatesBalances() = runBlocking {
        // 1. Создаём и добавляем исходный расход 500.0 на Счёт А
        val initialTx = Transaction(
            id = "0",
            amount = 500.0,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val insertedId = transactionRepo.addTransaction(initialTx)

        // Проверяем, что на Счёте А осталось 9 500.0 (из начальных 10 000.0)
        val balanceAAfterExpense = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(9500.0, balanceAAfterExpense ?: 0.0, 0.001)

        // 2. Обновляем операцию: меняем на доход 1000.0 на Счёт Б
        val updatedTx = Transaction(
            id = insertedId.toString(),
            amount = 1000.0,
            type = TransactionType.INCOME,
            categoryId = incomeCategoryId.toString(),
            accountId = accountBId.toString(),
            dateTime = System.currentTimeMillis()
        )
        transactionRepo.updateTransaction(updatedTx)

        // 3. Проверяем балансы обоих счетов
        val finalBalanceA = accountRepo.getAccountById(accountAId)?.balance
        val finalBalanceB = accountRepo.getAccountById(accountBId)?.balance

        // Счёт А должен вернуть свои 10 000.0 (так как расход отменился)
        assertEquals(10_000.0, finalBalanceA ?: 0.0, 0.001)

        // Счёт Б должен стать 6 000.0 (5 000.0 начальный + 1 000.0 доход)
        assertEquals(6_000.0, finalBalanceB ?: 0.0, 0.001)
    }

    @Test
    fun updateTransaction_expenseToTransferAndBack_clearsUnusedFieldsAndUpdatesBothAccounts() = runBlocking {
        // 1. Создаём и добавляем исходный расход 500.0 на Счёт А
        val initialTx = Transaction(
            id = "0",
            amount = 500.0,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val insertedId = transactionRepo.addTransaction(initialTx)

        // 2. Обновляем на перевод 1200.0 с А на Б
        val transferTx = Transaction(
            id = insertedId.toString(),
            amount = 1200.0,
            type = TransactionType.TRANSFER,
            categoryId = "",
            accountId = accountAId.toString(),
            targetAccountId = accountBId.toString(),
            dateTime = System.currentTimeMillis()
        )
        transactionRepo.updateTransaction(transferTx)

        // Проверяем балансы: А = 8 800.0, Б = 6 200.0
        val balanceA1 = accountRepo.getAccountById(accountAId)?.balance
        val balanceB1 = accountRepo.getAccountById(accountBId)?.balance
        assertEquals(8800.0, balanceA1 ?: 0.0, 0.001)
        assertEquals(6200.0, balanceB1 ?: 0.0, 0.001)

        // Проверяем, что в сущности БД categoryId == null
        val transferEntity = db.transactionDao().getTransactionById(insertedId)
        assertNull(transferEntity?.categoryId)

        // 3. Обновляем обратно на расход 300.0 на Счёте Б
        val expenseTx = Transaction(
            id = insertedId.toString(),
            amount = 300.0,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountBId.toString(),
            targetAccountId = null,
            dateTime = System.currentTimeMillis()
        )
        transactionRepo.updateTransaction(expenseTx)

        // Проверяем балансы: А = 10 000.0 (вернулся к началу), Б = 4 700.0
        val balanceA2 = accountRepo.getAccountById(accountAId)?.balance
        val balanceB2 = accountRepo.getAccountById(accountBId)?.balance
        assertEquals(10_000.0, balanceA2 ?: 0.0, 0.001)
        assertEquals(4700.0, balanceB2 ?: 0.0, 0.001)

        // Проверяем, что в сущности БД targetAccountId == null
        val expenseEntity = db.transactionDao().getTransactionById(insertedId)
        assertNull(expenseEntity?.targetAccountId)
    }

    @Test
    fun deleteAndRestoreTransaction_rollsBackAndReappliesBalanceWithoutDoubleApply() = runBlocking {
        // 1. Создаём расход 400.0 на Счёт А
        val initialTx = Transaction(
            id = "0",
            amount = 400.0,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val insertedId = transactionRepo.addTransaction(initialTx)
        val txIdStr = insertedId.toString()

        // Проверяем баланс Счёта А = 9 600.0
        val balance1 = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(9600.0, balance1 ?: 0.0, 0.001)

        // 2. Вызываем deleteTransaction дважды подряд
        transactionRepo.deleteTransaction(txIdStr)
        transactionRepo.deleteTransaction(txIdStr)

        // Баланс А должен стать ровно 10 000.0 (идемпотентность: не 10 400.0!)
        val balanceAfterDelete = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(10_000.0, balanceAfterDelete ?: 0.0, 0.001)

        // Операция должна появиться в корзине
        val deletedTransactions1 = transactionRepo.getDeletedTransactions().first()
        assertTrue(deletedTransactions1.any { it.id == txIdStr })

        // 3. Восстановление операции
        val restoreSuccess1 = transactionRepo.restoreTransaction(txIdStr)
        assertTrue(restoreSuccess1)

        // Баланс А снова 9 600.0
        val balanceAfterRestore = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(9600.0, balanceAfterRestore ?: 0.0, 0.001)

        // Корзина больше не содержит эту операцию
        val deletedTransactions2 = transactionRepo.getDeletedTransactions().first()
        assertTrue(deletedTransactions2.none { it.id == txIdStr })

        // 4. Повторное восстановление должно вернуть false
        val restoreSuccess2 = transactionRepo.restoreTransaction(txIdStr)
        assertFalse(restoreSuccess2)
    }

    @Test
    fun restoreAccount_doesNotResurrectManuallyDeletedTransaction() = runBlocking {
        val tx1 = Transaction(
            id = "0",
            amount = 300.0,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val tx1Id = transactionRepo.addTransaction(tx1)

        val tx2 = Transaction(
            id = "0",
            amount = 700.0,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val tx2Id = transactionRepo.addTransaction(tx2)

        // Проверяем начальный баланс А = 10 000 - 300 - 700 = 9 000.0
        val balance1 = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(9000.0, balance1 ?: 0.0, 0.001)

        // 2. Вручную удаляем tx1 в корзину
        transactionRepo.deleteTransaction(tx1Id.toString())

        // Баланс А становиться 9 300.0 (300 отменилось)
        val balanceAfterTx1Delete = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(9300.0, balanceAfterTx1Delete ?: 0.0, 0.001)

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

        // Баланс Счёта А остался 9 300.0
        val finalBalanceA = accountRepo.getAccountById(accountAId.toString())?.balance
        assertEquals(9300.0, finalBalanceA ?: 0.0, 0.001)
    }

    @Test
    fun purgeTransaction_deletesRowWithoutChangingBalance() = runBlocking {
        // 1. Создаём расход 300.0 на Счёт А
        val tx = Transaction(
            id = "0",
            amount = 300.0,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategoryId.toString(),
            accountId = accountAId.toString(),
            dateTime = System.currentTimeMillis()
        )
        val txId = transactionRepo.addTransaction(tx)
        val txIdStr = txId.toString()

        // 2. Мягко удаляем операцию в корзину
        transactionRepo.deleteTransaction(txIdStr)

        // Проверяем, что баланс откатился обратно к 10 000.0
        val balanceAfterDelete = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(10_000.0, balanceAfterDelete ?: 0.0, 0.001)

        // 3. Полностью удаляем (очищаем/purge) операцию из БД
        transactionRepo.purgeTransaction(txIdStr)

        // 4. Проверяем:
        // Запись физически больше не существует в БД (вернёт null)
        val purgedEntity = db.transactionDao().getTransactionById(txId)
        assertNull(purgedEntity)

        // Баланс Счёта А остался 10 000.0 (не изменился повторно)
        val balanceAfterPurge = accountRepo.getAccountById(accountAId)?.balance
        assertEquals(10000.0, balanceAfterPurge ?: 0.0, 0.001)
    }

    @Test
    fun restoreTransaction_whenAccountInTrash_restoresAndRecalculatesBalance() = runBlocking {
        val txId = transactionRepo.addTransaction(
            Transaction(
                id = "0",
                amount = 300.0,
                type = TransactionType.EXPENSE,
                categoryId = expenseCategoryId.toString(),
                accountId = accountAId.toString(),
                dateTime = System.currentTimeMillis()
            )
        )
        // Удаляем Счёт А без удаления операций (баланс 9 700)
        accountRepo.deleteAccount(accountAId.toString(), deleteTransactions = false)

        // Удаляем операцию вручную -> баланс счёта в корзине становится 10 000
        transactionRepo.deleteTransaction(txId.toString())
        assertEquals(10_000.0, accountRepo.getAccountById(accountAId)?.balance ?: 0.0, 0.001)

        // Восстанавливаем операцию -> разрешено, баланс снова 9 700
        val restored = transactionRepo.restoreTransaction(txId.toString())
        assertTrue(restored)
        assertEquals(9_700.0, accountRepo.getAccountById(accountAId)?.balance ?: 0.0, 0.001)
    }

    @Test
    fun purgeAccount_savesNameSnapshot_deletesHiddenOnly_andKeepsTransferBalanceAccurate() = runBlocking {
        val activeExpenseId = transactionRepo.addTransaction(
            Transaction(
                id = "0",
                amount = 500.0,
                type = TransactionType.EXPENSE,
                categoryId = expenseCategoryId.toString(),
                accountId = accountAId.toString(),
                dateTime = System.currentTimeMillis()
            )
        )
        val transferId = transactionRepo.addTransaction(
            Transaction(
                id = "0",
                amount = 1_000.0,
                type = TransactionType.TRANSFER,
                categoryId = "",
                accountId = accountAId.toString(),
                targetAccountId = accountBId.toString(),
                dateTime = System.currentTimeMillis()
            )
        )
        // Скрытая вместе со счётом операция (isDeleted = true, deletedAt = null)
        val hiddenId = db.transactionDao().insertTransaction(
            com.example.financetracker.core.database.entity.TransactionEntity(
                accountId = accountAId,
                categoryId = expenseCategoryId,
                amount = 200.0,
                type = TransactionType.EXPENSE,
                isDeleted = true,
                deletedAt = null
            )
        )
        // Баланс живого Счёта Б = 5 000 + 1 000 = 6 000
        assertEquals(6_000.0, accountRepo.getAccountById(accountBId)?.balance ?: 0.0, 0.001)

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
        transactionRepo.deleteTransaction(transferId.toString())
        assertEquals(5_000.0, accountRepo.getAccountById(accountBId)?.balance ?: 0.0, 0.001)

        assertTrue(transactionRepo.restoreTransaction(transferId.toString()))
        assertEquals(6_000.0, accountRepo.getAccountById(accountBId)?.balance ?: 0.0, 0.001)
    }

    @After
    fun tearDown() {
        db.close()
    }
}