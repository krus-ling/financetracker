package com.example.financetracker.feature.home.presentation.home

import androidx.compose.runtime.Immutable
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionDayGroup
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.home.domain.history.FilteredHistorySummary
import com.example.financetracker.feature.home.domain.history.TransactionHistoryFilter

@Immutable
data class HomeUiState(
    val isLoading: Boolean = true,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val recentTransaction: List<Transaction> = emptyList(),
    val groupedDays: List<TransactionDayGroup> = emptyList(),
    val totalBalance: Money = Money.ZERO,
    val monthlyIncome: Money = Money.ZERO,
    val monthlyExpense: Money = Money.ZERO,
    val currentMonthName: String = "",
    val deletedAccounts: List<Account> = emptyList(),
    val error: UiError? = null,
    // Дозагрузка истории
    val isLoadingMore: Boolean = false,
    // Есть ли еще что подгружать
    val hasMoreTransactions: Boolean = true,
    val learnedCategoryKeywords: Map<String, String> = emptyMap(),
    val learnedAccountAliases: Map<String, String> = emptyMap(),
    val isBalanceHidden: Boolean = false,
    val recentFastInputPhrases: List<String> = emptyList(),
    val historyFilter: TransactionHistoryFilter = TransactionHistoryFilter(),
    val filteredSummary: FilteredHistorySummary = FilteredHistorySummary(),
    val flatFilteredTransactions: List<Transaction> = emptyList(),
    val userName: String = "",
    val userAvatarPath: String? = null,
)