package com.example.financetracker.feature.profile.presentation.accounts

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money

data class AccountTypeShare(
    val type: AccountType,
    val amount: Money,
    val fraction: Float,
    val percent: Int,
)

data class AccountsUiState(
    val isLoading: Boolean = true,
    val accounts: List<Account> = emptyList(),
    val totalBalance: Money = Money.ZERO,
    val distribution: List<AccountTypeShare> = emptyList(),
    val deletedAccountsCount: Int = 0,
)