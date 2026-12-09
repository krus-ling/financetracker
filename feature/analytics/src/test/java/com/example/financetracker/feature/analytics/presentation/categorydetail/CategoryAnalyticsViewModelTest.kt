package com.example.financetracker.feature.analytics.presentation.categorydetail

import app.cash.turbine.test
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import com.example.financetracker.feature.analytics.testing.FakeAccountRepository
import com.example.financetracker.feature.analytics.testing.FakeCategoryRepository
import com.example.financetracker.feature.analytics.testing.FakeTransactionRepository
import com.example.financetracker.feature.analytics.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

/**
 * Юнит-тесты [CategoryAnalyticsViewModel] с использованием [FakeTransactionRepository],
 * [FakeCategoryRepository], [FakeAccountRepository], [MainDispatcherRule] и Turbine.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CategoryAnalyticsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var transactionRepository: FakeTransactionRepository
    private lateinit var categoryRepository: FakeCategoryRepository
    private lateinit var accountRepository: FakeAccountRepository

    private val utcZone = ZoneOffset.UTC

    @Before
    fun setUp() {
        transactionRepository = FakeTransactionRepository()
        categoryRepository = FakeCategoryRepository()
        accountRepository = FakeAccountRepository()
    }

    private fun createViewModel(
        categoryId: String = "food",
        periodType: AnalyticsPeriodType = AnalyticsPeriodType.MONTH,
        startDate: LocalDate = LocalDate.of(2026, 5, 1),
        endDate: LocalDate = LocalDate.of(2026, 5, 31),
    ): CategoryAnalyticsViewModel = CategoryAnalyticsViewModel(
        categoryId = categoryId,
        periodType = periodType,
        periodStartDate = startDate,
        periodEndDate = endDate,
        transactionRepository = transactionRepository,
        categoryRepository = categoryRepository,
        accountRepository = accountRepository,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
        zoneId = utcZone,
    )

    private fun millisAt(date: LocalDate, hour: Int = 12, minute: Int = 0): Long =
        date.atTime(hour, minute).toInstant(utcZone).toEpochMilli()

    /**
     * Проверяет расчёт 3-колоночной сводки за период: общую сумму по категории, долю от всех
     * расходов, количество операций, средний чек, игнорирование переводов ([TransactionType.TRANSFER])
     * и защиту от деления на ноль при отсутствии операций.
     */
    @Test
    fun summary_calculatesTotalsShareAverageCheckAndIgnoresTransfers() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"),
                    Category("cafe", "Кафе", CategoryType.EXPENSE, "ic_cafe"),
                )
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(1000), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 5))),
                    Transaction("2", Money.ofMajor(500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 10))),
                    Transaction("3", Money.ofMajor(1500), TransactionType.EXPENSE, "cafe", dateTime = millisAt(LocalDate.of(2026, 5, 11))),
                    Transaction("4", Money.ofMajor(10_000), TransactionType.TRANSFER, "food", accountId = "a1", targetAccountId = "a2", dateTime = millisAt(LocalDate.of(2026, 5, 12))),
                )
            )

            val viewModel = createViewModel(categoryId = "food")

            viewModel.uiState.test {
                val initial = awaitItem()
                assertTrue(initial.isLoading)

                advanceUntilIdle()
                val loaded = expectMostRecentItem()
                assertFalse(loaded.isLoading)
                assertEquals(Money.ofMajor(1500), loaded.periodTotal)
                assertEquals(50, loaded.sharePercent)
                assertEquals(2, loaded.transactionCount)
                assertEquals(Money.ofMajor(750), loaded.averageCheck)

                // Пустой период — нули без деления на ноль
                transactionRepository.setTransactions(emptyList())
                advanceUntilIdle()

                val empty = expectMostRecentItem()
                assertEquals(Money.ZERO, empty.periodTotal)
                assertEquals(0, empty.sharePercent)
                assertEquals(0, empty.transactionCount)
                assertEquals(Money.ZERO, empty.averageCheck)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет построение 6-месячного столбчатого графика: хронологический порядок месяцев,
     * нулевой месяц, корректный расчёт `deltaPercent` (включая `null` после нулевого месяца)
     * и отметку превышения лимита `isOverLimit`.
     */
    @Test
    fun sixMonthsBars_buildsOrderedBarsWithDeltaAndOverLimitFlags() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food", budgetLimit = Money.ofMajor(2000)),
                )
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(1000), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2025, 12, 10))),
                    // Январь 2026 — без трат (0)
                    Transaction("2", Money.ofMajor(1000), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 2, 10))),
                    Transaction("3", Money.ofMajor(1500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 3, 10))),
                    Transaction("4", Money.ofMajor(1200), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 4, 10))),
                    Transaction("5", Money.ofMajor(2500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 10))),
                )
            )

            val viewModel = createViewModel(categoryId = "food")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals(6, state.monthlyBars.size)
                assertEquals(
                    listOf(
                        YearMonth.of(2025, 12),
                        YearMonth.of(2026, 1),
                        YearMonth.of(2026, 2),
                        YearMonth.of(2026, 3),
                        YearMonth.of(2026, 4),
                        YearMonth.of(2026, 5),
                    ),
                    state.monthlyBars.map { it.yearMonth },
                )

                // Декабрь (базовый)
                assertEquals(Money.ofMajor(1000), state.monthlyBars[0].amount)
                assertNull(state.monthlyBars[0].deltaPercent)
                assertFalse(state.monthlyBars[0].isOverLimit)

                // Январь (нулевой)
                assertEquals(Money.ZERO, state.monthlyBars[1].amount)
                assertEquals(-100, state.monthlyBars[1].deltaPercent)

                // Февраль (после нулевого января deltaPercent == null)
                assertEquals(Money.ofMajor(1000), state.monthlyBars[2].amount)
                assertNull(state.monthlyBars[2].deltaPercent)

                // Март (+50% к февралю), Апрель (-20% к марту)
                assertEquals(50, state.monthlyBars[3].deltaPercent)
                assertEquals(-20, state.monthlyBars[4].deltaPercent)

                // Май (превышение лимита 2500 > 2000, +108% к апрелю)
                assertEquals(Money.ofMajor(2500), state.monthlyBars[5].amount)
                assertEquals(108, state.monthlyBars[5].deltaPercent)
                assertTrue(state.monthlyBars[5].isOverLimit)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет привязку месячного лимита к календарному месяцу конца периода ([AnalyticsPeriodType.YEAR]):
     * лимит сравнивается строго с расходами за `limitMonth`, а не за весь год, и корректно
     * выставляет статусы светофора `OK`, `WARNING` и `EXCEEDED`.
     */
    @Test
    fun monthlyLimit_usesEndMonthEvenOnYearPeriodAndComputesTrafficLight() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food", budgetLimit = Money.ofMajor(1000)),
                )
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(5000), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 3, 10))),
                    Transaction("2", Money.ofMajor(500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 12, 10))),
                )
            )

            val viewModel = createViewModel(
                categoryId = "food",
                periodType = AnalyticsPeriodType.YEAR,
                startDate = LocalDate.of(2026, 1, 1),
                endDate = LocalDate.of(2026, 12, 31),
            )

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val okState = expectMostRecentItem()
                assertEquals(YearMonth.of(2026, 12), okState.limitMonth)
                assertEquals(Money.ofMajor(5500), okState.periodTotal)
                val okLimit = okState.limitProgress
                assertNotNull(okLimit)
                assertEquals(Money.ofMajor(500), okLimit!!.spent)
                assertEquals(50, okLimit.percent)
                assertEquals(BudgetLimitStatus.OK, okLimit.status)
                assertEquals(Money.ofMajor(500), okLimit.remaining)

                // WARNING >= 80%
                transactionRepository.setTransactions(
                    listOf(
                        Transaction("2", Money.ofMajor(850), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 12, 10))),
                    )
                )
                advanceUntilIdle()
                val warnLimit = expectMostRecentItem().limitProgress!!
                assertEquals(85, warnLimit.percent)
                assertEquals(BudgetLimitStatus.WARNING, warnLimit.status)
                assertEquals(Money.ofMajor(150), warnLimit.remaining)

                // EXCEEDED > 100%
                transactionRepository.setTransactions(
                    listOf(
                        Transaction("2", Money.ofMajor(1200), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 12, 10))),
                    )
                )
                advanceUntilIdle()
                val exceededLimit = expectMostRecentItem().limitProgress!!
                assertEquals(120, exceededLimit.percent)
                assertEquals(BudgetLimitStatus.EXCEEDED, exceededLimit.status)
                assertEquals(Money.ofMajor(-200), exceededLimit.remaining)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет поведение для доходной категории ([CategoryType.INCOME]):
     * управление лимитом скрыто (`canManageLimit = false`, `limitProgress = null`),
     * столбцы не отмечаются как превысившие лимит, а доля считается от общих доходов.
     */
    @Test
    fun incomeCategory_hidesLimitAndCalculatesShareFromTotalIncome() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(
                    Category("salary", "Зарплата", CategoryType.INCOME, "ic_salary", budgetLimit = Money.ofMajor(1000)),
                    Category("freelance", "Фриланс", CategoryType.INCOME, "ic_freelance"),
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"),
                )
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(6000), TransactionType.INCOME, "salary", dateTime = millisAt(LocalDate.of(2026, 5, 10))),
                    Transaction("2", Money.ofMajor(4000), TransactionType.INCOME, "freelance", dateTime = millisAt(LocalDate.of(2026, 5, 12))),
                    Transaction("3", Money.ofMajor(2000), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 14))),
                )
            )

            val viewModel = createViewModel(categoryId = "salary")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertFalse(state.canManageLimit)
                assertNull(state.limitProgress)
                assertTrue(state.monthlyBars.none { it.isOverLimit })
                assertEquals(60, state.sharePercent)
                assertEquals(Money.ofMajor(6000), state.periodTotal)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет выбор столбца гистограммы [CategoryAnalyticsViewModel.selectBar]
     * и ограничение индекса в допустимых пределах `0..5`.
     */
    @Test
    fun selectBar_updatesIndexAndClampsOutOfBounds() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"))
            )
            val viewModel = createViewModel(categoryId = "food")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                assertEquals(CategoryAnalyticsViewModel.LAST_BAR_INDEX, expectMostRecentItem().selectedBarIndex)

                viewModel.selectBar(2)
                advanceUntilIdle()
                assertEquals(2, expectMostRecentItem().selectedBarIndex)

                viewModel.selectBar(-5)
                advanceUntilIdle()
                assertEquals(0, expectMostRecentItem().selectedBarIndex)

                viewModel.selectBar(99)
                advanceUntilIdle()
                assertEquals(CategoryAnalyticsViewModel.LAST_BAR_INDEX, expectMostRecentItem().selectedBarIndex)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет реактивное обновление и удаление месячного лимита через
     * [CategoryAnalyticsViewModel.updateBudgetLimit]: пересчёт `limitProgress` и `isOverLimit`,
     * а также сброс лимита при передаче `null` или [Money.ZERO].
     */
    @Test
    fun updateBudgetLimit_updatesAndRemovesLimitReactively() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(Category("food", "Продукты", CategoryType.EXPENSE, "ic_food", budgetLimit = null))
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(2000), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 10))),
                )
            )

            val viewModel = createViewModel(categoryId = "food")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val initiallyWithoutLimit = expectMostRecentItem()
                assertNull(initiallyWithoutLimit.limitProgress)
                assertFalse(initiallyWithoutLimit.monthlyBars.last().isOverLimit)

                viewModel.updateBudgetLimit(Money.ofMajor(1500))
                advanceUntilIdle()

                val withExceededLimit = expectMostRecentItem()
                assertNotNull(withExceededLimit.limitProgress)
                assertEquals(Money.ofMajor(1500), withExceededLimit.limitProgress!!.limit)
                assertEquals(BudgetLimitStatus.EXCEEDED, withExceededLimit.limitProgress!!.status)
                assertTrue(withExceededLimit.monthlyBars.last().isOverLimit)

                viewModel.updateBudgetLimit(null)
                advanceUntilIdle()

                val afterRemove = expectMostRecentItem()
                assertNull(afterRemove.limitProgress)
                assertFalse(afterRemove.monthlyBars.last().isOverLimit)

                viewModel.updateBudgetLimit(Money.ofMajor(3000))
                advanceUntilIdle()
                assertNotNull(expectMostRecentItem().limitProgress)

                viewModel.updateBudgetLimit(Money.ZERO)
                advanceUntilIdle()
                assertNull(expectMostRecentItem().limitProgress)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет обработку исключения при сохранении лимита в репозитории:
     * установка [UiError.UnknownError] и последующий сброс через [CategoryAnalyticsViewModel.clearError].
     */
    @Test
    fun updateBudgetLimit_whenRepositoryThrows_setsUnknownErrorAndClearErrorResetsIt() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"))
            )
            val viewModel = createViewModel(categoryId = "food")

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                assertNull(expectMostRecentItem().error)

                categoryRepository.exceptionToThrow = IllegalStateException("Database failure")
                viewModel.updateBudgetLimit(Money.ofMajor(1000))
                advanceUntilIdle()

                assertEquals(UiError.UnknownError, expectMostRecentItem().error)

                viewModel.clearError()
                advanceUntilIdle()

                assertNull(expectMostRecentItem().error)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет группировку операций по дням (от новых дней к старым и от новых операций к старым
     * внутри дня), расчёт знакового итога дня и включение как активных, так и удалённых счетов
     * в [CategoryAnalyticsUiState.accountsById].
     */
    @Test
    fun dayGroups_groupsByDateDescendingWithSignedTotalsAndIncludesDeletedAccounts() =
        runTest(mainDispatcherRule.testDispatcher) {
            val activeAccount = Account(id = "acc_1", name = "Основная", balance = Money.ofMajor(10_000))
            val deletedAccount = Account(id = "acc_del", name = "Старая", balance = Money.ZERO, isDeleted = true)
            accountRepository.setAccounts(listOf(activeAccount))
            accountRepository.setDeletedAccounts(listOf(deletedAccount))

            categoryRepository.setCategories(
                listOf(
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"),
                    Category("salary", "Зарплата", CategoryType.INCOME, "ic_salary"),
                )
            )

            val dayLater = LocalDate.of(2026, 5, 12)
            val dayEarlier = LocalDate.of(2026, 5, 10)
            transactionRepository.setTransactions(
                listOf(
                    Transaction("tx_morning", Money.ofMajor(400), TransactionType.EXPENSE, "food", accountId = "acc_1", dateTime = millisAt(dayLater, hour = 10)),
                    Transaction("tx_evening", Money.ofMajor(600), TransactionType.EXPENSE, "food", accountId = "acc_1", dateTime = millisAt(dayLater, hour = 18)),
                    Transaction("tx_old", Money.ofMajor(300), TransactionType.EXPENSE, "food", accountId = "acc_del", dateTime = millisAt(dayEarlier, hour = 14)),
                    Transaction("tx_inc", Money.ofMajor(5000), TransactionType.INCOME, "salary", accountId = "acc_1", dateTime = millisAt(dayLater, hour = 12)),
                )
            )

            val expenseVm = createViewModel(categoryId = "food")
            expenseVm.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals(2, state.dayGroups.size)

                assertEquals(dayLater, state.dayGroups[0].date)
                assertEquals(Money.ofMajor(-1000), state.dayGroups[0].dailyTotal)
                assertEquals(listOf("tx_evening", "tx_morning"), state.dayGroups[0].transactions.map { it.id })

                assertEquals(dayEarlier, state.dayGroups[1].date)
                assertEquals(Money.ofMajor(-300), state.dayGroups[1].dailyTotal)
                assertEquals(listOf("tx_old"), state.dayGroups[1].transactions.map { it.id })

                assertEquals(activeAccount, state.accountsById["acc_1"])
                assertEquals(deletedAccount, state.accountsById["acc_del"])

                cancelAndIgnoreRemainingEvents()
            }

            // Для доходной категории итог дня положительный
            val incomeVm = createViewModel(categoryId = "salary")
            incomeVm.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val incomeState = expectMostRecentItem()
                assertEquals(1, incomeState.dayGroups.size)
                assertEquals(Money.ofMajor(5000), incomeState.dayGroups[0].dailyTotal)

                cancelAndIgnoreRemainingEvents()
            }
        }
}
