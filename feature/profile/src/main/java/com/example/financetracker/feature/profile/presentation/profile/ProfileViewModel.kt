package com.example.financetracker.feature.profile.presentation.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.AppSettingsRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.core.uikit.error.UiError
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    accountRepository: AccountRepository,
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    private val appSettingsRepository: AppSettingsRepository,
) : ViewModel() {

    /** Обрабатывает ошибки сохранения пользовательских настроек. */
    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("ProfileViewModel", "Failed to save settings", throwable)
    }

    /** Количество удалённых счетов и операций в корзине. */
    private val trashCountsFlow = combine(
        accountRepository.getDeletedAccounts().catch { emit(emptyList()) },
        transactionRepository.getDeletedTransactions().catch { emit(emptyList()) },
    ) { accounts, transactions -> accounts.size to transactions.size }

    val uiState: StateFlow<ProfileUiState> = combine(
        accountRepository.getAllAccounts().catch { emit(emptyList()) },
        categoryRepository.getAllCategories().catch { emit(emptyList()) },
        transactionRepository.observeActiveTransactionCount().catch { emit(0) },
        trashCountsFlow,
        appSettingsRepository.observeSettings().catch { emit(AppSettings()) },
    ) { accounts, categories, transactionCount, trashCounts, settings ->
        val (deletedAccountsCount, deletedTransactionsCount) = trashCounts
        val visibleCategories = categories.filter { !it.isHidden }

        ProfileUiState(
            isLoading = false,
            accountsCount = accounts.size,
            totalBalance = accounts.sumOfMoney { it.balance },
            expenseCategoriesCount = visibleCategories.count { it.type == CategoryType.EXPENSE },
            incomeCategoriesCount = visibleCategories.count { it.type == CategoryType.INCOME },
            activeLimitsCount = visibleCategories.count {
                it.type == CategoryType.EXPENSE && it.budgetLimit?.isPositive == true
            },
            transactionsCount = transactionCount,
            deletedAccountsCount = deletedAccountsCount,
            deletedTransactionsCount = deletedTransactionsCount,
            themeMode = settings.themeMode,
            hideBalanceOnLaunch = settings.hideBalanceOnLaunch,
            quickAddDefaultMode = settings.quickAddDefaultMode,
            quickAddLongPressVoice = settings.quickAddLongPressVoice,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    /** Сохраняет выбранный режим оформления приложения. */
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch(errorHandler) {
            appSettingsRepository.setThemeMode(mode)
        }
    }

    /** Задаёт способ ввода при нажатии на «+» независимо от настройки удержания. */
    fun setQuickAddDefaultMode(mode: QuickAddDefaultMode) {
        viewModelScope.launch(errorHandler) {
            appSettingsRepository.setQuickAddDefaultMode(mode)
        }
    }

    /** Задаёт запуск голосового ввода при удержании кнопки добавления. */
    fun setQuickAddLongPressVoice(enabled: Boolean) {
        viewModelScope.launch(errorHandler) {
            appSettingsRepository.setQuickAddLongPressVoice(enabled)
        }
    }

    /** Задаёт скрытие баланса при запуске приложения. */
    fun setHideBalanceOnLaunch(hide: Boolean) {
        viewModelScope.launch(errorHandler) {
            appSettingsRepository.setHideBalanceOnLaunch(hide)
        }
    }
}