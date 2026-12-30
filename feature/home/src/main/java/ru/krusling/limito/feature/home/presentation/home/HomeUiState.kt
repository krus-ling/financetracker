package ru.krusling.limito.feature.home.presentation.home

import ru.krusling.limito.core.model.Account
import ru.krusling.limito.core.model.Category
import ru.krusling.limito.core.model.Money
import ru.krusling.limito.core.model.Transaction
import ru.krusling.limito.core.model.TransactionDayGroup
import ru.krusling.limito.core.uikit.error.UiError
import ru.krusling.limito.feature.home.domain.history.FilteredHistorySummary
import ru.krusling.limito.feature.home.domain.history.TransactionHistoryFilter

/**
 * Реактивное состояние главного экрана.
 *
 * Аннотация `@Immutable` намеренно снята: под Strong Skipping Mode стандартные `List`
 * сравниваются по ссылке за `O(1)` вместо глубокого `O(N)` `.equals()`.
 */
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
    val isBalanceHidden: Boolean = false,
    val historyFilter: TransactionHistoryFilter = TransactionHistoryFilter(),
    val filteredSummary: FilteredHistorySummary = FilteredHistorySummary(),
    val flatFilteredTransactions: List<Transaction> = emptyList(),
    val userName: String = "",
    val userAvatarPath: String? = null,
)
