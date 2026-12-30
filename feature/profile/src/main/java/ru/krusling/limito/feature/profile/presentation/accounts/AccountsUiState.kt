package ru.krusling.limito.feature.profile.presentation.accounts

import ru.krusling.limito.core.model.Account
import ru.krusling.limito.core.model.AccountType
import ru.krusling.limito.core.model.Money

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