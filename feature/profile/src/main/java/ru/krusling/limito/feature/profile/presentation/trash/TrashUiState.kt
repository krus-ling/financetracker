package ru.krusling.limito.feature.profile.presentation.trash

import ru.krusling.limito.core.model.Account
import ru.krusling.limito.core.model.Category
import ru.krusling.limito.core.model.Transaction
import ru.krusling.limito.core.uikit.error.UiError

data class TrashUiState(
    val isLoading: Boolean = true,
    val deletedAccounts: List<Account> = emptyList(),
    val deletedTransactions: List<Transaction> = emptyList(),
    val allAccounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val error: UiError? = null
)