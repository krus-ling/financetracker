package com.example.financetracker.feature.profile.presentation.accounts

import app.cash.turbine.test
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money
import com.example.financetracker.feature.profile.testing.FakeAccountRepository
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
 * Юнит-тесты [AccountsViewModel].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var accountRepository: FakeAccountRepository

    @Before
    fun setUp() {
        accountRepository = FakeAccountRepository()
    }

    private fun createViewModel() = AccountsViewModel(
        accountRepository = accountRepository
    )

    /**
     * Проверяет расчёт UI-состояния при пустом списке счетов: нулевой баланс, пустая диаграмма
     * распределения и нулевые счетчики корзины.
     */
    @Test
    fun uiState_emptyAccounts_returnsZeroBalanceAndEmptyDistribution() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertTrue(state.accounts.isEmpty())
            assertEquals(Money.ZERO, state.totalBalance)
            assertTrue(state.distribution.isEmpty())
            assertEquals(0, state.deletedAccountsCount)

            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Проверяет расчёт общего баланса с учётом отрицательных счетов и формирование долей типов
     * распределения [AccountTypeShare] только по положительным остаткам с отсортированными процентами по убыванию.
     */
    @Test
    fun uiState_computesTotalBalanceAndDistributionOnlyOnPositiveBalances() = runTest(mainDispatcherRule.testDispatcher) {
        accountRepository.setAccounts(
            listOf(
                Account(id = "1", name = "Карта 1", balance = Money.ofMajor(30_000), type = AccountType.CARD),
                Account(id = "2", name = "Карта 2", balance = Money.ofMajor(-5_000), type = AccountType.CARD),
                Account(id = "3", name = "Заначка", balance = Money.ofMajor(10_000), type = AccountType.SAVINGS),
                Account(id = "4", name = "Наличные", balance = Money.ofMajor(10_000), type = AccountType.CASH)
            )
        )
        accountRepository.setDeletedAccounts(
            listOf(
                Account(id = "del_1", name = "Удаленный 1", balance = Money.ZERO, isDeleted = true),
                Account(id = "del_2", name = "Удаленный 2", balance = Money.ZERO, isDeleted = true)
            )
        )

        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertEquals(4, state.accounts.size)
            assertEquals(2, state.deletedAccountsCount)
            assertEquals(Money.ofMajor(45_000), state.totalBalance)

            assertEquals(3, state.distribution.size)
            assertEquals(AccountType.CARD, state.distribution[0].type)
            assertEquals(Money.ofMajor(30_000), state.distribution[0].amount)
            assertEquals(60, state.distribution[0].percent)

            assertEquals(AccountType.SAVINGS, state.distribution[1].type)
            assertEquals(Money.ofMajor(10_000), state.distribution[1].amount)
            assertEquals(20, state.distribution[1].percent)

            assertEquals(AccountType.CASH, state.distribution[2].type)
            assertEquals(Money.ofMajor(10_000), state.distribution[2].amount)
            assertEquals(20, state.distribution[2].percent)

            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Проверяет, что при отсутствии счетов с положительным балансом (только 0 ₽ или кредитные долги)
     * диаграмма распределения остаётся пустой без ошибки деления на ноль.
     */
    @Test
    fun uiState_allNonPositiveAccounts_returnsEmptyDistributionWithoutDivisionByZero() = runTest(mainDispatcherRule.testDispatcher) {
        accountRepository.setAccounts(
            listOf(
                Account(id = "1", name = "Кредитка", balance = Money.ofMajor(-10_000), type = AccountType.CARD),
                Account(id = "2", name = "Пустой", balance = Money.ZERO, type = AccountType.CASH)
            )
        )

        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertEquals(Money.ofMajor(-10_000), state.totalBalance)
            assertTrue(state.distribution.isEmpty())

            cancelAndIgnoreRemainingEvents()
        }
    }
}