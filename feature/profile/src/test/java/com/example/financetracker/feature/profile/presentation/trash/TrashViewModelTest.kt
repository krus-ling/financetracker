package com.example.financetracker.feature.profile.presentation.trash

import app.cash.turbine.test
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionError
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.profile.testing.FakeAccountRepository
import com.example.financetracker.feature.profile.testing.FakeCategoryRepository
import com.example.financetracker.feature.profile.testing.FakeTransactionRepository
import com.example.financetracker.feature.profile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Юнит-тесты ViewModel корзины [TrashViewModel] с использованием [FakeAccountRepository],
 * [FakeTransactionRepository], [FakeCategoryRepository], [MainDispatcherRule] и Turbine.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrashViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var accountRepository: FakeAccountRepository
    private lateinit var transactionRepository: FakeTransactionRepository
    private lateinit var categoryRepository: FakeCategoryRepository

    @Before
    fun setUp() {
        accountRepository = FakeAccountRepository()
        transactionRepository = FakeTransactionRepository()
        categoryRepository = FakeCategoryRepository()
    }

    private fun createViewModel(): TrashViewModel = TrashViewModel(
        accountRepository = accountRepository,
        transactionRepository = transactionRepository,
        categoryRepository = categoryRepository
    )

    /**
     * Проверяет загрузку корзины: смену isLoading с true на false, получение удаленных счетов и операций,
     * а также объединение активных и удаленных счетов в allAccounts.
     */
    @Test
    fun uiState_loadsDeletedItemsAndCombinesAllAccounts() =
        runTest(mainDispatcherRule.testDispatcher) {
            val activeAccount = Account(id = "acc1", name = "Карта", balance = Money.ofMajor(1000))
            val deletedAccount = Account(id = "acc2", name = "Наличные", balance = Money.ofMajor(500), isDeleted = true)
            accountRepository.setAccounts(listOf(activeAccount))
            accountRepository.setDeletedAccounts(listOf(deletedAccount))

            val deletedTx = Transaction(
                id = "tx1",
                amount = Money.ofMajor(200),
                type = TransactionType.EXPENSE,
                categoryId = "cat1",
                accountId = "acc1",
                dateTime = System.currentTimeMillis(),
                isDeleted = true
            )
            transactionRepository.setDeletedTransactions(listOf(deletedTx))

            val category = Category(id = "cat1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_food")
            categoryRepository.setCategories(listOf(category))

            val viewModel = createViewModel()

            viewModel.uiState.test {
                val initial = awaitItem()
                assertTrue(initial.isLoading)

                advanceUntilIdle()
                val loaded = expectMostRecentItem()

                assertFalse(loaded.isLoading)
                assertEquals(1, loaded.deletedAccounts.size)
                assertEquals("acc2", loaded.deletedAccounts.first().id)
                assertEquals(1, loaded.deletedTransactions.size)
                assertEquals("tx1", loaded.deletedTransactions.first().id)
                assertEquals(2, loaded.allAccounts.size)
                assertEquals(1, loaded.categories.size)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет восстановление (restoreAccount), безвозвратное удаление одного счёта (purgeAccount)
     * и очистку всей корзины счетов (purgeAllDeletedAccounts).
     */
    @Test
    fun accountActions_restorePurgeAndPurgeAllUpdateState() =
        runTest(mainDispatcherRule.testDispatcher) {
            val deletedAcc1 = Account(id = "acc1", name = "Счёт 1", balance = Money.ZERO, isDeleted = true)
            val deletedAcc2 = Account(id = "acc2", name = "Счёт 2", balance = Money.ZERO, isDeleted = true)
            accountRepository.setDeletedAccounts(listOf(deletedAcc1, deletedAcc2))

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.restoreAccount("acc1")
                advanceUntilIdle()

                val stateAfterRestore = expectMostRecentItem()
                assertEquals(1, stateAfterRestore.deletedAccounts.size)
                assertEquals("acc2", stateAfterRestore.deletedAccounts.first().id)

                viewModel.purgeAccount("acc2")
                advanceUntilIdle()

                val stateAfterPurge = expectMostRecentItem()
                assertTrue(stateAfterPurge.deletedAccounts.isEmpty())

                accountRepository.setDeletedAccounts(listOf(deletedAcc1, deletedAcc2))
                advanceUntilIdle()

                viewModel.purgeAllDeletedAccounts()
                advanceUntilIdle()

                val stateAfterPurgeAll = expectMostRecentItem()
                assertTrue(stateAfterPurgeAll.deletedAccounts.isEmpty())

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет обработку ошибок доменных операций с транзакциями через [TransactionError] и маппинг в [UiError],
     * сброс ошибки через clearError(), а также реактивное обновление списка удаленных операций при восстановлении и очистке.
     */
    @Test
    fun transactionMutations_mapOutcomeFailureToUiErrorAndUpdateState() =
        runTest(mainDispatcherRule.testDispatcher) {
            val deletedTx1 = Transaction(
                id = "tx1",
                amount = Money.ofMajor(100),
                type = TransactionType.EXPENSE,
                categoryId = "cat1",
                accountId = "acc1",
                dateTime = System.currentTimeMillis(),
                isDeleted = true
            )
            val deletedTx2 = Transaction(
                id = "tx2",
                amount = Money.ofMajor(300),
                type = TransactionType.EXPENSE,
                categoryId = "cat1",
                accountId = "acc1",
                dateTime = System.currentTimeMillis(),
                isDeleted = true
            )
            transactionRepository.setDeletedTransactions(listOf(deletedTx1, deletedTx2))

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                transactionRepository.nextError = TransactionError.SourceAccountUnavailable
                viewModel.restoreTransaction("tx1")
                advanceUntilIdle()

                val state1 = expectMostRecentItem()
                assertEquals(UiError.SourceAccountUnavailable, state1.error)

                viewModel.clearError()
                advanceUntilIdle()

                val state2 = expectMostRecentItem()
                assertNull(state2.error)

                transactionRepository.nextError = TransactionError.NotFound
                viewModel.purgeTransaction("tx99")
                advanceUntilIdle()

                val state3 = expectMostRecentItem()
                assertEquals(UiError.TransactionNotFound, state3.error)

                transactionRepository.nextError = null
                viewModel.restoreTransaction("tx1")
                advanceUntilIdle()

                val state4 = expectMostRecentItem()
                assertEquals(1, state4.deletedTransactions.size)
                assertEquals("tx2", state4.deletedTransactions.first().id)

                viewModel.purgeAllDeletedTransactions()
                advanceUntilIdle()

                val state5 = expectMostRecentItem()
                assertTrue(state5.deletedTransactions.isEmpty())

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет перехват необработанного исключения репозитория в CoroutineExceptionHandler с установкой [UiError.UnknownError].
     */
    @Test
    fun unexpectedException_setsUnknownErrorWithoutCrash() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                accountRepository.exceptionToThrow = IllegalStateException("Disk I/O error")
                viewModel.restoreAccount("acc1")
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals(UiError.UnknownError, state.error)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет, что getAccountTransactions запрашивает транзакции конкретного счёта с соблюдением лимита.
     */
    @Test
    fun getAccountTransactions_delegatesToRepository() =
        runTest(mainDispatcherRule.testDispatcher) {
            val tx1 = Transaction(id = "tx1", amount = Money.ofMajor(100), categoryId = "cat1", accountId = "acc1", type = TransactionType.EXPENSE, dateTime = 1000L)
            val tx2 = Transaction(id = "tx2", amount = Money.ofMajor(200), categoryId = "cat1", accountId = "acc2", type = TransactionType.EXPENSE, dateTime = 2000L)
            transactionRepository.setTransactions(listOf(tx1, tx2))

            val viewModel = createViewModel()

            val result = viewModel.getAccountTransactions("acc1", 10)
            assertEquals(1, result.size)
            assertEquals("tx1", result.first().id)
        }
}
