package com.example.financetracker.feature.home.presentation.accountdetail

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionDayGroup
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.home.util.DateTimeUtils
import com.example.financetracker.feature.home.util.groupTransactionByDay
import com.example.financetracker.feature.home.util.mergeTransactionDayGroups
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PagingData(
    val transactions: List<Transaction> = emptyList(),
    val groupedDays: List<TransactionDayGroup> = emptyList(),
    val hasMore: Boolean = true,
    val isLoadingMore: Boolean = false,
)

class AccountDetailViewModel(
    private val accountId: String,
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _pagedState = MutableStateFlow(PagingData())

    /** Состояние ошибок одиночных асинхронных операций */
    private val _errorState = MutableStateFlow<UiError?>(null)

    /** Единый перехватчик исключений корутин */
    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("AccountDetailViewModel", "Unhandled error", throwable)
        _errorState.update { UiError.UnknownError }
    }

    // Все счета
    private val accountsFlow = combine(
        accountRepository.getAllAccounts().catch {
            _errorState.update { UiError.UnknownError }
            emit(emptyList())
        },
        accountRepository.getDeletedAccounts().catch {
            _errorState.update { UiError.UnknownError }
            emit(emptyList())
        }
    ) { active, deleted -> active + deleted }

    // Keyset-пагинация + фоновая группировка по дням
    @OptIn(ExperimentalCoroutinesApi::class)
    private val transactionPagingFlow: Flow<PagingData> = run {
        val dbRefresh = transactionRepository.observeTransactionsChanges()
            .catch {
                _errorState.update { UiError.UnknownError }
            }
            .flatMapLatest {
                flow {
                    val current = _pagedState.value
                    val windowSize = maxOf(PAGE_SIZE, current.transactions.size)
                    val list = transactionRepository.getAccountTransactionsPage(accountId, windowSize)
                    val grouped = withContext(defaultDispatcher) {
                        groupTransactionByDay(list, presorted = true)
                    }
                    val refreshed = PagingData(
                        transactions = list,
                        groupedDays = grouped,
                        hasMore = list.size >= windowSize,
                        isLoadingMore = false,
                    )
                    _pagedState.value = refreshed
                    emit(refreshed)
                }
            }
        combine(_pagedState, dbRefresh) { state, _ -> state }
            .distinctUntilChanged()
    }

    // Сводка за месяц
    private val monthlySummaryFlow: Flow<MonthlySummary> = run {
        val (start, end) = DateTimeUtils.getCurrentMonthRange()
        transactionRepository.getMonthlySummaryByAccountId(accountId, start, end)
            .catch { emit(MonthlySummary()) }
    }

    /** Реактивное состояние экрана */
    val uiState: StateFlow<AccountDetailUiState> = combine(
        accountsFlow,
        transactionPagingFlow,
        categoryRepository.getAllCategories().catch {
            _errorState.update { UiError.UnknownError }
            emit(emptyList())
        },
        monthlySummaryFlow,
        _errorState
    ) { allAccounts, paging, categories, summary, error ->
        val account = allAccounts.find { it.id == accountId }
        AccountDetailUiState(
            isLoading = false,
            account = account,
            allAccounts = allAccounts,
            categories = categories,
            groupedDays = paging.groupedDays,
            monthlySummary = if (account?.isDeleted == true) MonthlySummary() else summary,
            currentMonthName = DateTimeUtils.getCurrentMonthName(),
            isLoadingMore = paging.isLoadingMore,
            hasMoreTransactions = paging.hasMore,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AccountDetailUiState(isLoading = true)
    )

    /**
     * Запрашивает дозагрузку следующей порции истории транзакций по keyset-курсору `(dateTime, id)`.
     */
    fun loadMoreTransactions() {
        val state = uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMoreTransactions) return

        val current = _pagedState.value
        if (current.isLoadingMore || !current.hasMore) return
        val cursor = current.transactions.lastOrNull() ?: return

        _pagedState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch(errorHandler) {
            try {
                val nextPage = transactionRepository.getAccountTransactionsBefore(
                    accountId = accountId,
                    beforeDateTime = cursor.dateTime,
                    beforeId = cursor.id,
                    limit = PAGE_SIZE,
                )
                val appendedGroups = withContext(defaultDispatcher) {
                    groupTransactionByDay(nextPage, presorted = true)
                }
                _pagedState.update { prev ->
                    if (prev.transactions.lastOrNull()?.id != cursor.id) {
                        prev.copy(isLoadingMore = false)
                    } else {
                        PagingData(
                            transactions = prev.transactions + nextPage,
                            groupedDays = mergeTransactionDayGroups(prev.groupedDays, appendedGroups),
                            hasMore = nextPage.size >= PAGE_SIZE,
                            isLoadingMore = false,
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _pagedState.update { it.copy(isLoadingMore = false) }
                throw t
            }
        }
    }

    /**
     * Обновляет параметры существующего счёта.
     */
    fun updateAccount(account: Account) {
        viewModelScope.launch(errorHandler) {
            accountRepository.updateAccount(account)
        }
    }

    /**
     * Мягко удаляет счёт в корзину (с опциональным удалением связанных операций).
     */
    fun deleteAccount(deleteTransactions: Boolean = false) {
        viewModelScope.launch(errorHandler) {
            accountRepository.deleteAccount(accountId, deleteTransactions)
        }
    }

    /**
     * Назначает счёт счётом по умолчанию.
     */
    fun setDefaultAccount(isDefault: Boolean = true) {
        viewModelScope.launch(errorHandler) {
            accountRepository.setDefaultAccount(accountId, isDefault)
        }
    }

    /**
     * Сбрасывает текущую ошибку после её отображения пользователю (например, в Snackbar).
     */
    fun clearError() {
        _errorState.value = null
    }

    companion object {
        /** Размер пачки загрузки операций при постраничной пагинации */
        private const val PAGE_SIZE = 30
    }
}
