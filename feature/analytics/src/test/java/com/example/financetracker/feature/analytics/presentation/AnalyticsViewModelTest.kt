package com.example.financetracker.feature.analytics.presentation

import app.cash.turbine.test
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsTab
import com.example.financetracker.feature.analytics.presentation.model.BalanceTone
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import com.example.financetracker.feature.analytics.testing.FakeCategoryRepository
import com.example.financetracker.feature.analytics.testing.FakeTransactionRepository
import com.example.financetracker.feature.analytics.testing.MainDispatcherRule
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
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Юнит-тесты [AnalyticsViewModel] с использованием [FakeTransactionRepository],
 * [FakeCategoryRepository], [MainDispatcherRule] и Turbine.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var transactionRepository: FakeTransactionRepository
    private lateinit var categoryRepository: FakeCategoryRepository

    private val fixedToday = LocalDate.of(2026, 5, 15)
    private val utcZone = ZoneOffset.UTC

    @Before
    fun setUp() {
        transactionRepository = FakeTransactionRepository()
        categoryRepository = FakeCategoryRepository()
    }

    private fun createViewModel(): AnalyticsViewModel = AnalyticsViewModel(
        transactionRepository = transactionRepository,
        categoryRepository = categoryRepository,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
        todayProvider = { fixedToday },
        zoneId = utcZone,
    )

    private fun millisAt(date: LocalDate, hour: Int = 12): Long =
        date.atTime(hour, 0).toInstant(utcZone).toEpochMilli()

    /**
     * Проверяет поведение на пустом периоде: [AnalyticsUiState.isLoading] сбрасывается в `false`,
     * суммы равны [Money.ZERO], тон разницы — [BalanceTone.NEUTRAL], списки пусты,
     * а навигация вперёд за пределы текущего месяца заблокирована.
     */
    @Test
    fun emptyPeriod_emitsNeutralZeroBalanceAndEmptyLists() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                val initial = awaitItem()
                assertTrue(initial.isLoading)

                advanceUntilIdle()
                val loaded = expectMostRecentItem()

                assertFalse(loaded.isLoading)
                assertEquals(Money.ZERO, loaded.incomeTotal)
                assertEquals(Money.ZERO, loaded.expenseTotal)
                assertEquals(Money.ZERO, loaded.balanceTotal)
                assertEquals(BalanceTone.NEUTRAL, loaded.balanceTone)
                assertTrue(loaded.categorySlices.isEmpty())
                assertTrue(loaded.budgetLimits.isEmpty())
                assertFalse(loaded.canNavigateForward)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет агрегацию доходов и расходов: игнорирование переводов ([TransactionType.TRANSFER]),
     * сортировку категорий по убыванию суммы, корректный расчёт [BalanceTone.POSITIVE] и [BalanceTone.NEGATIVE],
     * а также группировку операций без категории под [AnalyticsViewModel.UNCATEGORIZED_ID].
     */
    @Test
    fun transactionsAggregation_ignoresTransfersAndSortsSlicesDescending() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"),
                    Category("cafe", "Кафе", CategoryType.EXPENSE, "ic_cafe"),
                    Category("salary", "Зарплата", CategoryType.INCOME, "ic_salary"),
                )
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(5000), TransactionType.INCOME, "salary", dateTime = millisAt(LocalDate.of(2026, 5, 5))),
                    Transaction("2", Money.ofMajor(1000), TransactionType.EXPENSE, "cafe", dateTime = millisAt(LocalDate.of(2026, 5, 6))),
                    Transaction("3", Money.ofMajor(2500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 7))),
                    Transaction("4", Money.ofMajor(500), TransactionType.EXPENSE, "", dateTime = millisAt(LocalDate.of(2026, 5, 8))),
                    Transaction("5", Money.ofMajor(10_000), TransactionType.TRANSFER, "", accountId = "a1", targetAccountId = "a2", dateTime = millisAt(LocalDate.of(2026, 5, 9))),
                )
            )

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val positiveState = expectMostRecentItem()
                assertEquals(Money.ofMajor(5000), positiveState.incomeTotal)
                assertEquals(Money.ofMajor(4000), positiveState.expenseTotal)
                assertEquals(Money.ofMajor(1000), positiveState.balanceTotal)
                assertEquals(BalanceTone.POSITIVE, positiveState.balanceTone)
                assertEquals(Money.ofMajor(4000), positiveState.activeTabTotal)

                assertEquals(3, positiveState.categorySlices.size)
                assertEquals("food", positiveState.categorySlices[0].categoryId)
                assertEquals("Продукты", positiveState.categorySlices[0].name)
                assertEquals(63, positiveState.categorySlices[0].percent)
                assertEquals("cafe", positiveState.categorySlices[1].categoryId)
                assertEquals(25, positiveState.categorySlices[1].percent)
                assertEquals(AnalyticsViewModel.UNCATEGORIZED_ID, positiveState.categorySlices[2].categoryId)
                assertNull(positiveState.categorySlices[2].name)

                // Перевес расходов переводит баланс в NEGATIVE
                transactionRepository.setTransactions(
                    listOf(
                        Transaction("1", Money.ofMajor(1000), TransactionType.INCOME, "salary", dateTime = millisAt(LocalDate.of(2026, 5, 5))),
                        Transaction("2", Money.ofMajor(2500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 7))),
                    )
                )
                advanceUntilIdle()

                val negativeState = expectMostRecentItem()
                assertEquals(Money.ofMajor(-1500), negativeState.balanceTotal)
                assertEquals(BalanceTone.NEGATIVE, negativeState.balanceTone)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет переключение вкладок (`EXPENSE` -> `INCOME` -> `DYNAMICS`):
     * сбрасывает выделенный сектор кольца и не создаёт повторных подписок на [TransactionRepository]
     * благодаря `distinctUntilChanged()`.
     */
    @Test
    fun selectTab_switchesTabsResetsSelectionAndDoesNotRefetchRange() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"),
                    Category("salary", "Зарплата", CategoryType.INCOME, "ic_salary"),
                )
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(1200), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 10))),
                    Transaction("2", Money.ofMajor(8000), TransactionType.INCOME, "salary", dateTime = millisAt(LocalDate.of(2026, 5, 11))),
                )
            )

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.selectSegment("food")
                advanceUntilIdle()
                assertEquals("food", expectMostRecentItem().selectedSegmentId)

                viewModel.selectTab(AnalyticsTab.INCOME)
                advanceUntilIdle()

                val incomeState = expectMostRecentItem()
                assertEquals(AnalyticsTab.INCOME, incomeState.selectedTab)
                assertNull(incomeState.selectedSegmentId)
                assertEquals(Money.ofMajor(8000), incomeState.activeTabTotal)
                assertEquals(listOf("salary"), incomeState.categorySlices.map { it.categoryId })

                viewModel.selectTab(AnalyticsTab.DYNAMICS)
                advanceUntilIdle()

                val dynamicsState = expectMostRecentItem()
                assertEquals(AnalyticsTab.DYNAMICS, dynamicsState.selectedTab)
                assertEquals(Money.ZERO, dynamicsState.activeTabTotal)
                assertTrue(dynamicsState.categorySlices.isEmpty())
                assertEquals(1, transactionRepository.rangeRequestCount)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет выбор сектора и автоматический сброс [AnalyticsUiState.selectedSegmentId],
     * если выбранная категория исчезла из данных после удаления операции.
     */
    @Test
    fun selectSegment_updatesSelectionAndResetsWhenSliceDisappears() =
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
                    Transaction("2", Money.ofMajor(500), TransactionType.EXPENSE, "cafe", dateTime = millisAt(LocalDate.of(2026, 5, 6))),
                )
            )

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.selectSegment("cafe")
                advanceUntilIdle()
                assertEquals("cafe", expectMostRecentItem().selectedSegmentId)

                // Удаляем единственную операцию по "cafe" — сектор должен сброситься
                transactionRepository.setTransactions(
                    listOf(
                        Transaction("1", Money.ofMajor(1000), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 5))),
                    )
                )
                advanceUntilIdle()

                val updated = expectMostRecentItem()
                assertNull(updated.selectedSegmentId)
                assertEquals(listOf("food"), updated.categorySlices.map { it.categoryId })

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет расчёт светофора лимитов (`EXCEEDED`, `WARNING`, `OK`), сортировку по убыванию
     * процента расхода и фильтрацию невалидных/доходных категорий (`budgetLimit = null`, `0`, `INCOME`).
     */
    @Test
    fun budgetLimits_calculatesTrafficLightStatusesAndIgnoresInvalidLimits() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(
                    Category("cafe", "Кафе", CategoryType.EXPENSE, "ic_cafe", budgetLimit = Money.ofMajor(1000)),
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food", budgetLimit = Money.ofMajor(1000)),
                    Category("taxi", "Такси", CategoryType.EXPENSE, "ic_taxi", budgetLimit = Money.ofMajor(1000)),
                    Category("no_limit", "Без лимита", CategoryType.EXPENSE, "ic_other", budgetLimit = null),
                    Category("zero_limit", "Нулевой лимит", CategoryType.EXPENSE, "ic_other", budgetLimit = Money.ZERO),
                    Category("salary", "Зарплата", CategoryType.INCOME, "ic_salary", budgetLimit = Money.ofMajor(500)),
                )
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(1200), TransactionType.EXPENSE, "cafe", dateTime = millisAt(LocalDate.of(2026, 5, 5))),
                    Transaction("2", Money.ofMajor(850), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 6))),
                )
            )

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertTrue(state.showBudgetLimitsSection)
                assertEquals(listOf("cafe", "food", "taxi"), state.budgetLimits.map { it.categoryId })

                val exceeded = state.budgetLimits[0]
                assertEquals(BudgetLimitStatus.EXCEEDED, exceeded.status)
                assertEquals(120, exceeded.percent)
                assertEquals(1.2f, exceeded.progress, 1e-4f)
                assertEquals(Money.ofMajor(-200), exceeded.remaining)

                val warning = state.budgetLimits[1]
                assertEquals(BudgetLimitStatus.WARNING, warning.status)
                assertEquals(85, warning.percent)
                assertEquals(Money.ofMajor(150), warning.remaining)

                val okZeroSpent = state.budgetLimits[2]
                assertEquals(BudgetLimitStatus.OK, okZeroSpent.status)
                assertEquals(0, okZeroSpent.percent)
                assertEquals(Money.ZERO, okZeroSpent.spent)
                assertEquals(Money.ofMajor(1000), okZeroSpent.remaining)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет скрытие секции месячных лимитов на вкладке доходов и для периодов,
     * отличных от [AnalyticsPeriodType.MONTH] (`WEEK`, `YEAR`, `CUSTOM`).
     */
    @Test
    fun budgetLimits_hiddenOnIncomeTabAndNonMonthPeriods() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food", budgetLimit = Money.ofMajor(1000)),
                )
            )

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                assertTrue(expectMostRecentItem().showBudgetLimitsSection)

                viewModel.selectTab(AnalyticsTab.INCOME)
                advanceUntilIdle()
                val incomeState = expectMostRecentItem()
                assertFalse(incomeState.showBudgetLimitsSection)
                assertTrue(incomeState.budgetLimits.isEmpty())

                viewModel.selectTab(AnalyticsTab.EXPENSE)
                for (period in listOf(AnalyticsPeriodType.WEEK, AnalyticsPeriodType.YEAR, AnalyticsPeriodType.CUSTOM)) {
                    viewModel.selectPeriodType(period)
                    advanceUntilIdle()
                    val periodState = expectMostRecentItem()
                    assertFalse(periodState.showBudgetLimitsSection)
                    assertTrue(periodState.budgetLimits.isEmpty())
                }

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет навигацию по периодам и произвольный диапазон дат:
     * переключение в прошлый месяц фильтрует операции и включает кнопку «вперёд»,
     * возврат в текущий месяц блокирует её, а `selectCustomRange` нормализует перевёрнутые даты.
     */
    @Test
    fun periodNavigation_shiftsPeriodsAndFiltersTransactionsByRange() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"),
                )
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(700), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 4, 20))),
                    Transaction("2", Money.ofMajor(1500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 3))),
                    Transaction("3", Money.ofMajor(2500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 10))),
                )
            )

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val mayState = expectMostRecentItem()
                assertEquals(Money.ofMajor(4000), mayState.expenseTotal)
                assertFalse(mayState.canNavigateForward)

                viewModel.navigatePreviousPeriod()
                advanceUntilIdle()

                val aprilState = expectMostRecentItem()
                assertEquals(LocalDate.of(2026, 4, 1), aprilState.periodStartDate)
                assertEquals(LocalDate.of(2026, 4, 30), aprilState.periodEndDate)
                assertEquals(Money.ofMajor(700), aprilState.expenseTotal)
                assertTrue(aprilState.canNavigateForward)

                viewModel.navigateNextPeriod()
                advanceUntilIdle()

                val backToMay = expectMostRecentItem()
                assertEquals(LocalDate.of(2026, 5, 1), backToMay.periodStartDate)
                assertEquals(Money.ofMajor(4000), backToMay.expenseTotal)
                assertFalse(backToMay.canNavigateForward)

                viewModel.selectCustomRange(
                    startDate = LocalDate.of(2026, 5, 12),
                    endDate = LocalDate.of(2026, 5, 8),
                )
                advanceUntilIdle()

                val customState = expectMostRecentItem()
                assertEquals(AnalyticsPeriodType.CUSTOM, customState.periodType)
                assertEquals(LocalDate.of(2026, 5, 8), customState.periodStartDate)
                assertEquals(LocalDate.of(2026, 5, 12), customState.periodEndDate)
                assertEquals(Money.ofMajor(2500), customState.expenseTotal)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет синхронизацию вкладки «Динамика» (Вариант A):
     * - тап в «родном» масштабе (`MONTH/MONTHS`) меняет период `AnalyticsPeriodCard` без сдвига окна;
     * - тап в «неродном» масштабе (`DAYS` внутри `MONTH`) включает временный фокус и пересчитывает `AnalyticsSummaryCard`;
     * - `clearDynamicsFocus()` возвращает базовый период;
     * - `jumpToDynamicsPeak()` и `clearDynamicsFocus()` выполняют точный round-trip.
     */
    @Test
    fun dynamics_optionASyncNativeTapTempFocusAndPeakRoundTrip() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.setCategories(
                listOf(Category("food", "Продукты", CategoryType.EXPENSE, "ic_food")),
            )
            transactionRepository.setTransactions(
                listOf(
                    Transaction("1", Money.ofMajor(10_000), TransactionType.INCOME, "salary", dateTime = millisAt(LocalDate.of(2026, 4, 5))),
                    Transaction("2", Money.ofMajor(4_000), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 4, 12))),
                    Transaction("3", Money.ofMajor(20_000), TransactionType.INCOME, "salary", dateTime = millisAt(LocalDate.of(2026, 5, 2))),
                    Transaction("4", Money.ofMajor(7_500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 10))),
                    Transaction("5", Money.ofMajor(1_500), TransactionType.EXPENSE, "food", dateTime = millisAt(LocalDate.of(2026, 5, 11))),
                ),
            )

            val viewModel = createViewModel()
            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.selectTab(AnalyticsTab.DYNAMICS)
                advanceUntilIdle()

                val initialDyn = expectMostRecentItem()
                assertEquals(1, transactionRepository.rangeRequestCount)
                val initialWindowEnd = initialDyn.dynamics!!.window.windowEndKey
                assertFalse(initialDyn.dynamics.hasTemporaryFocus)
                assertEquals(Money.ofMajor(20_000), initialDyn.incomeTotal)
                assertEquals(Money.ofMajor(9_000), initialDyn.expenseTotal)

                // Родной тап по апрелю (initialWindowEnd - 1) меняет период, не сдвигая окно
                viewModel.toggleDynamicsBucket(initialWindowEnd - 1)
                advanceUntilIdle()
                val aprilDyn = expectMostRecentItem()
                assertEquals(LocalDate.of(2026, 4, 1), aprilDyn.periodStartDate)
                assertEquals(LocalDate.of(2026, 4, 30), aprilDyn.periodEndDate)
                assertEquals(initialWindowEnd, aprilDyn.dynamics!!.window.windowEndKey)
                assertFalse(aprilDyn.dynamics.hasTemporaryFocus)
                assertEquals(Money.ofMajor(10_000), aprilDyn.incomeTotal)

                // Переключаемся на май и переходим к пику расходов (10 мая)
                viewModel.toggleDynamicsBucket(initialWindowEnd)
                advanceUntilIdle()
                viewModel.jumpToDynamicsPeak()
                advanceUntilIdle()

                val peakDyn = expectMostRecentItem()
                assertTrue(peakDyn.dynamics!!.hasTemporaryFocus)
                assertEquals(LocalDate.of(2026, 5, 10), peakDyn.dynamics.activeScopeStart)
                assertEquals(Money.ZERO, peakDyn.incomeTotal)
                assertEquals(Money.ofMajor(7_500), peakDyn.expenseTotal)
                assertEquals(Money.ofMajor(-7_500), peakDyn.balanceTotal)
                assertEquals(BalanceTone.NEGATIVE, peakDyn.balanceTone)

                // Сброс фокуса возвращает масштаб месяцев и май
                viewModel.clearDynamicsFocus()
                advanceUntilIdle()

                val restoredDyn = expectMostRecentItem()
                assertFalse(restoredDyn.dynamics!!.hasTemporaryFocus)
                assertEquals(LocalDate.of(2026, 5, 1), restoredDyn.periodStartDate)
                assertEquals(Money.ofMajor(20_000), restoredDyn.incomeTotal)
                assertEquals(Money.ofMajor(9_000), restoredDyn.expenseTotal)

                // Смена типа периода на WEEK возвращает к родному масштабу WEEKS
                viewModel.selectPeriodType(AnalyticsPeriodType.WEEK)
                advanceUntilIdle()
                val weekDyn = expectMostRecentItem()
                assertFalse(weekDyn.dynamics!!.hasTemporaryFocus)
                assertEquals(
                    com.example.financetracker.feature.analytics.domain.CategoryChartScale.WEEKS,
                    weekDyn.dynamics.window.scale,
                )
                assertEquals(1, transactionRepository.rangeRequestCount)

                cancelAndIgnoreRemainingEvents()
            }
        }
}
