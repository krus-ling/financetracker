package com.example.financetracker.feature.home.presentation.accountdetail

import app.cash.turbine.test
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.home.testing.FakeAccountRepository
import com.example.financetracker.feature.home.testing.FakeCategoryRepository
import com.example.financetracker.feature.home.testing.FakeTransactionRepository
import com.example.financetracker.feature.home.testing.MainDispatcherRule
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
 * Юнит-тесты [AccountDetailViewModel] с использованием [FakeAccountRepository],
 * [FakeTransactionRepository], [FakeCategoryRepository], [MainDispatcherRule] и Turbine.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountDetailViewModelTest {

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

    private fun createViewModel(accountId: String): AccountDetailViewModel = AccountDetailViewModel(
        accountId = accountId,
        accountRepository = accountRepository,
        transactionRepository = transactionRepository,
        categoryRepository = categoryRepository,
        defaultDispatcher = mainDispatcherRule.testDispatcher
    )

    /**
     * Проверяет первичную загрузку [AccountDetailUiState]: получение счёта по accountId,
     * объединение всех счетов, категорий, сгруппированных транзакций и месячной сводки.
     */
    @Test
    fun uiState_loadsActiveAccountGroupedTransactionsAndMonthlySummary() =
        runTest(mainDispatcherRule.testDispatcher) {
            val account1 = Account(id = "acc1", name = "Карта", balance = Money.ofMajor(1000))
            val account2 = Account(id = "acc2", name = "Наличные", balance = Money.ofMajor(500))
            accountRepository.setAccounts(listOf(account1, account2))

            val tx1 = Transaction(id = "tx1", amount = Money.ofMajor(100), categoryId = "cat1", accountId = "acc1", type = TransactionType.EXPENSE, dateTime = System.currentTimeMillis())
            val tx2 = Transaction(id = "tx2", amount = Money.ofMajor(200), categoryId = "", accountId = "acc2", targetAccountId = "acc1", type = TransactionType.TRANSFER, dateTime = System.currentTimeMillis() - 1000)
            val txOther = Transaction(id = "tx3", amount = Money.ofMajor(500), categoryId = "cat1", accountId = "acc2", type = TransactionType.EXPENSE, dateTime = System.currentTimeMillis())
            transactionRepository.setTransactions(listOf(tx1, tx2, txOther))

            val category = Category(id = "cat1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_food")
            categoryRepository.setCategories(listOf(category))

            val summary = MonthlySummary(income = Money.ofMajor(200), expense = Money.ofMajor(100))
            transactionRepository.setMonthlySummary(summary)

            val viewModel = createViewModel("acc1")

            viewModel.uiState.test {
                val initial = awaitItem()
                assertTrue(initial.isLoading)

                advanceUntilIdle()
                val loaded = expectMostRecentItem()

                assertFalse(loaded.isLoading)
                assertEquals("acc1", loaded.account?.id)
                assertEquals(2, loaded.allAccounts.size)
                assertEquals(1, loaded.categories.size)
                assertEquals(1, loaded.groupedDays.size)
                assertEquals(2, loaded.groupedDays.first().transactions.size)
                assertEquals(summary, loaded.monthlySummary)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет, что для счёта из корзины (isDeleted = true) месячная сводка обнуляется до MonthlySummary() / Money.ZERO.
     */
    @Test
    fun uiState_deletedAccount_resetsMonthlySummaryToZero() =
        runTest(mainDispatcherRule.testDispatcher) {
            val deletedAccount = Account(id = "acc_deleted", name = "Старый счёт", balance = Money.ofMajor(500), isDeleted = true)
            accountRepository.setDeletedAccounts(listOf(deletedAccount))

            transactionRepository.setMonthlySummary(
                MonthlySummary(income = Money.ofMajor(1000), expense = Money.ofMajor(500))
            )

            val viewModel = createViewModel("acc_deleted")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val loaded = expectMostRecentItem()
                assertFalse(loaded.isLoading)
                assertEquals("acc_deleted", loaded.account?.id)
                assertTrue(loaded.account?.isDeleted == true)
                assertEquals(MonthlySummary(), loaded.monthlySummary)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет, что при передаче несуществующего accountId ("999") после окончания загрузки account == null.
     */
    @Test
    fun uiState_unknownAccountId_emitsNullAccountAfterLoad() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel("999")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val loaded = expectMostRecentItem()
                assertFalse(loaded.isLoading)
                assertNull(loaded.account)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет keyset-подгрузку операций конкретного счёта:
     * первая страница 30 записей, дозагрузка строго по курсору последней строки и остановка при исчерпании списка.
     */
    @Test
    fun loadMoreTransactions_usesKeysetCursorAndStopsWhenNoMore() =
        runTest(mainDispatcherRule.testDispatcher) {
            val account = Account(id = "acc1", name = "Карта", balance = Money.ofMajor(1000))
            accountRepository.setAccounts(listOf(account))

            val baseTime = System.currentTimeMillis()
            val transactionsList = (1..35).map { index ->
                Transaction(
                    id = "$index",
                    amount = Money.ofMajor(100),
                    categoryId = "cat1",
                    accountId = "acc1",
                    type = TransactionType.EXPENSE,
                    dateTime = baseTime - index * 1000L
                )
            }
            transactionRepository.setTransactions(transactionsList)

            val viewModel = createViewModel("acc1")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state1 = expectMostRecentItem()
                assertTrue(state1.hasMoreTransactions)
                assertEquals(listOf(30), transactionRepository.requestedLimits)
                assertTrue(transactionRepository.requestedCursors.isEmpty())

                viewModel.loadMoreTransactions()
                advanceUntilIdle()

                val state2 = expectMostRecentItem()
                assertFalse(state2.hasMoreTransactions)
                assertEquals(listOf(30), transactionRepository.requestedLimits)
                assertEquals(listOf((baseTime - 30 * 1000L) to "30"), transactionRepository.requestedCursors)
                assertEquals(35, state2.groupedDays.sumOf { it.transactions.size })

                viewModel.loadMoreTransactions()
                advanceUntilIdle()

                assertEquals(1, transactionRepository.requestedCursors.size)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет вызовы операций над счётом (updateAccount, setDefaultAccount, deleteAccount)
     * и их регистрацию в репозитории.
     */
    @Test
    fun accountActions_updateSetDefaultAndDeleteUpdateRepository() =
        runTest(mainDispatcherRule.testDispatcher) {
            val account = Account(id = "acc1", name = "Карта", balance = Money.ofMajor(1000))
            accountRepository.setAccounts(listOf(account))

            val viewModel = createViewModel("acc1")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val updatedAccount = account.copy(name = "Основная карта")
                viewModel.updateAccount(updatedAccount)
                advanceUntilIdle()

                assertEquals("Основная карта", accountRepository.updatedAccounts.first().name)

                viewModel.setDefaultAccount(true)
                advanceUntilIdle()

                val stateWithDefault = expectMostRecentItem()
                assertTrue(stateWithDefault.account?.isDefault == true)

                viewModel.deleteAccount(deleteTransactions = true)
                advanceUntilIdle()

                assertTrue(accountRepository.deletedAccountIds.contains("acc1"))

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет сохранение нового ключа иконки с цветами в репозитории и его появление в состоянии экрана.
     */
    @Test
    fun updateAccount_persistsUpdatedIconRes() = runTest(mainDispatcherRule.testDispatcher) {
        val account = Account(id = "acc1", name = "Карта", balance = Money.ofMajor(1_000), iconRes = null)
        accountRepository.setAccounts(listOf(account))
        val viewModel = createViewModel("acc1")

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()
            val loaded = expectMostRecentItem()
            assertFalse(loaded.isLoading)
            val loadedAccount = checkNotNull(loaded.account)
            assertNull(loadedAccount.iconRes)

            val iconRes = "ic_account_wallet|0F5C4A|FFFFFF"
            viewModel.updateAccount(loadedAccount.copy(iconRes = iconRes))
            advanceUntilIdle()

            assertEquals(iconRes, accountRepository.updatedAccounts.last().iconRes)
            assertEquals(iconRes, expectMostRecentItem().account?.iconRes)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Проверяет перехват асинхронных сбоев (exceptionToThrow) с установкой [UiError.UnknownError]
     * и сброс ошибки через [AccountDetailViewModel.clearError].
     */
    @Test
    fun unexpectedException_setsUnknownErrorAndClearErrorResetsIt() =
        runTest(mainDispatcherRule.testDispatcher) {
            val account = Account(id = "acc1", name = "Карта", balance = Money.ofMajor(1000))
            accountRepository.setAccounts(listOf(account))

            val viewModel = createViewModel("acc1")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                accountRepository.exceptionToThrow = IllegalStateException("Database error")
                viewModel.deleteAccount()
                advanceUntilIdle()

                val stateWithError = expectMostRecentItem()
                assertEquals(UiError.UnknownError, stateWithError.error)

                viewModel.clearError()
                advanceUntilIdle()

                val stateAfterClear = expectMostRecentItem()
                assertNull(stateAfterClear.error)

                cancelAndIgnoreRemainingEvents()
            }
        }
}
