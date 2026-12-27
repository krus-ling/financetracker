package com.example.financetracker.feature.profile.presentation.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.sumOfMoney
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

/** Собирает список активных счетов, их балансы и количество счетов в корзине. */
class AccountsViewModel(
    accountRepository: AccountRepository,
) : ViewModel() {

    /** Состояние экрана счетов с итоговым балансом и распределением по типам. */
    val uiState: StateFlow<AccountsUiState> = combine(
        accountRepository.getAllAccounts().catch { emit(emptyList()) },
        accountRepository.getDeletedAccounts().catch { emit(emptyList()) },
    ) { accounts, deletedAccounts ->
        AccountsUiState(
            isLoading = false,
            accounts = accounts,
            totalBalance = accounts.sumOfMoney { it.balance },
            distribution = calculateDistribution(accounts),
            deletedAccountsCount = deletedAccounts.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AccountsUiState(),
    )

    /** Считает доли типов по положительным балансам активных счетов. */
    private fun calculateDistribution(accounts: List<Account>): List<AccountTypeShare> {
        val positiveBalances = accounts
            .groupingBy { it.type }
            .fold(0L) { sum, account -> sum + account.balance.minorUnits.coerceAtLeast(0L) }
            .filterValues { it > 0L }
        val positiveTotal = positiveBalances.values.sum()
        if (positiveTotal <= 0L) return emptyList()

        return positiveBalances.entries
            .sortedByDescending { it.value }
            .map { (type, minorUnits) ->
                val fraction = minorUnits.toFloat() / positiveTotal.toFloat()
                AccountTypeShare(
                    type = type,
                    amount = Money(minorUnits),
                    fraction = fraction,
                    percent = (fraction * 100f).roundToInt().coerceAtLeast(1),
                )
            }
    }
}