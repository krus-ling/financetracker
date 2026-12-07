package com.example.financetracker.feature.home.presentation

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionDayGroup
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.onFailure
import com.example.financetracker.core.model.onSuccess
import com.example.financetracker.core.model.repository.KeywordRepository
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.core.uikit.error.toUiError
import com.example.financetracker.feature.home.domain.parser.extractor.KeywordExtractor
import com.example.financetracker.feature.home.util.DateTimeUtils
import com.example.financetracker.feature.home.util.groupTransactionByDay
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import com.example.financetracker.feature.home.domain.parser.FastTransactionParser
import com.example.financetracker.feature.home.domain.parser.ai.FastTextCharEmbedder
import com.example.financetracker.feature.home.domain.parser.ai.TextEmbedder
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Главная ViewModel приложения.
 *
 * Отвечает за:
 * - Управление реактивным состоянием главного экрана [HomeUiState] по архитектуре UDF;
 * - Постраничную подгрузку истории операций с фоновой группировкой по дням;
 * - Реактивный сбор доходов/расходов за текущий месяц;
 * - Операции со счетами, категориями и транзакциями.
 */
class HomeViewModel(
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val keywordRepository: KeywordRepository,
    private val textEmbedder: TextEmbedder = FastTextCharEmbedder(),
    private val savedStateHandle: SavedStateHandle,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    // =========================================================================
    // СТЕЙТЫ И ОБРАБОТКА ИСКЛЮЧЕНИЙ
    // =========================================================================

    /** Состояние ошибок одиночных асинхронных операций */
    private val _errorState = MutableStateFlow<UiError?>(null)

    /** Текущий лимит загрузки истории транзакций */
    private val _transactionLimit = MutableStateFlow(PAGE_SIZE)

    /** Флаг активного процесса дозагрузки страницы истории */
    private val _isLoadingMore = MutableStateFlow(false)

    private val _transactionRevision = MutableStateFlow(0)

    /** Единый перехватчик исключений корутин */
    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("HomeViewModel", "Unhandled error", throwable)
        _errorState.update { UiError.UnknownError }
    }

    /** Внутренняя модель состояния пагинации */
    private data class PagingData(
        val transactions: List<Transaction> = emptyList(),
        val groupedDays: List<TransactionDayGroup> = emptyList(),
        val hasMore: Boolean = true,
        val isLoadingMore: Boolean = false
    )

    // =========================================================================
    // РЕАКТИВНЫЕ ПАЙПЛАЙНЫ ДАННЫХ (UPSTREAM FLOWS)
    // =========================================================================

    /** Поток активных и удалённых счетов */
    private val accountsAndTrashFlow = combine(
        accountRepository.getAllAccounts().catch { emit(emptyList()) },
        accountRepository.getDeletedAccounts().catch { emit(emptyList()) },
        transactionRepository.getDeletedTransactions().catch { emit(emptyList()) }
    ) { activeAccounts, deletedAccounts, deletedTransactions -> Triple(activeAccounts, deletedAccounts, deletedTransactions) }

    /** Реактивная сводка доходов и расходов за текущий календарный месяц */
    private val monthlySummaryFlow: Flow<MonthlySummary> = run {
        val (start, end) = DateTimeUtils.getCurrentMonthRange()
        transactionRepository.getMonthlySummary(start, end)
            .catch { emit(MonthlySummary()) }
    }

    /**
     * Постраничный поток операций с оптимизированной фоновой группировкой по дням на [kotlinx.coroutines.Dispatchers.Default].
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val transactionPagingFlow = combine(
        _transactionLimit.flatMapLatest { limit ->
            transactionRepository.getRecentTransaction(limit = limit)
                .catch { emit(emptyList()) }
                .onEach { _isLoadingMore.value = false }
                .map { list ->
                    val hasMore = list.size >= limit
                    val grouped = withContext(defaultDispatcher) {
                        groupTransactionByDay(list)
                    }
                    Triple(list, grouped, hasMore)
                }
        },
        _isLoadingMore
    ) { (list, grouped, hasMore), isLoadingMore ->
        PagingData(
            transactions = list,
            groupedDays = grouped,
            hasMore = hasMore,
            isLoadingMore = isLoadingMore
        )
    }

    /** Поток категорий и адаптивной памяти пользователя */
    private val catalogAndMemoryFlow = combine(
        categoryRepository.getAllCategories().catch { emit(emptyList()) },
        keywordRepository.observeCategoryKeywords().catch { emit(emptyMap()) },
        keywordRepository.observeAccountAliases().catch { emit(emptyMap()) }
    ) { categories, catKeywords, accAliases ->
        Triple(categories, catKeywords, accAliases)
    }

    private val errorAndRevisionFlow = combine(
        _errorState,
        _transactionRevision,
        savedStateHandle.getStateFlow(KEY_BALANCE_HIDDEN, false)
    ) { error, revision, isBalanceHidden ->
        Triple(error, revision, isBalanceHidden)
    }

    // =========================================================================
    // ЕДИНЫЙ ПУБЛИЧНЫЙ UI-СТАТУС (UDF)
    // =========================================================================

    /** Реактивное состояние экрана */
    val uiState: StateFlow<HomeUiState> = combine(
        accountsAndTrashFlow,
        transactionPagingFlow,
        catalogAndMemoryFlow,
        monthlySummaryFlow,
        errorAndRevisionFlow
    ) { (accounts, deletedAccounts, deletedTransactions), paging, (categories, catKeywords, accAliases), summary, (error, revision, isBalanceHidden) ->
        val totalBalance = accounts.sumOfMoney { it.balance }
        HomeUiState(
            isLoading = false,
            accounts = accounts,
            categories = categories,
            recentTransaction = paging.transactions,
            groupedDays = paging.groupedDays,
            deletedAccounts = deletedAccounts,
            totalBalance = totalBalance,
            monthlyIncome = summary.income,
            monthlyExpense = summary.expense,
            currentMonthName = DateTimeUtils.getCurrentMonthName(),
            error = error,
            isLoadingMore = paging.isLoadingMore,
            hasMoreTransactions = paging.hasMore,
            learnedCategoryKeywords = catKeywords,
            learnedAccountAliases = accAliases,
            deletedTransactions = deletedTransactions,
            transactionRevision = revision,
            isBalanceHidden = isBalanceHidden,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(isLoading = true)
    )

    // =========================================================================
    // ИНИЦИАЛИЗАЦИЯ
    // =========================================================================

    init {
        viewModelScope.launch(errorHandler) {
            accountRepository.checkAndSeedDefaultAccount()
            categoryRepository.checkAndSeedDefaultCategories()
        }

        viewModelScope.launch(ioDispatcher) {
            textEmbedder.warmUp()
        }
    }

    // =========================================================================
    // 1. ОПЕРАЦИИ И ИСТОРИЯ (TRANSACTIONS & PAGINATION)
    // =========================================================================

    /**
     * Добавляет новую финансовую операцию (Расход, Доход или Перевод).
     */
    fun addTransaction(
        amount: Money,
        categoryId: String?,
        type: TransactionType,
        note: String,
        accountId: String? = null,
        targetAccountId: String? = null,
        dateTime: Long = System.currentTimeMillis()
    ) {
        val currentAccounts = uiState.value.accounts
        val selectedAccountId = accountId ?: currentAccounts.firstOrNull()?.id

        if (selectedAccountId == null) {
            _errorState.update { UiError.AccountRequired }
            return
        }

        if (type == TransactionType.TRANSFER && targetAccountId == null) {
            _errorState.update { UiError.TargetAccountRequired }
            return
        }

        viewModelScope.launch(errorHandler) {
            val transaction = Transaction(
                id = "0",
                amount = amount,
                categoryId = if (type == TransactionType.TRANSFER) "" else (categoryId ?: ""),
                accountId = selectedAccountId,
                targetAccountId = if (type == TransactionType.TRANSFER) targetAccountId else null,
                type = type,
                dateTime = dateTime,
                note = note.trim()
            )
            transactionRepository.addTransaction(transaction).onFailure { err ->
                _errorState.update { err.toUiError() }
            }
        }
    }

    /**
     * Запрашивает дозагрузку следующей порции истории транзакций.
     */
    fun loadMoreTransactions() {
        val state = uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMoreTransactions) return

        _isLoadingMore.value = true
        _transactionLimit.update { currentLimit -> currentLimit + PAGE_SIZE }
    }

    /**
     * Возвращает список операций для конкретного счёта с лимитом.
     */
    suspend fun getAccountTransactions(accountId: String, limit: Int = 100): List<Transaction> {
        return transactionRepository.getTransactionsByAccountId(accountId, limit)
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch(errorHandler) {
            transactionRepository.updateTransaction(transaction)
                .onSuccess { _transactionRevision.update { it + 1 } }
                .onFailure { err -> _errorState.update { err.toUiError() } }
        }
    }

    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch(errorHandler) {
            transactionRepository.deleteTransaction(transactionId)
                .onSuccess { _transactionRevision.update { it + 1 } }
                .onFailure { err -> _errorState.update { err.toUiError() } }
        }
    }

    fun restoreTransaction(transactionId: String) {
        viewModelScope.launch(errorHandler) {
            transactionRepository.restoreTransaction(transactionId)
                .onSuccess { _transactionRevision.update { it + 1 } }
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

    fun toggleBalanceVisibility() {
        savedStateHandle[KEY_BALANCE_HIDDEN] = !uiState.value.isBalanceHidden
    }

    /**
     * Обучает адаптивную память на основе подтвержденной транзакции из быстрого ввода
     */
    fun learnFromFastInput(
        rawText: String,
        categoryId: String?,
        accountId: String?,
        wasCategoryChanged: Boolean = false,
        wasAccountChanged: Boolean = false,
    ) {
        if (rawText.isBlank()) return
        viewModelScope.launch(errorHandler) {
            val state = uiState.value
            val finalCategory = categoryId?.let { id -> state.categories.firstOrNull { it.id == id } }
            val finalAccount = accountId?.let { id -> state.accounts.firstOrNull { it.id == id } }

            val result = withContext(defaultDispatcher) {
                KeywordExtractor.extractCandidates(
                    rawText = rawText,
                    categories = state.categories,
                    accounts = state.accounts,
                    finalCategory = finalCategory,
                    finalAccount = finalAccount,
                    wasCategoryManuallyChanged = wasCategoryChanged,
                    wasAccountManuallyChanged = wasAccountChanged,
                    learnedCategoryKeywords = state.learnedCategoryKeywords,
                    learnedAccountAliases = state.learnedAccountAliases,
                    textEmbedder = textEmbedder,
                )
            }

            if (finalCategory != null && result.categoryKeywordStems.isNotEmpty()) {
                keywordRepository.learnCategoryKeywords(result.categoryKeywordStems, finalCategory.id)
            }
            if (finalAccount != null && result.accountAliasStems.isNotEmpty()) {
                keywordRepository.learnAccountAliases(result.accountAliasStems, finalAccount.id)
            }
        }
    }

    /**
     * Разбирает фразу быстрого ввода в фоновом потоке [Dispatchers.Default]
     * с использованием адаптивной памяти Room и локальной нейросети [TextEmbedder].
     */
    suspend fun parseFastInput(
        text: String,
        defaultAccountId: String?
    ): ParsedTransactionDraft {
        val state = uiState.value
        return withContext(defaultDispatcher) {
            FastTransactionParser.parse(
                text = text,
                categories = state.categories,
                accounts = state.accounts,
                defaultAccountId = defaultAccountId,
                learnedCategoryKeywords = state.learnedCategoryKeywords,
                learnedAccountAliases = state.learnedAccountAliases,
                textEmbedder = textEmbedder
            )
        }
    }

    // =========================================================================
    // 2. УПРАВЛЕНИЕ СЧЕТАМИ (ACCOUNTS MANAGEMENT)
    // =========================================================================

    /**
     * Создаёт новый счёт.
     */
    fun createAccount(
        name: String,
        initialBalance: Money,
        currency: String = "RUB",
        isDefault: Boolean = false,
        type: AccountType = AccountType.CARD,
    ) {
        viewModelScope.launch(errorHandler) {
            accountRepository.createAccount(
                name = name,
                initialBalance = initialBalance,
                currency = currency,
                isDefault = isDefault,
                type = type,
            )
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
    fun deleteAccount(accountId: String, deleteTransactions: Boolean = false) {
        viewModelScope.launch(errorHandler) {
            accountRepository.deleteAccount(accountId, deleteTransactions)
        }
    }

    /**
     * Находит удалённый счёт по имени (для проверки на режим дежавю).
     */
    suspend fun findDeletedAccountByName(name: String): Account? {
        return accountRepository.findDeletedAccountByName(name)
    }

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

    fun purgeAllDeletedAccounts() {
        viewModelScope.launch(errorHandler) {
            accountRepository.purgeAllDeletedAccounts()
        }
    }

    /**
     * Назначает счёт счётом по умолчанию.
     */
    fun setDefaultAccount(accountId: String, isDefault: Boolean = true) {
        viewModelScope.launch(errorHandler) {
            accountRepository.setDefaultAccount(accountId, isDefault)
        }
    }

    /**
     * Возвращает реактивный поток сводки расходов и доходов для конкретного счёта за текущий месяц.
     */
    fun getAccountMonthlySummary(accountId: String): Flow<MonthlySummary> {
        val (start, end) = DateTimeUtils.getCurrentMonthRange()
        return transactionRepository.getMonthlySummaryByAccountId(accountId, start, end)
    }

    // =========================================================================
    // 3. УПРАВЛЕНИЕ КАТЕГОРИЯМИ (CATEGORIES MANAGEMENT)
    // =========================================================================

    /**
     * Создаёт новую категорию.
     */
    fun createCategory(
        name: String,
        type: CategoryType,
        iconRes: String = "more_horiz",
        budgetLimit: Money? = null
    ) {
        viewModelScope.launch(errorHandler) {
            categoryRepository.createCategory(
                name = name.trim(),
                type = type,
                iconRes = iconRes,
                budgetLimit = budgetLimit
            )
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch(errorHandler) {
            categoryRepository.updateCategory(category)
        }
    }

    /**
     * Обновляет бюджетный лимит категории.
     */
    fun updateCategoryBudget(categoryId: String, budgetLimit: Money?) {
        viewModelScope.launch(errorHandler) {
            categoryRepository.updateBudgetLimit(categoryId, budgetLimit)
        }
    }

    /**
     * Удаляет категорию.
     */
    fun deleteCategory(categoryId: String) {
        viewModelScope.launch(errorHandler) {
            categoryRepository.deleteCategory(categoryId)
        }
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

    // =========================================================================
    // КОНСТАНТЫ
    // =========================================================================

    companion object {
        /** Размер пачки загрузки операций при постраничной пагинации */
        private const val PAGE_SIZE = 30
        private const val KEY_BALANCE_HIDDEN = "is_balance_hidden"
    }
}
