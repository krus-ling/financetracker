package com.example.financetracker.feature.profile.presentation.profile

import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.QuickAddDefaultMode

data class ProfileUiState(
    val isLoading: Boolean = true,
    val accountsCount: Int = 0,
    val totalBalance: Money = Money.ZERO,
    val expenseCategoriesCount: Int = 0,
    val incomeCategoriesCount: Int = 0,
    val activeLimitsCount: Int = 0,
    val transactionsCount: Int = 0,
    val deletedAccountsCount: Int = 0,
    val deletedTransactionsCount: Int = 0,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val hideBalanceOnLaunch: Boolean = false,
    val quickAddDefaultMode: QuickAddDefaultMode = QuickAddDefaultMode.MANUAL,
    /** Сохранённый выбор пользователя, в том числе при голосовом вводе по нажатию. */
    val quickAddLongPressVoice: Boolean = true,
) {
    val totalCategoriesCount: Int
        get() = expenseCategoriesCount + incomeCategoriesCount

    val totalTrashCount: Int
        get() = deletedAccountsCount + deletedTransactionsCount
}