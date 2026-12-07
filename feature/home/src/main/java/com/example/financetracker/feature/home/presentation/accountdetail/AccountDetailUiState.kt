package com.example.financetracker.feature.home.presentation.accountdetail

import androidx.compose.runtime.Immutable
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.TransactionDayGroup
import com.example.financetracker.core.uikit.error.UiError

@Immutable
data class AccountDetailUiState(
    val isLoading: Boolean = true,
    val account: Account? = null,
    val allAccounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val groupedDays: List<TransactionDayGroup> = emptyList(),
    val monthlySummary: MonthlySummary = MonthlySummary(),
    val currentMonthName: String = "",
    val isLoadingMore: Boolean = false,
    val hasMoreTransactions: Boolean = true,
    val error: UiError? = null,
)