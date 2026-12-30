package com.example.financetracker.feature.home.presentation.home

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionDayGroup
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.onFailure
import com.example.financetracker.core.model.onSuccess
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.AppSettingsRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.FastInputHistoryRepository
import com.example.financetracker.core.model.repository.KeywordRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.core.uikit.error.toUiError
import com.example.financetracker.feature.home.domain.history.FilteredHistorySummary
import com.example.financetracker.feature.home.domain.history.HistoryPeriodFilter
import com.example.financetracker.feature.home.domain.history.HistorySortOrder
import com.example.financetracker.feature.home.domain.history.TransactionHistoryFilter
import com.example.financetracker.feature.home.domain.history.TransactionHistoryFilterEngine
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import com.example.financetracker.feature.home.domain.parser.FastTransactionParser
import com.example.financetracker.feature.home.domain.parser.ai.FastTextCharEmbedder
import com.example.financetracker.feature.home.domain.parser.ai.TextEmbedder
import com.example.financetracker.feature.home.domain.parser.extractor.KeywordExtractor
import com.example.financetracker.feature.home.util.DateTimeUtils
import com.example.financetracker.feature.home.util.groupTransactionByDay
import com.example.financetracker.feature.home.util.mergeTransactionDayGroups
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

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
    usageRefreshTimes: Flow<Long> = dailyRefreshTimes(),
    private val appSettingsRepository: AppSettingsRepository,
) : ViewModel() {

    // =========================================================================
    // СТЕЙТЫ И ОБРАБОТКА ИСКЛЮЧЕНИЙ
    // =========================================================================

    /** Состояние ошибок одиночных асинхронных операций */
    private val _errorState = MutableStateFlow<UiError?>(null)

    /** Текущее окно keyset-пагинации истории транзакций */
    private val _pagedState = MutableStateFlow(PagingData())

    /** Текущий лимит отображаемых строк при активном поиске или фильтрации */
    private val _filteredDisplayLimit = MutableStateFlow(FILTERED_PAGE_SIZE)

    /** Активные параметры поиска, фильтрации и сортировки ленты истории */
    private val _historyFilter = MutableStateFlow(TransactionHistoryFilter())

    /** Предыдущее применённое состояние фильтра для точечного debounce только по текстовому query */
    private var lastAppliedQuery: String = ""
    private var lastAppliedFilter: TransactionHistoryFilter = TransactionHistoryFilter()

    /** Единый перехватчик исключений корутин */
    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("HomeViewModel", "Unhandled error", throwable)
        _errorState.update { UiError.UnknownError }
    }

    /** Внутренняя модель состояния пагинации */
    private data class PagingData(
        val transactions: List<Transaction> = emptyList(),
        val groupedDays: List<TransactionDayGroup> = emptyList(),
        val flatFilteredTransactions: List<Transaction> = emptyList(),
        val filteredSummary: FilteredHistorySummary = FilteredHistorySummary(),
        val filter: TransactionHistoryFilter = TransactionHistoryFilter(),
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
     * Дебаунс применяется только при наборе непустого текстового `query`.
     * Очистка строки поиска и переключение фильтров/периода/сортировки проходят мгновенно.
     */
    @OptIn(FlowPreview::class)
    private val appliedHistoryFilterFlow: StateFlow<TransactionHistoryFilter> = _historyFilter
        .debounce { filter ->
            if (filter.query.isBlank() || filter.query == lastAppliedQuery) 0L else SEARCH_DEBOUNCE_MS
        }
        .onEach { filter ->
            if (filter != lastAppliedFilter) {
                lastAppliedFilter = filter
                lastAppliedQuery = filter.query
                _filteredDisplayLimit.value = FILTERED_PAGE_SIZE
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TransactionHistoryFilter(),
        )

    /** Переключает источник истории только при смене режима или периода. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val historyDataFlow: Flow<PagingData> = appliedHistoryFilterFlow
        .map { it.isActive to it.period }
        .distinctUntilChanged()
        .flatMapLatest { (isActive, period) ->
            if (isActive) observeFilteredHistory(period) else observePagedHistory()
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePagedHistory(): Flow<PagingData> {
        val dbRefresh = transactionRepository.observeTransactionsChanges()
            .catch { /* сохраняем последнее загруженное окно */ }
            .flatMapLatest {
                flow {
                    val current = _pagedState.value
                    val windowSize = maxOf(PAGE_SIZE, current.transactions.size)
                    val list = transactionRepository.getRecentTransactionsPage(windowSize)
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
        return combine(_pagedState, dbRefresh) { state, _ -> state }
            .distinctUntilChanged()
    }

    private fun observeFilteredHistory(period: HistoryPeriodFilter): Flow<PagingData> {
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val (start, end) = period.toTimeRange(today = today, zoneId = zoneId)
        val matchingFilters = appliedHistoryFilterFlow.filter { it.isActive && it.period == period }

        val fullFiltered = combine(
            transactionRepository.observeTransactionsInRange(start, end).catch { emit(emptyList()) },
            matchingFilters,
            accountsFlow,
            categoriesFlow,
        ) { transactions, filter, (activeAccounts, deletedAccounts), categories ->
            val result = withContext(defaultDispatcher) {
                TransactionHistoryFilterEngine.apply(
                    transactions = transactions,
                    filter = filter,
                    categoriesMap = categories.associateBy { it.id },
                    accountsMap = (deletedAccounts + activeAccounts).associateBy { it.id },
                    zoneId = zoneId,
                    today = today,
                )
            }
            Triple(filter, result, zoneId)
        }

        return combine(fullFiltered, _filteredDisplayLimit) { (filter, result, tz), displayLimit ->
            val displayed = result.transactions.take(displayLimit)
            val displayedGroups = if (filter.sortOrder.isDateSorted) {
                if (displayed.size == result.transactions.size) {
                    result.groupedDays
                } else {
                    withContext(defaultDispatcher) {
                        groupTransactionByDay(
                            displayed,
                            zoneId = tz,
                            ascending = filter.sortOrder == HistorySortOrder.OLDEST,
                            presorted = true,
                        )
                    }
                }
            } else {
                emptyList()
            }
            PagingData(
                transactions = displayed,
                groupedDays = displayedGroups,
                flatFilteredTransactions = if (filter.sortOrder.isDateSorted) emptyList() else displayed,
                filteredSummary = result.summary,
                filter = filter,
                hasMore = result.transactions.size > displayLimit,
            )
        }
    }

    /** Поток категорий, отсортированных по частоте использования (системная «Другое» всегда последняя). */
    private val categoriesFlow: Flow<List<Category>> = combine(
        categoryRepository.getAllCategories().catch { emit(emptyList()) },
        categoryUsageFlow,
    ) { categories, usageCounts ->
        categories.sortedWith(
            compareBy<Category> { c -> c.isSystem && c.name.equals("Другое", ignoreCase = true) }
                .thenByDescending { c -> usageCounts[c.id] ?: 0 }
        )
    }

    /** Недавние фразы быстрого ввода — отдельный поток, чтобы не перерисовывать Главную. */
    val recentFastInputPhrases: StateFlow<List<String>> =
        fastInputHistoryRepository.observeRecentPhrases()
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    /**
     * Видимость баланса в текущей сессии.
     *
     * null означает, что настройка запуска ещё не прочитана.
     */
    private val balanceHidden = savedStateHandle
        .getStateFlow<Boolean?>(KEY_BALANCE_HIDDEN, null)

    private data class HomeExtraState(
        val error: UiError?,
        val isBalanceHidden: Boolean,
        val userName: String,
        val userAvatarPath: String?,
    )

    /** Поток имени и пути к аватару пользователя; игнорирует изменения прочих настроек. */
    private val userProfileFlow = appSettingsRepository.observeSettings()
        .catch { emit(AppSettings()) }
        .map { it.userName to it.userAvatarPath }
        .distinctUntilChanged()

    /** Поток ошибок, видимости баланса и профиля пользователя */
    private val extraSettingsFlow = combine(
        _errorState,
        balanceHidden.map { it ?: true },
        userProfileFlow,
    ) { error, isBalanceHidden, (userName, userAvatarPath) ->
        HomeExtraState(
            error = error,
            isBalanceHidden = isBalanceHidden,
            userName = userName,
            userAvatarPath = userAvatarPath,
        )
    }

    // =========================================================================
    // ЕДИНЫЙ ПУБЛИЧНЫЙ UI-СТАТУС (UDF)
    // =========================================================================

    /** Реактивное состояние экрана */
    val uiState: StateFlow<HomeUiState> = combine(
        accountsFlow,
        historyDataFlow,
        categoriesFlow,
        monthlySummaryFlow,
        extraSettingsFlow,
    ) { (accounts, deletedAccounts), paging, categories, summary, extra ->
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
            error = extra.error,
            isLoadingMore = paging.isLoadingMore,
            hasMoreTransactions = paging.hasMore,
            isBalanceHidden = extra.isBalanceHidden,
            historyFilter = paging.filter,
            filteredSummary = paging.filteredSummary,
            flatFilteredTransactions = paging.flatFilteredTransactions,
            userName = extra.userName,
            userAvatarPath = extra.userAvatarPath,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(
            isLoading = true,
            isBalanceHidden = balanceHidden.value ?: true,
        )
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

        if (balanceHidden.value == null) {
            viewModelScope.launch(errorHandler) {
                val hideOnLaunch = appSettingsRepository
                    .observeSettings()
                    .first()
                    .hideBalanceOnLaunch

                if (balanceHidden.value == null) {
                    savedStateHandle[KEY_BALANCE_HIDDEN] = hideOnLaunch
                }
            }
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

    /** Обновляет поисковый запрос [query], сохраняя остальные параметры истории. */
    fun updateHistorySearchQuery(query: String) {
        _historyFilter.update { it.copy(query = query) }
    }

    /** Применяет параметры поиска, фильтрации и сортировки из [filter]. */
    fun updateHistoryFilter(filter: TransactionHistoryFilter) {
        _historyFilter.value = filter
    }

    /** Очищает поисковый запрос и возвращает фильтры и сортировку к значениям по умолчанию. */
    fun resetHistoryFilters() {
        _historyFilter.value = TransactionHistoryFilter()
    }

    /**
     * Считает операции для кнопки «Показать» по черновику [filter].
     * Результат учитывает все операции за выбранный период и доступные названия счетов и категорий.
     * Применённый фильтр истории сохраняется.
     *
     * @return Количество совпадений, либо ноль при ошибке чтения операций.
     */
    suspend fun countFilteredTransactions(filter: TransactionHistoryFilter): Int {
        val state = uiState.value
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val (start, end) = filter.period.toTimeRange(today = today, zoneId = zoneId)
        val raw = transactionRepository.observeTransactionsInRange(start, end)
            .catch { emit(emptyList()) }
            .first()
        return withContext(defaultDispatcher) {
            val categoriesMap = state.categories.associateBy { it.id }
            val accountsMap = (state.deletedAccounts + state.accounts).associateBy { it.id }
            TransactionHistoryFilterEngine.apply(
                transactions = raw,
                filter = filter,
                categoriesMap = categoriesMap,
                accountsMap = accountsMap,
                zoneId = zoneId,
                today = today,
            ).summary.totalCount
        }
    }

    /**
     * Запрашивает дозагрузку следующей порции истории транзакций.
     * В обычном режиме использует keyset-курсор `(dateTime, id)`, читая только `PAGE_SIZE` новых строк.
     * В режиме фильтрации увеличивает размер видимого окна результатов.
     */
    fun loadMoreTransactions() {
        val state = uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMoreTransactions) return

        if (appliedHistoryFilterFlow.value.isActive || _historyFilter.value.isActive) {
            _filteredDisplayLimit.update { currentLimit -> currentLimit + FILTERED_PAGE_SIZE }
            return
        }

        val current = _pagedState.value
        if (current.isLoadingMore || !current.hasMore) return
        val cursor = current.transactions.lastOrNull() ?: return

        _pagedState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch(errorHandler) {
            try {
                val nextPage = transactionRepository.getRecentTransactionsBefore(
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

    /** Возвращает операцию по идентификатору для восстановления формы редактирования после поворота. */
    suspend fun getTransactionById(id: String): Transaction? =
        transactionRepository.getTransactionById(id)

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
    fun deleteTransaction(
        transactionId: String,
        onDeleted: () -> Unit = {},
    ) {
        viewModelScope.launch(errorHandler) {
            transactionRepository.deleteTransaction(transactionId)
                .onFailure { err -> _errorState.update { err.toUiError() } }
                .onSuccess { onDeleted() }
        }
    }

    /**
     * Восстанавливает операцию из корзины и пересчитывает баланс счёта.
     */
    fun restoreTransaction(transactionId: String) {
        viewModelScope.launch(errorHandler) {
            transactionRepository.restoreTransaction(transactionId)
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

            val learnedKeywords = keywordRepository.observeCategoryKeywords().catch { emit(emptyMap()) }.first()
            val learnedAliases = keywordRepository.observeAccountAliases().catch { emit(emptyMap()) }.first()

            val result = withContext(defaultDispatcher) {
                KeywordExtractor.extractCandidates(
                    rawText = rawText,
                    categories = state.categories,
                    accounts = state.accounts,
                    finalCategory = finalCategory,
                    finalAccount = finalAccount,
                    wasCategoryManuallyChanged = wasCategoryChanged,
                    wasAccountManuallyChanged = wasAccountChanged,
                    learnedCategoryKeywords = learnedKeywords,
                    learnedAccountAliases = learnedAliases,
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
        val activeCategories = state.categories.filter { !it.isHidden }
        val learnedKeywords = keywordRepository.observeCategoryKeywords().catch { emit(emptyMap()) }.first()
        val learnedAliases = keywordRepository.observeAccountAliases().catch { emit(emptyMap()) }.first()
        return withContext(defaultDispatcher) {
            FastTransactionParser.parse(
                text = text,
                categories = activeCategories,
                accounts = state.accounts,
                defaultAccountId = defaultAccountId,
                learnedCategoryKeywords = learnedKeywords,
                learnedAccountAliases = learnedAliases,
                textEmbedder = textEmbedder
            )
        }
    }

    // =========================================================================
    // 2. УПРАВЛЕНИЕ СЧЕТАМИ (ACCOUNTS MANAGEMENT)
    // =========================================================================

    /**
     * Создаёт новую пользовательскую категорию и возвращает её ID через [onCreated].
     */
    fun createCategory(
        name: String,
        type: CategoryType,
        iconRes: String,
        budgetLimit: Money? = null,
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch(errorHandler) {
            val newId = categoryRepository.createCategory(
                name = name,
                type = type,
                iconRes = iconRes,
                budgetLimit = budgetLimit,
            )
            onCreated(newId.toString())
        }
    }

    /**
     * Создаёт новый счёт.
     */
    fun createAccount(
        name: String,
        initialBalance: Money,
        currency: String = "RUB",
        isDefault: Boolean = false,
        type: AccountType = AccountType.CARD,
        iconRes: String? = null,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch(errorHandler) {
            val newId = accountRepository.createAccount(
                name = name,
                initialBalance = initialBalance,
                currency = currency,
                isDefault = isDefault,
                type = type,
                iconRes = iconRes,
            )
            onCreated(newId.toString())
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
        /** Размер пачки загрузки операций при keyset-пагинации */
        private const val PAGE_SIZE = 30
        /** Размер окна отображения при активном поиске или фильтрации */
        private const val FILTERED_PAGE_SIZE = 60
        /** Задержка перед применением текстового поиска */
        private const val SEARCH_DEBOUNCE_MS = 200L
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