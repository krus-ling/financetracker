package com.example.financetracker.feature.analytics.presentation.categorydetail

import app.cash.turbine.test
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.analytics.domain.CategoryChartEngine
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import com.example.financetracker.feature.analytics.testing.FakeAccountRepository
import com.example.financetracker.feature.analytics.testing.FakeCategoryRepository
import com.example.financetracker.feature.analytics.testing.FakeTransactionRepository
import com.example.financetracker.feature.analytics.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart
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
        today: LocalDate = LocalDate.of(2026, 12, 31),
        repository: TransactionRepository = transactionRepository,
    ): CategoryAnalyticsViewModel = CategoryAnalyticsViewModel(
        categoryId = categoryId,
        periodType = periodType,
        periodStartDate = startDate,
        periodEndDate = endDate,
        transactionRepository = repository,
        categoryRepository = categoryRepository,
        accountRepository = accountRepository,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
        zoneId = utcZone,
        todayProvider = { today },
    )

    /** Свайп и смена масштаба без фокуса сохраняют интервал SQL-запроса, фокус августа меняет долю и месяц лимита. */
    @Test
    fun chartNavigation_queriesSummaryOnlyWhenActiveDatesChange() =
        runTest(mainDispatcherRule.testDispatcher) {
            val august = LocalDate.of(2026, 8, 10)
            val december = LocalDate.of(2026, 12, 21)
            val decemberStart = december.withDayOfMonth(1)
            categoryRepository.setCategories(
                listOf(Category("food", "Продукты", CategoryType.EXPENSE, "ic_food", budgetLimit = Money.ofMajor(500))),
            )
            transactionRepository.setTransactions(
                listOf(
                    expense("history", 10, LocalDate.of(2026, 1, 1)),
                    expense("august", 300, august),
                    expense("august-other", 100, august, "cafe"),
                    expense("december", 150, december),
                    expense("december-other", 450, december, "cafe"),
                ),
            )

            val repository = transactionRepository
            val summaryRanges = mutableListOf<Pair<Long, Long>>()
            val subscriptions = mutableListOf<Pair<Long, Long>>()
            val recordingRepository = object : TransactionRepository by repository {
                override fun observeTransactionsByCategoryIdByRange(
                    categoryId: String,
                    startTime: Long,
                    endTime: Long,
                ): Flow<List<Transaction>> =
                    repository.observeTransactionsByCategoryIdByRange(categoryId, startTime, endTime)
                        .onStart { subscriptions += startTime to endTime }

                override fun getMonthlySummary(startTime: Long, endTime: Long): Flow<MonthlySummary> {
                    summaryRanges += startTime to endTime
                    return repository.getMonthlySummary(startTime, endTime)
                }
            }

            val viewModel = createViewModel(
                startDate = decemberStart,
                endDate = december.withDayOfMonth(31),
                today = december,
                repository = recordingRepository,
            )
            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                assertEquals(25, expectMostRecentItem().sharePercent)
                assertEquals(listOf(0L to Long.MAX_VALUE), subscriptions)
                assertEquals(1, summaryRanges.size)

                viewModel.panChart(-1)
                advanceUntilIdle()
                assertTrue(expectMostRecentItem().chartWindow!!.canPanNext)
                viewModel.selectChartScale(CategoryChartScale.WEEKS)
                advanceUntilIdle()
                assertEquals(CategoryChartScale.WEEKS, expectMostRecentItem().chartWindow!!.scale)
                viewModel.selectChartScale(CategoryChartScale.MONTHS)
                viewModel.jumpToPeriodEnd()
                advanceUntilIdle()
                assertEquals(1, summaryRanges.size)
                assertEquals(listOf(0L to Long.MAX_VALUE), subscriptions)

                val focusKey = CategoryChartEngine.bucketKey(august, CategoryChartScale.MONTHS)
                viewModel.toggleBarFocus(focusKey)
                advanceUntilIdle()
                val focused = expectMostRecentItem()
                assertEquals(75, focused.sharePercent)
                assertEquals(YearMonth.of(2026, 8), focused.limitMonth)
                assertEquals(Money.ofMajor(300), checkNotNull(focused.limitProgress).spent)
                assertEquals(Money.ofMajor(450), focused.visibleWindowTotal)
                assertEquals(august, focused.dayGroups.single().date)
                assertEquals(decemberStart, focused.basePeriodStartDate)
                assertEquals(2, summaryRanges.size)

                viewModel.clearBarFocus()
                advanceUntilIdle()
                val cleared = expectMostRecentItem()
                assertEquals(25, cleared.sharePercent)
                assertEquals(YearMonth.from(december), cleared.limitMonth)
                val september = august.plusMonths(1).withDayOfMonth(1)
                assertEquals(
                    listOf(
                        millisAt(decemberStart, 0) to millisAt(december.plusDays(1), 0),
                        millisAt(august.withDayOfMonth(1), 0) to millisAt(september, 0),
                        millisAt(decemberStart, 0) to millisAt(december.plusDays(1), 0),
                    ),
                    summaryRanges,
                )
                assertEquals(listOf(0L to Long.MAX_VALUE), subscriptions)
            }
        }

    /** Проверяет переход к пику, обратимый щипок и сброс графика при выборе нового периода. */
    @Test
    fun chartNavigation_movesToPeakAndRestoresBasePeriodWhenSelectingDates() =
        runTest(mainDispatcherRule.testDispatcher) {
            val peakDay = LocalDate.of(2026, 5, 12)
            val today = LocalDate.of(2026, 5, 31)
            categoryRepository.setCategories(listOf(Category("food", "Продукты", CategoryType.EXPENSE, "ic_food")))
            transactionRepository.setTransactions(listOf(expense("peak", 350, peakDay)))

            val viewModel = createViewModel(today = today)
            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                expectMostRecentItem()
                viewModel.jumpToPeak()
                advanceUntilIdle()
                val peak = expectMostRecentItem()
                val window = checkNotNull(peak.chartWindow)
                assertEquals(CategoryChartScale.DAYS, window.scale)
                assertEquals(peakDay.toEpochDay(), peak.focusedBucketKey)
                assertEquals(peakDay.plusDays(3).toEpochDay(), window.windowEndKey)

                viewModel.zoomChart(CategoryChartScale.MONTHS, 0.6f)
                advanceUntilIdle()
                assertEquals(CategoryChartScale.MONTHS, expectMostRecentItem().chartWindow!!.scale)
                viewModel.zoomChart(CategoryChartScale.DAYS, 0.2f)
                advanceUntilIdle()
                val restored = expectMostRecentItem()
                assertEquals(window.windowEndKey, restored.chartWindow!!.windowEndKey)
                assertEquals(peak.focusedBucketKey, restored.focusedBucketKey)

                viewModel.selectPeriodPreset(CategoryPeriodPreset.LAST_15_DAYS)
                advanceUntilIdle()
                val preset = expectMostRecentItem()
                assertEquals(today.minusDays(14), preset.basePeriodStartDate)
                assertEquals(today, preset.basePeriodEndDate)
                assertNull(preset.focusedBucketKey)
                assertEquals(CategoryChartScale.WEEKS, preset.chartWindow!!.scale)

                viewModel.selectCustomPeriod(peakDay, peakDay)
                advanceUntilIdle()
                val custom = expectMostRecentItem()
                assertEquals(AnalyticsPeriodType.CUSTOM, custom.basePeriodType)
                assertEquals(peakDay, custom.activeScope.startDate)
                assertEquals(peakDay, custom.activeScope.endDate)
                assertEquals(CategoryChartScale.DAYS, custom.chartWindow!!.scale)
                assertEquals(Money.ofMajor(350), custom.periodTotal)
            }
        }

    /** Сброс фокуса повторным нажатием восстанавливает выбранный пресет, сводку и операции. */
    @Test
    fun barFocus_reselectingSameBucketRestoresLast15Days() =
        runTest(mainDispatcherRule.testDispatcher) {
            val today = LocalDate.of(2026, 5, 31)
            val focusDate = LocalDate.of(2026, 5, 20)
            categoryRepository.setCategories(
                listOf(Category("food", "Продукты", CategoryType.EXPENSE, "ic_food", budgetLimit = Money.ofMajor(500))),
            )
            transactionRepository.setTransactions(
                listOf(expense("focus", 100, focusDate), expense("later", 200, today)),
            )

            val viewModel = createViewModel(today = today)
            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                expectMostRecentItem()

                viewModel.selectPeriodPreset(CategoryPeriodPreset.LAST_15_DAYS)
                advanceUntilIdle()
                val base = expectMostRecentItem()
                val focusKey = CategoryChartEngine.bucketKey(focusDate, CategoryChartScale.WEEKS)
                viewModel.toggleBarFocus(focusKey)
                advanceUntilIdle()
                val focused = expectMostRecentItem()
                assertEquals(focusKey, focused.focusedBucketKey)
                assertEquals(today.minusDays(14), focused.basePeriodStartDate)
                assertEquals(Money.ofMajor(100), focused.periodTotal)
                assertEquals(focused.activeScope, focused.insights?.scope)
                assertEquals(Money.ofMajor(100), checkNotNull(focused.insights).total)
                assertEquals(listOf(focusDate), focused.dayGroups.map { it.date })

                viewModel.toggleBarFocus(focusKey)
                advanceUntilIdle()
                val restored = expectMostRecentItem()
                assertNull(restored.focusedBucketKey)
                assertEquals(base.activeScope, restored.activeScope)
                assertEquals(base.periodTotal, restored.periodTotal)
                assertEquals(base.insights, restored.insights)
                assertEquals(base.dayGroups, restored.dayGroups)

                viewModel.toggleBarFocus(focusKey)
                advanceUntilIdle()
                assertEquals(focusKey, expectMostRecentItem().focusedBucketKey)
                viewModel.selectCustomPeriod(today.minusDays(3), today)
                advanceUntilIdle()
                val custom = expectMostRecentItem()
                assertNull(custom.focusedBucketKey)
                assertEquals(CategoryChartScale.DAYS, custom.chartWindow!!.scale)
                assertEquals(today.minusDays(3), custom.activeScope.startDate)
            }
        }

    /** Пик годовой сводки выбирает месяц, пик дохода выбирает день крупнейшей выплаты. */
    @Test
    fun jumpToPeak_focusesMonthForAnnualPeakAndDayForLargestPayout() =
        runTest(mainDispatcherRule.testDispatcher) {
            val today = LocalDate.of(2026, 5, 31)
            val april = LocalDate.of(2026, 4, 17)
            val may = LocalDate.of(2026, 5, 15)
            categoryRepository.setCategories(
                listOf(
                    Category("food", "Продукты", CategoryType.EXPENSE, "ic_food"),
                    Category("salary", "Зарплата", CategoryType.INCOME, "ic_salary"),
                ),
            )
            transactionRepository.setTransactions(
                listOf(
                    expense("april", 500, april),
                    expense("may", 100, may),
                    Transaction("payout", Money.ofMajor(1000), TransactionType.INCOME, "salary", dateTime = millisAt(may)),
                ),
            )

            val annual = createViewModel(
                periodType = AnalyticsPeriodType.YEAR,
                startDate = today.withDayOfYear(1),
                endDate = today,
                today = today,
            )
            annual.uiState.test {
                awaitItem()
                advanceUntilIdle()
                expectMostRecentItem()
                annual.selectChartScale(CategoryChartScale.YEARS)
                advanceUntilIdle()
                assertEquals(CategoryChartScale.YEARS, expectMostRecentItem().chartWindow!!.scale)

                annual.jumpToPeak()
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertEquals(CategoryChartScale.MONTHS, state.chartWindow!!.scale)
                assertEquals(CategoryChartEngine.bucketKey(april, CategoryChartScale.MONTHS), state.focusedBucketKey)
                assertEquals(april.withDayOfMonth(1), state.activeScope.startDate)
            }

            val income = createViewModel(categoryId = "salary", today = today)
            income.uiState.test {
                awaitItem()
                advanceUntilIdle()
                expectMostRecentItem()

                income.jumpToPeak()
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertEquals(CategoryChartScale.DAYS, state.chartWindow!!.scale)
                assertEquals(may.toEpochDay(), state.focusedBucketKey)
                assertEquals(may, state.activeScope.startDate)
            }
        }

    /** Сброс после jumpToPeak возвращает к выбранному месяцу; обычный переход между месяцами — нет. */
    @Test
    fun clearBarFocus_restoresMonthOnlyAfterJumpToPeak() =
        runTest(mainDispatcherRule.testDispatcher) {
            val today = LocalDate.of(2026, 12, 25)
            val nov = LocalDate.of(2026, 11, 10)
            val decPeak = LocalDate.of(2026, 12, 18)
            categoryRepository.setCategories(listOf(Category("food", "Продукты", CategoryType.EXPENSE, "ic_food")))
            transactionRepository.setTransactions(
                listOf(expense("nov", 200, nov), expense("dec", 500, decPeak)),
            )

            val viewModel = createViewModel(
                startDate = today.withDayOfMonth(1),
                endDate = today,
                today = today,
            )
            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                expectMostRecentItem()

                val decKey = CategoryChartEngine.bucketKey(decPeak, CategoryChartScale.MONTHS)
                val novKey = CategoryChartEngine.bucketKey(nov, CategoryChartScale.MONTHS)

                // Декабрь → Максимум за день → сброс возвращает обратно в Месяцы с фокусом на Декабрь
                viewModel.toggleBarFocus(decKey)
                advanceUntilIdle()
                assertEquals(decKey, expectMostRecentItem().focusedBucketKey)

                viewModel.jumpToPeak()
                advanceUntilIdle()
                val peakState = expectMostRecentItem()
                assertEquals(CategoryChartScale.DAYS, peakState.chartWindow!!.scale)
                assertEquals(decPeak.toEpochDay(), peakState.focusedBucketKey)

                viewModel.clearBarFocus()
                advanceUntilIdle()
                val backToDec = expectMostRecentItem()
                assertEquals(CategoryChartScale.MONTHS, backToDec.chartWindow!!.scale)
                assertEquals(decKey, backToDec.focusedBucketKey)

                // Второй сброс снимает фокус полностью
                viewModel.clearBarFocus()
                advanceUntilIdle()
                assertNull(expectMostRecentItem().focusedBucketKey)

                // Декабрь → Ноябрь → сброс НЕ возвращает в Декабрь
                viewModel.toggleBarFocus(decKey)
                advanceUntilIdle()
                viewModel.toggleBarFocus(novKey)
                advanceUntilIdle()
                assertEquals(novKey, expectMostRecentItem().focusedBucketKey)

                viewModel.clearBarFocus()
                advanceUntilIdle()
                val cleared = expectMostRecentItem()
                assertEquals(CategoryChartScale.MONTHS, cleared.chartWindow!!.scale)
                assertNull(cleared.focusedBucketKey)
            }
        }

    /** Создаёт операцию расхода в полдень по UTC. */
    private fun expense(id: String, major: Long, date: LocalDate, categoryId: String = "food") =
        Transaction(id, Money.ofMajor(major), TransactionType.EXPENSE, categoryId, dateTime = millisAt(date))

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
                val chart = checkNotNull(state.chartWindow)
                assertFalse(chart.showLimitLine)
                assertFalse(chart.buckets.last { it.isInVisibleWindow }.isOverLimit)
                assertEquals(60, state.sharePercent)
                assertEquals(Money.ofMajor(6000), state.periodTotal)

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
                assertFalse(checkNotNull(initiallyWithoutLimit.chartWindow).buckets.last { it.isInVisibleWindow }.isOverLimit)

                viewModel.updateBudgetLimit(Money.ofMajor(1500))
                advanceUntilIdle()

                val withExceededLimit = expectMostRecentItem()
                val exceededProgress = checkNotNull(withExceededLimit.limitProgress)
                assertEquals(Money.ofMajor(1500), exceededProgress.limit)
                assertEquals(BudgetLimitStatus.EXCEEDED, exceededProgress.status)
                assertTrue(checkNotNull(withExceededLimit.chartWindow).buckets.last { it.isInVisibleWindow }.isOverLimit)

                viewModel.updateBudgetLimit(null)
                advanceUntilIdle()

                val afterRemove = expectMostRecentItem()
                assertNull(afterRemove.limitProgress)
                assertFalse(checkNotNull(afterRemove.chartWindow).buckets.last { it.isInVisibleWindow }.isOverLimit)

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
