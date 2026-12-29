package com.example.financetracker.feature.profile.presentation.trash

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.onFailure
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.core.uikit.error.toUiError
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TrashViewModel(
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    /** Состояние ошибок одиночных асинхронных операций */
    private val _errorState = MutableStateFlow<UiError?>(null)

    /** Единый перехватчик исключений корутин */
    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("TrashViewModel", "Unhandled error", throwable)
        _errorState.update { UiError.UnknownError }
    }

    /** Реактивное состояние экрана */
    val uiState: StateFlow<TrashUiState> = combine(
        accountRepository.getAllAccounts().catch {
            _errorState.update { UiError.UnknownError }
            emit(emptyList())
        },
        accountRepository.getDeletedAccounts().catch {
            _errorState.update { UiError.UnknownError }
            emit(emptyList())
        },
        transactionRepository.getDeletedTransactions().catch {
            _errorState.update { UiError.UnknownError }
            emit(emptyList())
        },
        categoryRepository.getAllCategories().catch {
            _errorState.update { UiError.UnknownError }
            emit(emptyList())
        },
        _errorState
    ) { activeAccounts, deletedAccounts, deletedTransactions, categories, error ->
        TrashUiState(
            isLoading = false,
            deletedAccounts = deletedAccounts,
            deletedTransactions = deletedTransactions,
            allAccounts = activeAccounts + deletedAccounts,
            categories = categories,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrashUiState(isLoading = true)
    )

    // =========================================================================
    //  УПРАВЛЕНИЕ СЧЕТАМИ (ACCOUNTS MANAGEMENT)
    // =========================================================================

    /**
     * Восстанавливает счёт из корзины.
     */
    fun restoreAccount(accountId: String) {
        viewModelScope.launch(errorHandler) {
            accountRepository.restoreAccount(accountId)
        }
    }

    /**
     * Навсегда удаляет счёт из корзины (очистка).
     */
    fun purgeAccount(accountId: String) {
        viewModelScope.launch(errorHandler) {
            accountRepository.purgeAccount(accountId)
        }
    }

    /**
     * Очищает корзину (аккаунты).
     */
    fun purgeAllDeletedAccounts() {
        viewModelScope.launch(errorHandler) {
            accountRepository.purgeAllDeletedAccounts()
        }
    }

    // =========================================================================
    //  УПРАВЛЕНИЕ ОПЕРАЦИЯМИ (TRANSACTIONS MANAGEMENT)
    // =========================================================================

    fun restoreTransaction(transactionId: String) {
        viewModelScope.launch(errorHandler) {
            transactionRepository.restoreTransaction(transactionId)
                .onFailure { err -> _errorState.update { err.toUiError() } }
        }
    }

    fun purgeTransaction(transactionId: String) {
        viewModelScope.launch(errorHandler) {
            transactionRepository.purgeTransaction(transactionId)
                .onFailure { err -> _errorState.update { err.toUiError() } }
        }
    }

    fun purgeAllDeletedTransactions() {
        viewModelScope.launch(errorHandler) {
            transactionRepository.purgeAllDeletedTransactions()
        }
    }

    /**
     * Возвращает список операций для конкретного счёта с лимитом.
     */
    suspend fun getAccountTransactions(accountId: String, limit: Int = 100): List<Transaction> {
        return transactionRepository.getTransactionsByAccountId(accountId, limit)
    }

    // =========================================================================
    // 4. ОБРАБОТКА ОШИБОК (ERROR HANDLING)
    // =========================================================================

    /**
     * Сбрасывает текущую ошибку после её отображения пользователю (например, в Snackbar).
     */
    fun clearError() {
        _errorState.value = null
    }
}