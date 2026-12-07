package com.example.financetracker.feature.profile.presentation.trash

import androidx.compose.runtime.Immutable
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.uikit.error.UiError

@Immutable
data class TrashUiState(
    val isLoading: Boolean = true,
    val deletedAccounts: List<Account> = emptyList(),
    val deletedTransactions: List<Transaction> = emptyList(),
    val allAccounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val error: UiError? = null
)