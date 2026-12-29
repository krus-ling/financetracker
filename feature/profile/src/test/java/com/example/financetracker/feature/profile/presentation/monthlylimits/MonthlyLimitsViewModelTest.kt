package com.example.financetracker.feature.profile.presentation.monthlylimits

import app.cash.turbine.test
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.profile.testing.FakeCategoryRepository
import com.example.financetracker.feature.profile.testing.FakeTransactionRepository
import com.example.financetracker.feature.profile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

/** Проверяет месячную сводку и обновления лимитов через потоки репозиториев. */
@OptIn(ExperimentalCoroutinesApi::class)
class MonthlyLimitsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val categories = FakeCategoryRepository()
    private val transactions = FakeTransactionRepository()
    private val clock = Clock.fixed(
        Instant.parse("2025-03-15T12:00:00Z"),
        ZoneOffset.ofHours(5),
    )

    private fun createViewModel() = MonthlyLimitsViewModel(
        categoryRepository = categories,
        transactionRepository = transactions,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
        clock = clock,
    )

    private fun category(id: String, limit: Money? = null) = Category(
        id = id,
        name = id,
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_groceries",
        budgetLimit = limit,
    )

    private fun expense(
        id: String,
        categoryId: String,
        amount: Money,
        dateTime: Long = clock.millis(),
    ) = Transaction(
        id = id,
        categoryId = categoryId,
        amount = amount,
        type = TransactionType.EXPENSE,
        dateTime = dateTime,
    )

    @Test
    fun noLimits_showsExpenseCategoriesAndKeepsSummaryEmpty() =
        runTest(mainDispatcherRule.testDispatcher) {
            val food = category("food")
            val income = category("income").copy(type = CategoryType.INCOME)
            categories.setCategories(listOf(food, income))
            transactions.setTransactions(listOf(expense("1", food.id, Money(155_050))))

            createViewModel().uiState.test {
                assertTrue(awaitItem().isLoading)
                val state = awaitItem()

                assertFalse(state.isLoading)
                assertNull(state.error)
                assertEquals(YearMonth.of(2025, 3), state.month)
                assertTrue(state.withLimit.isEmpty())
                assertEquals(food, state.withoutLimit.single().category)
                assertEquals(Money(155_050), state.withoutLimit.single().spent)
                assertNull(state.withoutLimit.single().progress)
                assertEquals(Money.ZERO, state.totalSpent)
                assertEquals(Money.ZERO, state.totalLimit)
            }
        }

    @Test
    fun grouping_ignoresIncomeAndTreatsNonPositiveLimitsAsMissing() =
        runTest(mainDispatcherRule.testDispatcher) {
            categories.setCategories(
                listOf(
                    category("food", Money(100)),
                    category("zero", Money.ZERO),
                    category("negative", Money(-1)),
                    category("income", Money(500)).copy(type = CategoryType.INCOME),
                )
            )

            createViewModel().uiState.test {
                awaitItem()
                val state = awaitItem()

                assertEquals("food", state.withLimit.single().category.id)
                assertEquals(Money.ZERO, state.withLimit.single().spent)
                assertEquals(setOf("zero", "negative"), state.withoutLimit.map { it.category.id }.toSet())
                assertTrue(state.withoutLimit.all { it.limit == null && it.progress == null })
                assertEquals(Money(100), state.totalLimit)
            }
        }

    @Test
    fun summary_sumsOnlyLimitedCategoriesAndSortsByRatioInsteadOfAmount() =
        runTest(mainDispatcherRule.testDispatcher) {
            categories.setCategories(
                listOf(category("food", Money(10_000)), category("taxi", Money(1_000)), category("other"))
            )
            transactions.setTransactions(
                listOf(
                    expense("1", "food", Money(2_050)),
                    expense("2", "food", Money(3_001)),
                    expense("3", "taxi", Money(1_550)),
                    expense("4", "other", Money(9_000)),
                )
            )

            createViewModel().uiState.test {
                awaitItem()
                val state = awaitItem()

                assertEquals(listOf("taxi", "food"), state.withLimit.map { it.category.id })
                assertEquals(Money(5_051), state.withLimit.last().spent)
                assertEquals(1.55, requireNotNull(state.withLimit.first().progress), 0.000001)
                assertEquals(Money(9_000), state.withoutLimit.single().spent)
                assertEquals(Money(6_601), state.totalSpent)
                assertEquals(Money(11_000), state.totalLimit)
            }
        }

    @Test
    fun counters_changeAtEightyPercentAndAtTheExactLimit() =
        runTest(mainDispatcherRule.testDispatcher) {
            categories.setCategories(listOf(category("food", Money(10_000))))

            createViewModel().uiState.test {
                awaitItem()
                awaitItem()

                suspend fun checkCounters(spent: Long, normal: Int, warning: Int, reached: Int, exceeded: Int) {
                    transactions.setTransactions(listOf(expense("1", "food", Money(spent))))
                    val state = awaitItem()
                    assertEquals("normal at $spent", normal, state.normalCount)
                    assertEquals("warning at $spent", warning, state.warningCount)
                    assertEquals("reached at $spent", reached, state.reachedCount)
                    assertEquals("exceeded at $spent", exceeded, state.exceededCount)
                }

                checkCounters(7_999, normal = 1, warning = 0, reached = 0, exceeded = 0)
                checkCounters(8_000, normal = 0, warning = 1, reached = 0, exceeded = 0)
                checkCounters(9_999, normal = 0, warning = 1, reached = 0, exceeded = 0)
                checkCounters(10_000, normal = 0, warning = 0, reached = 1, exceeded = 0)
                checkCounters(10_001, normal = 0, warning = 0, reached = 0, exceeded = 1)
            }
        }

    @Test
    fun expenses_useLocalMonthBoundariesAndExcludeDeletedRowsIncomeAndTransfers() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Полночь первого числа в UTC+5 приходится на 19:00 предыдущего дня в UTC.
            val start = Instant.parse("2025-02-28T19:00:00Z").toEpochMilli()
            val end = Instant.parse("2025-03-31T19:00:00Z").toEpochMilli()
            categories.setCategories(listOf(category("food", Money(1_000))))
            transactions.setTransactions(
                listOf(
                    expense("1", "food", Money(100), start - 1),
                    expense("2", "food", Money(201), start),
                    expense("3", "food", Money(302), end - 1),
                    expense("4", "food", Money(400), end),
                    expense("5", "food", Money(500)).copy(isDeleted = true),
                    expense("6", "food", Money(600)).copy(type = TransactionType.INCOME),
                    expense("7", "food", Money(700)).copy(type = TransactionType.TRANSFER),
                )
            )

            createViewModel().uiState.test {
                awaitItem()
                val state = awaitItem()
                assertEquals(Money(503), state.withLimit.single().spent)
                assertEquals(Money(503), state.totalSpent)
            }
        }

    @Test
    fun updateBudgetLimit_movesCategoryAndPreservesEarlierExpenses() =
        runTest(mainDispatcherRule.testDispatcher) {
            categories.setCategories(listOf(category("food")))
            transactions.setTransactions(listOf(expense("1", "food", Money(850))))
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                assertEquals(Money(850), awaitItem().withoutLimit.single().spent)

                viewModel.updateBudgetLimit("food", Money(1_000))
                val created = awaitItem()
                assertTrue(created.withoutLimit.isEmpty())
                assertEquals(Money(1_000), created.withLimit.single().limit)
                assertEquals(Money(850), created.totalSpent)
                assertEquals(1, created.warningCount)

                viewModel.updateBudgetLimit("food", Money(800))
                val edited = awaitItem()
                assertEquals(Money(800), edited.totalLimit)
                assertEquals(0, edited.warningCount)
                assertEquals(1, edited.exceededCount)

                viewModel.updateBudgetLimit("food", null)
                val cleared = awaitItem()
                assertTrue(cleared.withLimit.isEmpty())
                assertEquals(Money(850), cleared.withoutLimit.single().spent)
                assertEquals(Money.ZERO, cleared.totalLimit)
                assertEquals(Money.ZERO, cleared.totalSpent)
                assertEquals(0, cleared.exceededCount)
            }
        }

    @Test
    fun invalidLimit_doesNotReplaceExistingLimit() =
        runTest(mainDispatcherRule.testDispatcher) {
            categories.setCategories(listOf(category("food", Money(500))))
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                assertEquals(Money(500), awaitItem().totalLimit)

                for (value in listOf(Money.ZERO, Money(-1))) {
                    viewModel.updateBudgetLimit("food", value)
                    runCurrent()
                    expectNoEvents()
                    assertEquals(Money(500), categories.getCategoryById("food")?.budgetLimit)
                }
            }
        }

    @Test
    fun loadFailure_finishesLoadingWithScreenError() =
        runTest(mainDispatcherRule.testDispatcher) {
            categories.flowException = IllegalStateException("Ошибка чтения")

            createViewModel().uiState.test {
                assertTrue(awaitItem().isLoading)
                val failed = awaitItem()
                assertFalse(failed.isLoading)
                assertEquals(UiError.UnknownError, failed.error)
                assertFalse(failed.isLimitUpdateFailed)
            }
        }

    @Test
    fun saveFailure_keepsDataAndAllowsAcknowledgementAndRetry() =
        runTest(mainDispatcherRule.testDispatcher) {
            categories.setCategories(listOf(category("food", Money(500))))
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                val original = awaitItem()
                categories.exceptionToThrow = IllegalStateException("Ошибка записи")
                viewModel.updateBudgetLimit("food", Money(900))
                assertEquals(original.copy(isLimitUpdateFailed = true), awaitItem())

                viewModel.onLimitUpdateErrorShown()
                assertEquals(original, awaitItem())

                categories.exceptionToThrow = null
                viewModel.updateBudgetLimit("food", Money(900))
                val saved = awaitItem()
                assertFalse(saved.isLimitUpdateFailed)
                assertEquals(Money(900), saved.totalLimit)
            }
        }

    @Test
    fun withoutLimit_sortsBySpentDescendingAndPutsOtherAtTheEnd() =
        runTest(mainDispatcherRule.testDispatcher) {
            val groceries = category("1").copy(name = "Продукты", isSystem = true)
            val clothes = category("2").copy(name = "Одежда", isSystem = false)
            val other = category("3").copy(name = "Другое", isSystem = true)

            categories.setCategories(listOf(other, groceries, clothes))
            transactions.setTransactions(
                listOf(
                    expense("e1", "2", Money(5_000)),
                    expense("e2", "3", Money(10_000)),
                    expense("e3", "1", Money(1_000)),
                )
            )

            createViewModel().uiState.test {
                awaitItem()
                val state = awaitItem()

                // clothes (5,000) > groceries (1,000) > other (10,000, but isSystem & "Другое" -> at the end)
                assertEquals(listOf("2", "1", "3"), state.withoutLimit.map { it.category.id })
            }
        }

    @Test
    fun hiddenCategory_isExcludedUntilRestoredAndKeepsSavedLimit() =
        runTest(mainDispatcherRule.testDispatcher) {
            val auto = category("auto", Money(8_000)).copy(isSystem = true, isHidden = false)
            val food = category("food", Money(20_000)).copy(isSystem = true, isHidden = false)
            categories.setCategories(listOf(auto, food))
            transactions.setTransactions(
                listOf(
                    expense("e1", "auto", Money(2_000)),
                    expense("e2", "food", Money(5_000)),
                )
            )

            createViewModel().uiState.test {
                awaitItem()
                val initial = awaitItem()
                assertEquals(2, initial.withLimit.size)
                assertEquals(Money(7_000), initial.totalSpent)
                assertEquals(Money(28_000), initial.totalLimit)

                categories.setCategoryHidden("auto", true)
                val hidden = awaitItem()
                assertEquals(listOf("food"), hidden.withLimit.map { it.category.id })
                assertEquals(Money(5_000), hidden.totalSpent)
                assertEquals(Money(20_000), hidden.totalLimit)

                categories.setCategoryHidden("auto", false)
                val restored = awaitItem()
                assertEquals(2, restored.withLimit.size)
                assertEquals(Money(7_000), restored.totalSpent)
                assertEquals(Money(28_000), restored.totalLimit)
                assertEquals(Money(8_000), restored.withLimit.first { it.category.id == "auto" }.limit)
            }
        }
}
