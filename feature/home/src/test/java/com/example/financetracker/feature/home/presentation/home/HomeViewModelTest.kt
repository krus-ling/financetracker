package com.example.financetracker.feature.home.presentation.home

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionError
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.home.testing.FakeAccountRepository
import com.example.financetracker.feature.home.testing.FakeCategoryRepository
import com.example.financetracker.feature.home.testing.FakeFastInputHistoryRepository
import com.example.financetracker.feature.home.testing.FakeKeywordRepository
import com.example.financetracker.feature.home.testing.FakeTextEmbedder
import com.example.financetracker.feature.home.testing.FakeTransactionRepository
import com.example.financetracker.feature.home.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
 * [FakeTransactionRepository], [FakeCategoryRepository], [FakeKeywordRepository],
 * [FakeFastInputHistoryRepository] и библиотеки Turbine.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var accountRepository: FakeAccountRepository
    private lateinit var transactionRepository: FakeTransactionRepository
    private lateinit var categoryRepository: FakeCategoryRepository
    private lateinit var keywordRepository: FakeKeywordRepository
    private lateinit var fastInputHistoryRepository: FakeFastInputHistoryRepository
    private val usageRefreshTimes = MutableStateFlow(System.currentTimeMillis())
    private lateinit var textEmbedder: FakeTextEmbedder

    @Before
    fun setUp() {
        accountRepository = FakeAccountRepository()
        transactionRepository = FakeTransactionRepository()
        categoryRepository = FakeCategoryRepository()
        keywordRepository = FakeKeywordRepository()
        fastInputHistoryRepository = FakeFastInputHistoryRepository()
        textEmbedder = FakeTextEmbedder()
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle()
    ): HomeViewModel = HomeViewModel(
        accountRepository = accountRepository,
        transactionRepository = transactionRepository,
        categoryRepository = categoryRepository,
        keywordRepository = keywordRepository,
        fastInputHistoryRepository = fastInputHistoryRepository,
        textEmbedder = textEmbedder,
        savedStateHandle = savedStateHandle,
        ioDispatcher = mainDispatcherRule.testDispatcher,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
        usageRefreshTimes = usageRefreshTimes,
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
     * Проверяет передачу названия и выбранной банковской иконки в репозиторий при создании счёта.
     */
    @Test
    fun createAccount_passesIconResToRepository() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.createAccount(
            name = "Т-Банк",
            initialBalance = Money.ofMajor(10_000),
            isDefault = false,
            type = AccountType.CARD,
            iconRes = "ic_bank_tbank",
        )
        advanceUntilIdle()

        val createdAccount = accountRepository.createdAccounts.last()
        assertEquals("Т-Банк", createdAccount.name)
        assertEquals("ic_bank_tbank", createdAccount.iconRes)
    }

    /**
     * Проверяет сохранене фраз быстрого ввода в историю и их присутствие в [HomeUiState.recentFastInputPhrases].
     */
    @Test
    fun learnFromFastInput_savesPhraseToHistoryAndExposesInUiState() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.learnFromFastInput(
                    rawText = "такси 500",
                    categoryId = "1",
                    accountId = "1"
                )
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals(listOf("такси 500"), state.recentFastInputPhrases)
                assertEquals(listOf("такси 500"), fastInputHistoryRepository.addedPhrases)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет очистку истории фраз быстрого ввода методом [HomeViewModel.clearFastInputHistory].
     */
    @Test
    fun clearFastInputHistory_clearsPhrasesAndUpdatesUiState() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.learnFromFastInput("кофе 200", "1", "1")
                advanceUntilIdle()
                assertEquals(listOf("кофе 200"), expectMostRecentItem().recentFastInputPhrases)

                viewModel.clearFastInputHistory()
                advanceUntilIdle()

                val clearedState = expectMostRecentItem()
                assertTrue(clearedState.recentFastInputPhrases.isEmpty())
                assertTrue(fastInputHistoryRepository.wasCleared)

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
    fun transactionMutations_mapOutcomeFailureToUiErrorAndClearError() =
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
                    targetAccountId = "1",
                    onSaved = { error("Failed transaction triggered learning") }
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

                viewModel.clearError()
                advanceUntilIdle()

                val state4 = expectMostRecentItem()
                assertNull(state4.error)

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

                viewModel.clearError()
                advanceUntilIdle()

                val state6 = expectMostRecentItem()
                assertNull(state6.error)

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

    /**
     * Проверяет сортировку категорий по частоте операций за последние 90 дней
     * и удержание системной категории «Другое» в самом конце списка.
     */
    @Test
    fun categories_areSortedByUsageFrequencyWithSystemOtherLast() =
        runTest(mainDispatcherRule.testDispatcher) {
            val now = System.currentTimeMillis()
            val hundredDaysAgo = now - 100L * 24 * 60 * 60 * 1000

            categoryRepository.setCategories(
                listOf(
                    Category(id = "c_other", name = "Другое", type = CategoryType.EXPENSE, iconRes = "ic_other", isSystem = true),
                    Category(id = "c_food", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_food", isSystem = true),
                    Category(id = "c_cafe", name = "Кафе", type = CategoryType.EXPENSE, iconRes = "ic_cafe", isSystem = true),
                    Category(id = "c_sport", name = "Спорт", type = CategoryType.EXPENSE, iconRes = "ic_sport", isSystem = true),
                )
            )
            transactionRepository.setTransactions(
                listOf(
                    // 3 операции у «Другое» — всё равно должно оставаться последним
                    Transaction(id = "1", amount = Money.ofMajor(100), categoryId = "c_other", accountId = "1", type = TransactionType.EXPENSE, dateTime = now),
                    Transaction(id = "2", amount = Money.ofMajor(100), categoryId = "c_other", accountId = "1", type = TransactionType.EXPENSE, dateTime = now),
                    Transaction(id = "3", amount = Money.ofMajor(100), categoryId = "c_other", accountId = "1", type = TransactionType.EXPENSE, dateTime = now),
                    // 2 свежих у «Спорт» -> должно стать 1-м
                    Transaction(id = "4", amount = Money.ofMajor(500), categoryId = "c_sport", accountId = "1", type = TransactionType.EXPENSE, dateTime = now),
                    Transaction(id = "5", amount = Money.ofMajor(500), categoryId = "c_sport", accountId = "1", type = TransactionType.EXPENSE, dateTime = now),
                    // 1 свежая у «Кафе» -> должно стать 2-м
                    Transaction(id = "6", amount = Money.ofMajor(300), categoryId = "c_cafe", accountId = "1", type = TransactionType.EXPENSE, dateTime = now),
                    // У «Продукты» старая (100 дней) и удалённая -> не учитываются (0), идёт 3-м
                    Transaction(id = "7", amount = Money.ofMajor(700), categoryId = "c_food", accountId = "1", type = TransactionType.EXPENSE, dateTime = hundredDaysAgo),
                    Transaction(id = "8", amount = Money.ofMajor(700), categoryId = "c_food", accountId = "1", type = TransactionType.EXPENSE, dateTime = now, isDeleted = true),
                )
            )

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val loaded = expectMostRecentItem()
                assertEquals(
                    listOf("c_sport", "c_cafe", "c_food", "c_other"),
                    loaded.categories.map { it.id }
                )

                usageRefreshTimes.value = now + 91L * 24 * 60 * 60 * 1000
                advanceUntilIdle()
                assertEquals(listOf("c_food", "c_cafe", "c_sport", "c_other"),
                    expectMostRecentItem().categories.map { it.id })

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет сохранение фраз быстрого ввода в историю, регистронезависимую дедупликацию
     * с подъёмом наверх и полную очистку истории.
     */
    @Test
    fun fastInputHistory_addsDeduplicatesReordersAndClears() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                assertTrue(expectMostRecentItem().recentFastInputPhrases.isEmpty())

                viewModel.learnFromFastInput("кофе 300", categoryId = null, accountId = null)
                viewModel.learnFromFastInput("такси 500", categoryId = null, accountId = null)
                viewModel.learnFromFastInput("Кофе 300", categoryId = null, accountId = null)
                advanceUntilIdle()

                assertEquals(
                    listOf("Кофе 300", "такси 500"),
                    expectMostRecentItem().recentFastInputPhrases
                )

                viewModel.clearFastInputHistory()
                advanceUntilIdle()

                assertTrue(expectMostRecentItem().recentFastInputPhrases.isEmpty())

                cancelAndIgnoreRemainingEvents()
            }
        }
}