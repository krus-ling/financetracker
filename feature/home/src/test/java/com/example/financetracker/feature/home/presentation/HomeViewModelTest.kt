package com.example.financetracker.feature.home.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionError
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.home.testing.FakeAccountRepository
import com.example.financetracker.feature.home.testing.FakeCategoryRepository
import com.example.financetracker.feature.home.testing.FakeKeywordRepository
import com.example.financetracker.feature.home.testing.FakeTextEmbedder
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
 * Юнит-тесты ViewModel главного экрана [HomeViewModel] с использованием [FakeAccountRepository],
 * [FakeTransactionRepository], [FakeCategoryRepository], [FakeKeywordRepository] и библиотеки Turbine.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var accountRepository: FakeAccountRepository
    private lateinit var transactionRepository: FakeTransactionRepository
    private lateinit var categoryRepository: FakeCategoryRepository
    private lateinit var keywordRepository: FakeKeywordRepository
    private lateinit var textEmbedder: FakeTextEmbedder

    @Before
    fun setUp() {
        accountRepository = FakeAccountRepository()
        transactionRepository = FakeTransactionRepository()
        categoryRepository = FakeCategoryRepository()
        keywordRepository = FakeKeywordRepository()
        textEmbedder = FakeTextEmbedder()
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle()
    ): HomeViewModel = HomeViewModel(
        accountRepository = accountRepository,
        transactionRepository = transactionRepository,
        categoryRepository = categoryRepository,
        keywordRepository = keywordRepository,
        textEmbedder = textEmbedder,
        savedStateHandle = savedStateHandle,
        ioDispatcher = mainDispatcherRule.testDispatcher,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
    )

    /**
     * Проверяет первичную загрузку [HomeUiState]: расчет общего баланса, доходов/расходов за месяц
     * и фоновый прогрев модели On-Device эмбеддера.
     */
    @Test
    fun uiState_loadsInitialDataComputesTotalBalanceAndWarmsUpEmbedder() =
        runTest(mainDispatcherRule.testDispatcher) {
            accountRepository.setAccounts(
                listOf(
                    Account(id = "1", name = "Карта", balance = Money(100_000_20L)),
                    Account(id = "2", name = "Наличные", balance = Money(50_000_30L)),
                )
            )
            transactionRepository.setMonthlySummary(
                MonthlySummary(income = Money(80_000_00L), expense = Money(25_000_00L))
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction(
                        id = "10",
                        amount = Money(1_500_00L),
                        categoryId = "1",
                        accountId = "1",
                        type = TransactionType.EXPENSE,
                        dateTime = System.currentTimeMillis(),
                        note = "Обед"
                    )
                )
            )

            val viewModel = createViewModel()

            viewModel.uiState.test {
                val initial = awaitItem()
                assertTrue(initial.isLoading)

                advanceUntilIdle()
                val loaded = expectMostRecentItem()

                assertFalse(loaded.isLoading)
                assertEquals(2, loaded.accounts.size)
                assertEquals(Money(150_000_50L), loaded.totalBalance)
                assertEquals(Money(80_000_00L), loaded.monthlyIncome)
                assertEquals(Money(25_000_00L), loaded.monthlyExpense)
                assertEquals(1, loaded.groupedDays.size)
                assertTrue(textEmbedder.wasWarmedUp)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет постраничную пагинацию истории: увеличение лимита с 30 до 60 и остановку при исчерпании списка.
     */
    @Test
    fun loadMoreTransactions_increasesLimitFrom30To60AndStopsWhenNoMore() =
        runTest(mainDispatcherRule.testDispatcher) {
            val transactionsList = (1..35).map { index ->
                Transaction(
                    id = "$index",
                    amount = Money.ofMajor(100),
                    categoryId = "1",
                    accountId = "1",
                    type = TransactionType.EXPENSE,
                    dateTime = System.currentTimeMillis() - index * 1000L
                )
            }
            transactionRepository.setTransactions(transactionsList)

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state1 = expectMostRecentItem()
                assertEquals(30, state1.recentTransaction.size)
                assertTrue(state1.hasMoreTransactions)
                assertEquals(listOf(30), transactionRepository.requestedLimits)

                viewModel.loadMoreTransactions()
                advanceUntilIdle()

                val state2 = expectMostRecentItem()
                assertEquals(35, state2.recentTransaction.size)
                assertFalse(state2.hasMoreTransactions)
                assertEquals(listOf(30, 60), transactionRepository.requestedLimits)

                viewModel.loadMoreTransactions()
                advanceUntilIdle()

                assertEquals(listOf(30, 60), transactionRepository.requestedLimits)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет валидацию отсутствия активных счетов при создании операции ([UiError.AccountRequired]).
     */
    @Test
    fun addTransaction_withoutAccounts_setsAccountRequiredError() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                accountRepository.setAccounts(emptyList())
                advanceUntilIdle()

                viewModel.addTransaction(
                    amount = Money.ofMajor(500),
                    categoryId = "1",
                    type = TransactionType.EXPENSE,
                    note = ""
                )
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals(UiError.AccountRequired, state.error)
                assertTrue(transactionRepository.addedTransactions.isEmpty())

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет валидацию перевода без указания счёта зачисления ([UiError.TargetAccountRequired]).
     */
    @Test
    fun addTransaction_transferWithoutTargetAccount_setsTargetAccountRequiredError() =
        runTest(mainDispatcherRule.testDispatcher) {
            accountRepository.setAccounts(
                listOf(Account(id = "1", name = "Карта", balance = Money.ofMajor(1000)))
            )
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.addTransaction(
                    amount = Money.ofMajor(500),
                    categoryId = null,
                    type = TransactionType.TRANSFER,
                    note = "",
                    accountId = "1",
                    targetAccountId = null
                )
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals(UiError.TargetAccountRequired, state.error)
                assertTrue(transactionRepository.addedTransactions.isEmpty())

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет трансляцию ошибок [TransactionError] в [UiError], их очистку и инкремент ревизии только при успехе.
     */
    @Test
    fun transactionMutations_mapOutcomeFailureToUiErrorAndIncrementRevisionOnlyOnSuccess() =
        runTest(mainDispatcherRule.testDispatcher) {
            accountRepository.setAccounts(
                listOf(Account(id = "1", name = "Карта", balance = Money.ofMajor(1000)))
            )
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                transactionRepository.nextError = TransactionError.SameAccountTransfer
                viewModel.addTransaction(
                    amount = Money.ofMajor(500),
                    categoryId = null,
                    type = TransactionType.TRANSFER,
                    note = "",
                    accountId = "1",
                    targetAccountId = "1"
                )
                advanceUntilIdle()

                val state1 = expectMostRecentItem()
                assertEquals(UiError.SameAccountTransfer, state1.error)

                viewModel.clearError()
                advanceUntilIdle()

                val state2 = expectMostRecentItem()
                assertNull(state2.error)

                transactionRepository.nextError = TransactionError.NotFound
                viewModel.deleteTransaction("1")
                advanceUntilIdle()

                val state3 = expectMostRecentItem()
                assertEquals(UiError.TransactionNotFound, state3.error)
                assertEquals(0, state3.transactionRevision)

                transactionRepository.nextError = null
                viewModel.deleteTransaction("1")
                advanceUntilIdle()

                val state4 = expectMostRecentItem()
                assertEquals(1, state4.transactionRevision)

                val sampleTx = Transaction(
                    id = "1",
                    amount = Money.ZERO,
                    categoryId = "1",
                    accountId = "1",
                    type = TransactionType.EXPENSE,
                    dateTime = System.currentTimeMillis()
                )
                transactionRepository.nextError = TransactionError.InvalidAmount
                viewModel.updateTransaction(sampleTx)
                advanceUntilIdle()

                val state5 = expectMostRecentItem()
                assertEquals(UiError.InvalidAmount, state5.error)
                assertEquals(1, state5.transactionRevision)

                transactionRepository.nextError = null
                viewModel.updateTransaction(sampleTx.copy(amount = Money.ofMajor(100)))
                advanceUntilIdle()

                val state6 = expectMostRecentItem()
                assertEquals(2, state6.transactionRevision)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет безопасный перехват случайных асинхронных исключений с трансляцией в [UiError.UnknownError].
     */
    @Test
    fun unexpectedRepositoryException_mapsToUnknownErrorWithoutCrash() =
        runTest(mainDispatcherRule.testDispatcher) {
            accountRepository.setAccounts(
                listOf(Account(id = "1", name = "Карта", balance = Money.ofMajor(1000)))
            )
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                transactionRepository.exceptionToThrow = IllegalStateException("SQLite disk I/O error")
                viewModel.addTransaction(
                    amount = Money.ofMajor(500),
                    categoryId = "1",
                    type = TransactionType.EXPENSE,
                    note = "",
                    accountId = "1"
                )
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals(UiError.UnknownError, state.error)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет переключение видимости балансов и ее персистентность в [SavedStateHandle].
     */
    @Test
    fun toggleBalanceVisibility_updatesStateAndPersistsInSavedStateHandle() =
        runTest(mainDispatcherRule.testDispatcher) {
            val handle = SavedStateHandle()
            val viewModel = createViewModel(handle)

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state1 = expectMostRecentItem()
                assertFalse(state1.isBalanceHidden)

                viewModel.toggleBalanceVisibility()
                advanceUntilIdle()

                val state2 = expectMostRecentItem()
                assertTrue(state2.isBalanceHidden)
                assertEquals(true, handle.get<Boolean>("is_balance_hidden"))

                viewModel.toggleBalanceVisibility()
                advanceUntilIdle()

                val state3 = expectMostRecentItem()
                assertFalse(state3.isBalanceHidden)

                cancelAndIgnoreRemainingEvents()
            }
        }
}
