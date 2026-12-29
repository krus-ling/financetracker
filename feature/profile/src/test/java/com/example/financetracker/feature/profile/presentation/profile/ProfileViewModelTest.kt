package com.example.financetracker.feature.profile.presentation.profile

import app.cash.turbine.test
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.feature.profile.testing.FakeAccountRepository
import com.example.financetracker.feature.profile.testing.FakeAppSettingsRepository
import com.example.financetracker.feature.profile.testing.FakeCategoryRepository
import com.example.financetracker.feature.profile.testing.FakeTransactionRepository
import com.example.financetracker.feature.profile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Юнит-тесты [ProfileViewModel].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var accountRepository: FakeAccountRepository
    private lateinit var transactionRepository: FakeTransactionRepository
    private lateinit var categoryRepository: FakeCategoryRepository
    private lateinit var appSettingsRepository: FakeAppSettingsRepository

    @Before
    fun setUp() {
        accountRepository = FakeAccountRepository()
        transactionRepository = FakeTransactionRepository()
        categoryRepository = FakeCategoryRepository()
        appSettingsRepository = FakeAppSettingsRepository()
    }

    private fun createViewModel() = ProfileViewModel(
        accountRepository = accountRepository,
        transactionRepository = transactionRepository,
        categoryRepository = categoryRepository,
        appSettingsRepository = appSettingsRepository
    )

    /**
     * Проверяет точную агрегацию всех метрик профиля: количества счетов, итогового баланса,
     * разделения категорий на расходы и доходы, подсчёта только активных лимитов (игнорирует 0 ₽ и доходы),
     * числа активных транзакций и количества удалённых объектов в корзине.
     */
    @Test
    fun uiState_aggregatesProfileMetricsCorrectly() = runTest(mainDispatcherRule.testDispatcher) {
        accountRepository.setAccounts(
            listOf(
                Account(id = "1", name = "Карта", balance = Money.ofMajor(10_000)),
                Account(id = "2", name = "Наличные", balance = Money.ofMajor(5_000))
            )
        )
        accountRepository.setDeletedAccounts(
            listOf(Account(id = "del_acc", name = "Удаленный", balance = Money.ZERO, isDeleted = true))
        )

        categoryRepository.setCategories(
            listOf(
                Category(id = "1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_food", budgetLimit = Money.ofMajor(20_000)),
                Category(id = "2", name = "Кафе", type = CategoryType.EXPENSE, iconRes = "ic_cafe", budgetLimit = Money.ZERO),
                Category(id = "3", name = "Транспорт", type = CategoryType.EXPENSE, iconRes = "ic_transport", budgetLimit = null),
                Category(id = "4", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_salary", budgetLimit = Money.ofMajor(50_000)),
                Category(id = "5", name = "Авто", type = CategoryType.EXPENSE, iconRes = "ic_car", budgetLimit = Money.ofMajor(8_000), isSystem = true, isHidden = true),
                Category(id = "6", name = "Инвестиции", type = CategoryType.INCOME, iconRes = "ic_invest", isSystem = true, isHidden = true),
            )
        )

        transactionRepository.setTransactions(
            listOf(
                Transaction(id = "1", amount = Money.ofMajor(500), categoryId = "1", accountId = "1", type = TransactionType.EXPENSE, dateTime = System.currentTimeMillis()),
                Transaction(id = "2", amount = Money.ofMajor(1000), categoryId = "1", accountId = "1", type = TransactionType.EXPENSE, dateTime = System.currentTimeMillis())
            )
        )
        transactionRepository.setDeletedTransactions(
            listOf(
                Transaction(id = "del_tx_1", amount = Money.ofMajor(100), categoryId = "1", accountId = "1", type = TransactionType.EXPENSE, dateTime = System.currentTimeMillis(), isDeleted = true),
                Transaction(id = "del_tx_2", amount = Money.ofMajor(200), categoryId = "1", accountId = "1", type = TransactionType.EXPENSE, dateTime = System.currentTimeMillis(), isDeleted = true)
            )
        )

        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertEquals(2, state.accountsCount)
            assertEquals(Money.ofMajor(15_000), state.totalBalance)
            assertEquals(3, state.expenseCategoriesCount)
            assertEquals(1, state.incomeCategoriesCount)
            assertEquals(4, state.totalCategoriesCount)
            assertEquals(1, state.activeLimitsCount)
            assertEquals(2, state.transactionsCount)
            assertEquals(1, state.deletedAccountsCount)
            assertEquals(2, state.deletedTransactionsCount)
            assertEquals(3, state.totalTrashCount)

            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Проверяет, что методы [ProfileViewModel.setThemeMode] и [ProfileViewModel.setHideBalanceOnLaunch]
     * обновляют настройки приложения через репозиторий и публикуют их в [ProfileUiState].
     */
    @Test
    fun setThemeModeAndSetHideBalanceOnLaunch_updateSettingsAndUiState() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()

            val initial = expectMostRecentItem()
            assertEquals(AppThemeMode.SYSTEM, initial.themeMode)
            assertFalse(initial.hideBalanceOnLaunch)

            viewModel.setThemeMode(AppThemeMode.DARK)
            viewModel.setHideBalanceOnLaunch(true)
            advanceUntilIdle()

            val updated = expectMostRecentItem()
            assertEquals(AppThemeMode.DARK, updated.themeMode)
            assertTrue(updated.hideBalanceOnLaunch)

            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Проверяет обновление настроек быстрого добавления и сохранение выбора удержания
     * при переключении короткого нажатия на голосовой ввод и обратно.
     */
    @Test
    fun setQuickAddSettings_updatesUiStateAndPreservesLongPressVoice() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()

            val initial = expectMostRecentItem()
            assertEquals(QuickAddDefaultMode.MANUAL, initial.quickAddDefaultMode)
            assertTrue(initial.quickAddLongPressVoice)

            viewModel.setQuickAddDefaultMode(QuickAddDefaultMode.VOICE)
            advanceUntilIdle()

            val voiceState = expectMostRecentItem()
            assertEquals(QuickAddDefaultMode.VOICE, voiceState.quickAddDefaultMode)
            assertTrue(voiceState.quickAddLongPressVoice)

            viewModel.setQuickAddLongPressVoice(false)
            viewModel.setQuickAddDefaultMode(QuickAddDefaultMode.FAST_TEXT)
            advanceUntilIdle()

            val textState = expectMostRecentItem()
            assertEquals(QuickAddDefaultMode.FAST_TEXT, textState.quickAddDefaultMode)
            assertFalse(textState.quickAddLongPressVoice)

            cancelAndIgnoreRemainingEvents()
        }
    }
}