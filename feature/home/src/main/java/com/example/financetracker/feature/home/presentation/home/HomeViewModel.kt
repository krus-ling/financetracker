package com.example.financetracker.feature.home.presentation.home

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionDayGroup
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.onSuccess
import com.example.financetracker.core.model.onFailure
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.FastInputHistoryRepository
import com.example.financetracker.core.model.repository.KeywordRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.core.uikit.error.toUiError
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import com.example.financetracker.feature.home.domain.parser.FastTransactionParser
import com.example.financetracker.feature.home.domain.parser.ai.FastTextCharEmbedder
import com.example.financetracker.feature.home.domain.parser.ai.TextEmbedder
import com.example.financetracker.feature.home.domain.parser.extractor.KeywordExtractor
import com.example.financetracker.feature.home.util.DateTimeUtils
import com.example.financetracker.feature.home.util.groupTransactionByDay
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.Duration
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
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

/**
 * Главная ViewModel приложения.
 *
 * Отвечает за:
 * - Управление реактивным состоянием главного экрана [HomeUiState] по архитектуре UDF;
 * - Постраничную подгрузку истории операций с фоновой группировкой по дням;
 * - Реактивный сбор доходов/расходов за текущий месяц;
 * - Операции со счетами, категориями, транзакциями и историей быстрого ввода.
 */
class HomeViewModel(
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val keywordRepository: KeywordRepository,
    private val fastInputHistoryRepository: FastInputHistoryRepository,
    private val textEmbedder: TextEmbedder = FastTextCharEmbedder(),
    private val savedStateHandle: SavedStateHandle,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    usageRefreshTimes: Flow<Long> = dailyRefreshTimes()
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
    private val accountsFlow = combine(
        accountRepository.getAllAccounts().catch { emit(emptyList()) },
        accountRepository.getDeletedAccounts().catch { emit(emptyList()) }
    ) { activeAccounts, deletedAccounts -> activeAccounts to deletedAccounts }

    /** Реактивная сводка доходов и расходов за текущий календарный месяц */
    private val monthlySummaryFlow: Flow<MonthlySummary> = run {
        val (start, end) = DateTimeUtils.getCurrentMonthRange()
        transactionRepository.getMonthlySummary(start, end)
            .catch { emit(MonthlySummary()) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val categoryUsageFlow = usageRefreshTimes.flatMapLatest { now ->
        transactionRepository.observeCategoryUsageCounts(now - CATEGORY_USAGE_WINDOW_MILLIS)
            .catch { emit(emptyMap()) }
    }

    /**
     * Постраничный поток операций с оптимизированной фоновой группировкой по дням на [Dispatchers.Default].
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

    /** Поток категорий (сортированных по частоте использования) и адаптивной памяти пользователя */
    private val catalogAndMemoryFlow = combine(
        categoryRepository.getAllCategories().catch { emit(emptyList()) },
        categoryUsageFlow,
        keywordRepository.observeCategoryKeywords().catch { emit(emptyMap()) },
        keywordRepository.observeAccountAliases().catch { emit(emptyMap()) }
    ) { categories, usageCounts, catKeywords, accAliases ->
        val sortedCategories = categories.sortedWith(
            compareBy<Category> { c -> c.isSystem && c.name.equals("Другое", ignoreCase = true) }
                .thenByDescending { c -> usageCounts[c.id] ?: 0 }
        )
        Triple(sortedCategories, catKeywords, accAliases)
    }

    /** Поток пользовательских настроек UI, ошибок и истории быстрого ввода */
    private val extraSettingsAndHistoryFlow = combine(
        _errorState,
        savedStateHandle.getStateFlow(KEY_BALANCE_HIDDEN, false),
        fastInputHistoryRepository.observeRecentPhrases().catch { emit(emptyList()) }
    ) { error, isBalanceHidden, recentPhrases ->
        Triple(error, isBalanceHidden, recentPhrases)
    }

    // =========================================================================
    // ЕДИНЫЙ ПУБЛИЧНЫЙ UI-СТАТУС (UDF)
    // =========================================================================

    /** Реактивное состояние экрана */
    val uiState: StateFlow<HomeUiState> = combine(
        accountsFlow,
        transactionPagingFlow,
        catalogAndMemoryFlow,
        monthlySummaryFlow,
        extraSettingsAndHistoryFlow
    ) { (accounts, deletedAccounts), paging, (categories, catKeywords, accAliases), summary, (error, isBalanceHidden, recentPhrases) ->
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
            isBalanceHidden = isBalanceHidden,
            recentFastInputPhrases = recentPhrases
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
        dateTime: Long = System.currentTimeMillis(),
        onSaved: () -> Unit = {}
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
            transactionRepository.addTransaction(transaction)
                .onFailure { err -> _errorState.update { err.toUiError() } }
                .onSuccess { onSaved() }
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

    /**
     * Обновляет существующую финансовую операцию.
     */
    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch(errorHandler) {
            transactionRepository.updateTransaction(transaction)
                .onFailure { err -> _errorState.update { err.toUiError() } }
        }
    }

    /**
     * Мягко удаляет финансовую операцию в корзину.
     */
    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch(errorHandler) {
            transactionRepository.deleteTransaction(transactionId)
                .onFailure { err -> _errorState.update { err.toUiError() } }
        }
    }

    /**
     * Переключает режим скрытия балансов (blur) на главном экране.
     */
    fun toggleBalanceVisibility() {
        savedStateHandle[KEY_BALANCE_HIDDEN] = !uiState.value.isBalanceHidden
    }

    /**
     * Обучает адаптивную память на основе подтвержденной транзакции из быстрого ввода
     * и сохраняет фразу в историю недавних запросов.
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
            fastInputHistoryRepository.addPhrase(rawText)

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
     * Очищает историю недавних фраз быстрого ввода.
     */
    fun clearFastInputHistory() {
        viewModelScope.launch(errorHandler) {
            fastInputHistoryRepository.clearHistory()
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
        iconRes: String? = null
    ) {
        viewModelScope.launch(errorHandler) {
            accountRepository.createAccount(
                name = name,
                initialBalance = initialBalance,
                currency = currency,
                isDefault = isDefault,
                type = type,
                iconRes = iconRes,
            )
        }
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

    /**
     * Находит удалённый счёт по имени (для проверки на режим дежавю при создании нового счёта).
     */
    suspend fun findDeletedAccountByName(name: String): Account? {
        return accountRepository.findDeletedAccountByName(name)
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
        private fun dailyRefreshTimes(): Flow<Long> = flow {
            while (true) {
                val now = ZonedDateTime.now()
                emit(now.toInstant().toEpochMilli())
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1))
            }
        }

        private const val CATEGORY_USAGE_WINDOW_MILLIS = 90L * 24 * 60 * 60 * 1000
    }
}