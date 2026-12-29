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
import com.example.financetracker.feature.home.domain.history.FilteredHistorySummary
import com.example.financetracker.feature.home.domain.history.HistoryPeriodFilter
import com.example.financetracker.feature.home.domain.history.HistorySortOrder
import com.example.financetracker.feature.home.domain.history.TransactionHistoryFilter
import com.example.financetracker.feature.home.testing.FakeAccountRepository
import com.example.financetracker.feature.home.testing.FakeAppSettingsRepository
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
import java.time.LocalDate
import java.time.ZoneId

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
    private lateinit var appSettingsRepository: FakeAppSettingsRepository

    @Before
    fun setUp() {
        accountRepository = FakeAccountRepository()
        transactionRepository = FakeTransactionRepository()
        categoryRepository = FakeCategoryRepository()
        keywordRepository = FakeKeywordRepository()
        fastInputHistoryRepository = FakeFastInputHistoryRepository()
        textEmbedder = FakeTextEmbedder()
        appSettingsRepository = FakeAppSettingsRepository()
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
        appSettingsRepository = appSettingsRepository,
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
     * Проверяет сохранение фраз быстрого ввода в отдельный поток [HomeViewModel.recentFastInputPhrases].
     */
    @Test
    fun learnFromFastInput_savesPhraseToHistoryAndExposesInSeparateFlow() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.recentFastInputPhrases.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.learnFromFastInput(
                    rawText = "такси 500",
                    categoryId = "1",
                    accountId = "1"
                )
                advanceUntilIdle()

                assertEquals(listOf("такси 500"), expectMostRecentItem())
                assertEquals(listOf("такси 500"), fastInputHistoryRepository.addedPhrases)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет очистку истории фраз быстрого ввода методом [HomeViewModel.clearFastInputHistory].
     */
    @Test
    fun clearFastInputHistory_clearsPhrasesAndUpdatesSeparateFlow() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.recentFastInputPhrases.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.learnFromFastInput("кофе 200", "1", "1")
                advanceUntilIdle()
                assertEquals(listOf("кофе 200"), expectMostRecentItem())

                viewModel.clearFastInputHistory()
                advanceUntilIdle()

                assertTrue(expectMostRecentItem().isEmpty())
                assertTrue(fastInputHistoryRepository.wasCleared)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет keyset-пагинацию истории: первая страница 30 строк, дозагрузка строго по курсору
     * без повторного чтения 60 записей и остановка при исчерпании списка.
     */
    @Test
    fun loadMoreTransactions_usesKeysetCursorAndStopsWhenNoMore() =
        runTest(mainDispatcherRule.testDispatcher) {
            val baseTime = System.currentTimeMillis()
            val transactionsList = (1..35).map { index ->
                Transaction(
                    id = "$index",
                    amount = Money.ofMajor(100),
                    categoryId = "1",
                    accountId = "1",
                    type = TransactionType.EXPENSE,
                    dateTime = baseTime - index * 1000L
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
                assertTrue(transactionRepository.requestedCursors.isEmpty())

                viewModel.loadMoreTransactions()
                advanceUntilIdle()

                val state2 = expectMostRecentItem()
                assertEquals(35, state2.recentTransaction.size)
                assertFalse(state2.hasMoreTransactions)
                assertEquals(listOf(30), transactionRepository.requestedLimits)
                assertEquals(listOf((baseTime - 30 * 1000L) to "30"), transactionRepository.requestedCursors)

                viewModel.loadMoreTransactions()
                advanceUntilIdle()

                assertEquals(1, transactionRepository.requestedCursors.size)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Проверяет постраничный вывод отфильтрованных результатов (`60` -> `75`) при сохранении полной сводки. */
    @Test
    fun historyFilter_paginatesFilteredResultsWhileKeepingFullSummary() =
        runTest(mainDispatcherRule.testDispatcher) {
            val now = System.currentTimeMillis()
            val items = (1..75).map { idx ->
                Transaction(
                    id = "$idx",
                    amount = Money.ofMajor(10),
                    categoryId = "1",
                    accountId = "1",
                    type = TransactionType.EXPENSE,
                    dateTime = now - idx * 1000L,
                    note = "Кофе #$idx",
                )
            }
            transactionRepository.setTransactions(items)
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.updateHistorySearchQuery("кофе")
                advanceUntilIdle()

                val firstPage = expectMostRecentItem()
                assertEquals(75, firstPage.filteredSummary.totalCount)
                assertEquals(Money.ofMajor(750), firstPage.filteredSummary.totalExpense)
                assertEquals(60, firstPage.recentTransaction.size)
                assertTrue(firstPage.hasMoreTransactions)

                viewModel.loadMoreTransactions()
                advanceUntilIdle()

                val secondPage = expectMostRecentItem()
                assertEquals(75, secondPage.recentTransaction.size)
                assertFalse(secondPage.hasMoreTransactions)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Проверяет debounce текстового поиска: серия быстрых вводов (< 200 мс) не запускает промежуточные выборки. */
    @Test
    fun searchQuery_debouncesRapidTyping() =
        runTest(mainDispatcherRule.testDispatcher) {
            transactionRepository.setTransactions(
                listOf(
                    Transaction(
                        id = "1",
                        amount = Money.ofMajor(250),
                        categoryId = "1",
                        accountId = "1",
                        type = TransactionType.EXPENSE,
                        dateTime = System.currentTimeMillis(),
                        note = "кофе",
                    )
                )
            )
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                assertTrue(transactionRepository.requestedHistoryRanges.isEmpty())

                viewModel.updateHistorySearchQuery("к")
                testScheduler.advanceTimeBy(80L)
                viewModel.updateHistorySearchQuery("ко")
                testScheduler.advanceTimeBy(80L)
                viewModel.updateHistorySearchQuery("коф")
                testScheduler.advanceTimeBy(80L)
                viewModel.updateHistorySearchQuery("кофе")
                testScheduler.advanceTimeBy(100L)
                assertTrue(transactionRepository.requestedHistoryRanges.isEmpty())

                testScheduler.advanceTimeBy(150L)
                testScheduler.runCurrent()
                assertEquals(1, transactionRepository.requestedHistoryRanges.size)
                assertEquals("кофе", expectMostRecentItem().historyFilter.query)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет выборку за период без пагинации, повторный поиск в той же подписке
     * и возврат к постраничной истории при сбросе фильтра.
     */
    @Test
    fun historyFilter_switchesBetweenPagingAndRangeWithoutResubscribingOnQueryChange() =
        runTest(mainDispatcherRule.testDispatcher) {
            val zoneId = ZoneId.systemDefault()
            val today = LocalDate.now(zoneId)
            val todayStart = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val recent = (1..35).map { index ->
                Transaction(
                    id = "$index",
                    amount = Money.ofMajor(10),
                    type = TransactionType.EXPENSE,
                    categoryId = "1",
                    dateTime = todayStart + index * 1_000L,
                    note = if (index % 2 == 0) "Кофе" else "Чай",
                )
            }
            val older = recent.first().copy(
                id = "older",
                dateTime = today.minusDays(14).atStartOfDay(zoneId).toInstant().toEpochMilli(),
            )
            transactionRepository.setTransactions(recent + older)
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                assertEquals(30, expectMostRecentItem().recentTransaction.size)
                assertTrue(transactionRepository.requestedHistoryRanges.isEmpty())

                val weeklyFilter = TransactionHistoryFilter(
                    period = HistoryPeriodFilter.WEEK,
                    sortOrder = HistorySortOrder.AMOUNT_DESC,
                )
                viewModel.updateHistoryFilter(weeklyFilter)
                advanceUntilIdle()
                val filtered = expectMostRecentItem()
                val weekRange = HistoryPeriodFilter.WEEK.toTimeRange(today, zoneId)
                assertEquals(weeklyFilter, filtered.historyFilter)
                assertEquals(35, filtered.flatFilteredTransactions.size)
                assertEquals(35, filtered.filteredSummary.totalCount)
                assertEquals(Money.ofMajor(350), filtered.filteredSummary.totalExpense)
                assertTrue(filtered.groupedDays.isEmpty())
                assertFalse(filtered.hasMoreTransactions)
                assertEquals(listOf(weekRange), transactionRepository.requestedHistoryRanges)

                viewModel.updateHistoryFilter(weeklyFilter.copy(query = "кофе"))
                viewModel.loadMoreTransactions()
                advanceUntilIdle()
                val searched = expectMostRecentItem()
                assertEquals("кофе", searched.historyFilter.query)
                assertEquals(17, searched.flatFilteredTransactions.size)
                assertEquals(listOf(weekRange), transactionRepository.requestedHistoryRanges)
                assertEquals(listOf(30), transactionRepository.requestedLimits)

                viewModel.updateHistoryFilter(weeklyFilter.copy(period = HistoryPeriodFilter.ALL))
                advanceUntilIdle()
                assertEquals(36, expectMostRecentItem().filteredSummary.totalCount)
                assertEquals(listOf(weekRange, 0L to Long.MAX_VALUE), transactionRepository.requestedHistoryRanges)

                viewModel.updateHistoryFilter(TransactionHistoryFilter())
                advanceUntilIdle()
                val paged = expectMostRecentItem()
                assertFalse(paged.historyFilter.isActive)
                assertEquals(30, paged.recentTransaction.size)
                assertTrue(paged.hasMoreTransactions)
                assertTrue(paged.flatFilteredTransactions.isEmpty())
                assertEquals(listOf(30, 30), transactionRepository.requestedLimits)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет переключение на выборку за период при поиске и применении фильтра,
     * отключение дозагрузки и возврат к пагинации после сброса.
     */
    @Test
    fun historyFilter_switchesFromPaginationToRangeAndResetsBack() =
        runTest(mainDispatcherRule.testDispatcher) {
            val cafe = Category("cafe", "Кафе", CategoryType.EXPENSE, "ic_cafe")
            val salary = Category("salary", "Зарплата", CategoryType.INCOME, "ic_salary")
            categoryRepository.setCategories(listOf(cafe, salary))
            accountRepository.setAccounts(
                listOf(Account("main", "Основная карта", Money.ZERO), Account("cash", "Наличные", Money.ZERO))
            )
            val expense = Transaction(
                id = "expense",
                amount = Money.ofMajor(200),
                categoryId = cafe.id,
                accountId = "main",
                type = TransactionType.EXPENSE,
                dateTime = System.currentTimeMillis(),
            )
            val income = expense.copy(
                id = "income", amount = Money.ofMajor(450), categoryId = salary.id, type = TransactionType.INCOME,
            )
            val transfer = expense.copy(
                id = "transfer", categoryId = "", accountId = "cash", targetAccountId = "main",
                type = TransactionType.TRANSFER,
            )
            val transactions = listOf(expense, income, transfer)
            transactionRepository.setTransactions(transactions)
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                assertEquals(transactions, expectMostRecentItem().recentTransaction)
                assertEquals(listOf(30), transactionRepository.requestedLimits)
                assertTrue(transactionRepository.requestedHistoryRanges.isEmpty())

                viewModel.updateHistorySearchQuery("основная")
                advanceUntilIdle()
                val searched = expectMostRecentItem()
                assertEquals("основная", searched.historyFilter.query)
                assertFalse(searched.hasMoreTransactions)
                assertEquals(
                    FilteredHistorySummary(
                        totalCount = 3, totalExpense = expense.amount, totalIncome = income.amount,
                    ),
                    searched.filteredSummary,
                )
                assertEquals(listOf(0L to Long.MAX_VALUE), transactionRepository.requestedHistoryRanges)

                val expensesOnly = TransactionHistoryFilter(query = "кафе", type = TransactionType.EXPENSE)
                viewModel.updateHistoryFilter(expensesOnly)
                viewModel.loadMoreTransactions()
                advanceUntilIdle()
                val filtered = expectMostRecentItem()
                assertEquals(expensesOnly, filtered.historyFilter)
                assertEquals(listOf(expense), filtered.recentTransaction)
                assertEquals(FilteredHistorySummary(totalCount = 1, totalExpense = expense.amount), filtered.filteredSummary)
                assertFalse(filtered.hasMoreTransactions)
                assertEquals(listOf(30), transactionRepository.requestedLimits)

                viewModel.resetHistoryFilters()
                advanceUntilIdle()
                val reset = expectMostRecentItem()
                assertFalse(reset.historyFilter.isActive)
                assertEquals(transactions, reset.recentTransaction)
                assertEquals(FilteredHistorySummary(), reset.filteredSummary)
                assertEquals(listOf(30, 30), transactionRepository.requestedLimits)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Проверяет точный счётчик расходов по черновику без применения фильтра к истории. */
    @Test
    fun countFilteredTransactions_returnsExactMatchCountWithoutMutatingActiveFilter() =
        runTest(mainDispatcherRule.testDispatcher) {
            val expense = Transaction(
                id = "expense",
                amount = Money.ofMajor(200),
                categoryId = "cafe",
                type = TransactionType.EXPENSE,
                dateTime = System.currentTimeMillis(),
            )
            val transactions = listOf(
                expense,
                expense.copy(id = "second-expense"),
                expense.copy(id = "deleted-expense", isDeleted = true),
                expense.copy(id = "income", type = TransactionType.INCOME),
                expense.copy(id = "transfer", categoryId = "", type = TransactionType.TRANSFER),
            )
            transactionRepository.setTransactions(transactions)
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                assertFalse(expectMostRecentItem().historyFilter.isActive)

                val count = viewModel.countFilteredTransactions(
                    TransactionHistoryFilter(type = TransactionType.EXPENSE),
                )
                advanceUntilIdle()

                assertEquals(2, count)
                assertEquals(TransactionHistoryFilter(), viewModel.uiState.value.historyFilter)
                assertFalse(viewModel.uiState.value.historyFilter.isActive)
                assertEquals(listOf(30), transactionRepository.requestedLimits)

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

            viewModel.recentFastInputPhrases.test {
                assertTrue(awaitItem().isEmpty())

                viewModel.learnFromFastInput("кофе 300", categoryId = null, accountId = null)
                viewModel.learnFromFastInput("такси 500", categoryId = null, accountId = null)
                viewModel.learnFromFastInput("Кофе 300", categoryId = null, accountId = null)
                advanceUntilIdle()

                assertEquals(
                    listOf("Кофе 300", "такси 500"),
                    expectMostRecentItem()
                )

                viewModel.clearFastInputHistory()
                advanceUntilIdle()

                assertTrue(expectMostRecentItem().isEmpty())

                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Проверяет скрытие баланса при холодном старте. */
    @Test
    fun hideBalanceOnLaunch_enabled_hidesBalanceOnColdStart() =
        runTest(mainDispatcherRule.testDispatcher) {
            appSettingsRepository.setHideBalanceOnLaunch(true)
            val handle = SavedStateHandle()
            val viewModel = createViewModel(handle)

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertFalse(state.isLoading)
                assertTrue(state.isBalanceHidden)
                assertEquals(true, handle.get<Boolean>("is_balance_hidden"))

                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Проверяет приоритет восстановленного выбора пользователя. */
    @Test
    fun hideBalanceOnLaunch_doesNotOverrideSavedVisibility() =
        runTest(mainDispatcherRule.testDispatcher) {
            appSettingsRepository.setHideBalanceOnLaunch(true)
            val handle = SavedStateHandle(
                mapOf("is_balance_hidden" to false)
            )
            val viewModel = createViewModel(handle)

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertFalse(state.isLoading)
                assertFalse(state.isBalanceHidden)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Проверяет вызов `onDeleted` только при успешном удалении и откат через `restoreTransaction`. */
    @Test
    fun deleteAndRestoreTransaction_invokesCallbackOnSuccessAndPropagatesErrors() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()
            var deletedCallbackCalls = 0

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.deleteTransaction("tx1") { deletedCallbackCalls++ }
                advanceUntilIdle()
                assertEquals(listOf("tx1"), transactionRepository.deletedTransactionIds)
                assertEquals(1, deletedCallbackCalls)

                viewModel.restoreTransaction("tx1")
                advanceUntilIdle()
                assertEquals(listOf("tx1"), transactionRepository.restoredTransactionIds)

                transactionRepository.nextError = TransactionError.NotFound
                viewModel.deleteTransaction("tx2") { deletedCallbackCalls++ }
                advanceUntilIdle()
                assertEquals(1, deletedCallbackCalls)
                assertEquals(UiError.TransactionNotFound, expectMostRecentItem().error)

                viewModel.clearError()
                viewModel.restoreTransaction("tx2")
                advanceUntilIdle()
                assertEquals(UiError.TransactionNotFound, expectMostRecentItem().error)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Проверяет реактивное обновление имени и пути к аватару в [HomeUiState]. */
    @Test
    fun userProfile_updatesReactivelyFromAppSettings() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val initial = expectMostRecentItem()
                assertEquals("", initial.userName)
                assertEquals(null, initial.userAvatarPath)

                appSettingsRepository.updateUserProfile("  Егор  ", "/avatars/avatar_1.jpg")
                advanceUntilIdle()

                val updated = expectMostRecentItem()
                assertEquals("Егор", updated.userName)
                assertEquals("/avatars/avatar_1.jpg", updated.userAvatarPath)

                appSettingsRepository.updateUserProfile("", null)
                advanceUntilIdle()

                val cleared = expectMostRecentItem()
                assertEquals("", cleared.userName)
                assertEquals(null, cleared.userAvatarPath)

                cancelAndIgnoreRemainingEvents()
            }
        }
}