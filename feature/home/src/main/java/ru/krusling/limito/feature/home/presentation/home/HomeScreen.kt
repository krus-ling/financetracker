package ru.krusling.limito.feature.home.presentation.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import ru.krusling.limito.core.uikit.components.feedback.AppSnackbarHost
import kotlinx.coroutines.launch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.krusling.limito.core.model.Account
import ru.krusling.limito.core.model.AccountType
import ru.krusling.limito.core.model.AppUpdateState
import ru.krusling.limito.core.model.Category
import ru.krusling.limito.core.model.CategoryType
import ru.krusling.limito.core.model.Money
import ru.krusling.limito.core.model.Transaction
import ru.krusling.limito.core.model.TransactionType
import ru.krusling.limito.core.uikit.components.account.AccountBalanceCard
import ru.krusling.limito.core.uikit.components.account.AddAccountCardItem
import ru.krusling.limito.core.uikit.components.feedback.AppUpdateBanner
import ru.krusling.limito.core.uikit.components.icon.AppIconSize
import ru.krusling.limito.core.uikit.components.icon.AppIcons
import ru.krusling.limito.core.uikit.components.transaction.TransactionListRow
import ru.krusling.limito.core.uikit.components.transaction.TransactionTrailingMode
import ru.krusling.limito.core.uikit.error.toMessage
import ru.krusling.limito.core.uikit.theme.FinancetrackerTheme
import ru.krusling.limito.core.uikit.theme.appColors
import ru.krusling.limito.core.uikit.util.rememberHalfWidth
import ru.krusling.limito.feature.home.R
import ru.krusling.limito.feature.home.domain.history.TransactionHistoryFilter
import ru.krusling.limito.feature.home.domain.history.TransactionHistoryFilterEngine
import ru.krusling.limito.feature.home.presentation.home.components.HomeAccountCard
import ru.krusling.limito.feature.home.presentation.home.components.HomeHeader
import ru.krusling.limito.feature.home.presentation.sheets.account.AddAccountBottomSheet
import ru.krusling.limito.feature.home.presentation.components.TransactionHistoryPrefetchDistance
import ru.krusling.limito.feature.home.presentation.components.isNearTransactionHistoryEnd
import ru.krusling.limito.feature.home.presentation.components.transactionDayItems
import ru.krusling.limito.feature.home.presentation.home.components.HomeHistoryActiveChipsRow
import ru.krusling.limito.feature.home.presentation.home.components.HomeHistoryEmptySearchCard
import ru.krusling.limito.feature.home.presentation.home.components.HomeHistoryExactAmountQuickChip
import ru.krusling.limito.feature.home.presentation.home.components.HomeHistoryHeader
import ru.krusling.limito.feature.home.presentation.home.components.HomeHistoryResultsSummary
import ru.krusling.limito.feature.home.presentation.home.components.HomeHistorySearchBar
import ru.krusling.limito.feature.home.presentation.sheets.history.HistoryFilterBottomSheet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

/** Горизонтальный отступ контента от краёв экрана */
private val HomeScreenHorizontalPadding = 20.dp

/** Расстояние между соседними карточками в карусели счетов */
private val AccountCardSpacing = 12.dp

/** Дополнительный нижний отступ контента под системный бар и плавающий BottomBar */
private val ContentBottomClearance = 24.dp

/** Нижний отступ всплывающего Snackbar над BottomBar */
private val SnackbarBottomClearance = 16.dp

/** Индекс заголовка «История» в LazyColumn без баннера обновления (0: Header, 1: Balance, 2: Accounts, 3: History) */
private const val HISTORY_HEADER_ITEM_INDEX = 3

@Immutable
data class HomeHistoryFilterActions(
    val onSearchQueryChange: (String) -> Unit = {},
    val onUpdateFilter: (TransactionHistoryFilter) -> Unit = {},
    val onResetFilters: () -> Unit = {},
    val onCountMatches: suspend (TransactionHistoryFilter) -> Int = { 0 },
)

// =========================================================================
// 1. ОСНОВНЫЕ КОМПОНЕНТЫ ЭКРАНА (ENTRY POINTS)
// =========================================================================

/**
 * Корневой экран «Главная» (Stateful).
 *
 * Подключает [HomeViewModel], собирает [HomeUiState] с учётом жизненного цикла
 * и связывает действия пользователя (создание счёта, клик по счёту, пагинация истории,
 * проверка и восстановление аккаунтов из корзины) с бизнес-логикой.
 *
 * @param onAccountClick Вызывается при нажатии на карточку счёта для перехода к экрану деталей.
 * @param modifier Модификатор контейнера.
 * @param contentPadding Внешние отступы (например, от системных баров или Scaffold).
 * @param onTransactionsClick Вызывается при нажатии на строку операции в ленте.
 * @param onOpenAccounts Открывает экран со списком всех счетов.
 * @param viewModel Экземпляр [HomeViewModel], по умолчанию предоставляется через Koin.
 */
@Composable
fun HomeScreen(
    onAccountClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onTransactionsClick: (Transaction) -> Unit = {},
    onProfileClick: () -> Unit = {},
    onOpenAccounts: () -> Unit = {},
    updateState: AppUpdateState = AppUpdateState.Hidden,
    onStartUpdate: () -> Unit = {},
    onCompleteUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreenContent(
        uiState = uiState,
        modifier = modifier,
        contentPadding = contentPadding,
        onAddAccount = { name, initialBalance, isDefault, type, iconRes  ->
            viewModel.createAccount(name, initialBalance, isDefault = isDefault, type = type, iconRes = iconRes)
        },
        onAccountClick = onAccountClick,
        onTransactionsClick = onTransactionsClick,
        onCheckDeletedAccount = { viewModel.findDeletedAccountByName(it) },
        onRestoreDeletedAccount = { viewModel.restoreAccount(it) },
        onPurgeDeletedAccount = { viewModel.purgeAccount(it) },
        onGetAccountTransactions = { id -> viewModel.getAccountTransactions(id, 100) },
        onToggleBalanceVisibility = { viewModel.toggleBalanceVisibility() },
        onProfileClick = onProfileClick,
        onOpenAccounts = onOpenAccounts,
        updateState = updateState,
        onStartUpdate = onStartUpdate,
        onCompleteUpdate = onCompleteUpdate,
        onDismissUpdate = onDismissUpdate,
        onClearError = { viewModel.clearError() },
        onLoadMore = { viewModel.loadMoreTransactions() },
        historyFilterActions = remember(viewModel) {
            HomeHistoryFilterActions(
                onSearchQueryChange = viewModel::updateHistorySearchQuery,
                onUpdateFilter = viewModel::updateHistoryFilter,
                onResetFilters = viewModel::resetHistoryFilters,
                onCountMatches = viewModel::countFilteredTransactions,
            )
        },
    )
}

/**
 * Презентационный компонент экрана «Главная» (Stateless).
 *
 * Отображает:
 * 1. Шапку с приветствием профиля ([HomeHeader]);
 * 2. Карточку общего баланса с доходами и расходами ([AccountBalanceCard]);
 * 3. Горизонтальную карусель счетов пользователя с кнопкой добавления счёта ([HomeAccountsSection]);
 * 4. Сгруппированную по дням ленту последних операций с поддержкой бесконечной пагинации;
 * 5. Всплывающую шторку создания счёта ([AddAccountBottomSheet]).
 *
 * @param onOpenAccounts Открывает экран со списком всех счетов после снятия фокуса.
 */
@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
    onAddAccount: (name: String, initialBalance: Money, isDefault: Boolean, type: AccountType, iconRes: String?) -> Unit = { _, _, _, _, _ -> },
    onAccountClick: (String) -> Unit = {},
    onTransactionsClick: (Transaction) -> Unit = {},
    onCheckDeletedAccount: (suspend (String) -> Account?)? = null,
    onRestoreDeletedAccount: ((String) -> Unit)? = null,
    onPurgeDeletedAccount: ((String) -> Unit)? = null,
    onGetAccountTransactions: (suspend (String) -> List<Transaction>)? = null,
    onToggleBalanceVisibility: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onOpenAccounts: () -> Unit = {},
    onClearError: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    historyFilterActions: HomeHistoryFilterActions = HomeHistoryFilterActions(),
    updateState: AppUpdateState = AppUpdateState.Hidden,
    onStartUpdate: () -> Unit = {},
    onCompleteUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
) {
    /** Флаг отображения шторки создания нового счёта */
    var showAddAccountSheet by rememberSaveable { mutableStateOf(false) }

    var isSearchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf(uiState.historyFilter.query) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var shouldAutoFocusSearch by remember { mutableStateOf(false) }
    var searchScrollTrigger by remember { mutableIntStateOf(0) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val parsedQueryAmount = remember(searchQuery) {
        TransactionHistoryFilterEngine.parseNumericSearchQuery(searchQuery)
    }
    val isExactAmountActive = parsedQueryAmount != null &&
        uiState.historyFilter.minAmount == parsedQueryAmount &&
        uiState.historyFilter.maxAmount == parsedQueryAmount
    val updateSearchQuery: (String) -> Unit = { newQuery ->
        searchQuery = newQuery
        if (isExactAmountActive) {
            historyFilterActions.onUpdateFilter(
                uiState.historyFilter.copy(
                    query = newQuery,
                    minAmount = null,
                    maxAmount = null,
                )
            )
        } else {
            historyFilterActions.onSearchQueryChange(newQuery)
        }
    }

    val prefetchDistancePx = with(LocalDensity.current) { TransactionHistoryPrefetchDistance.roundToPx() }
    val canLoadMore = uiState.hasMoreTransactions && !uiState.isLoadingMore &&
        !uiState.isLoading && uiState.groupedDays.isNotEmpty()
    val shouldLoadMore by remember(listState, canLoadMore, prefetchDistancePx) {
        derivedStateOf {
            canLoadMore && listState.layoutInfo.isNearTransactionHistoryEnd(prefetchDistancePx)
        }
    }

    /** Хост для показа всплывающих уведомлений об ошибках и подтверждениях */
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val accountCreatedMessage = stringResource(R.string.account_created)
    val accountRestoredMessage = stringResource(R.string.account_restored)

    /** Быстрый O(1) доступ к счетам и категориям по их уникальному id */
    val accountsMap = remember(uiState.accounts, uiState.deletedAccounts) {
        (uiState.accounts + uiState.deletedAccounts).associateBy { it.id }
    }
    val categoriesMap = remember(uiState.categories) {
        uiState.categories.associateBy { it.id }
    }

    val errorText = uiState.error?.let { stringResource(it.toMessage()) }

    /** Вычисленная адаптивная ширина карточки счёта (2 карточки ровно занимают видимую ширину шапки) */
    val accountCardWidth = rememberHalfWidth(
        horizontalPadding = HomeScreenHorizontalPadding,
        spacing = AccountCardSpacing
    )
    val density = LocalDensity.current
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val currentImeBottomDp by rememberUpdatedState(imeBottomDp)

    // Триггер фоновой дозагрузки истории при достижении конца списка
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    // Показ локальных ошибок через Snackbar без скрытия уже загруженного контента
    LaunchedEffect(uiState.error) {
        if (errorText != null && uiState.accounts.isNotEmpty()) {
            snackbarHostState.showSnackbar(
                message = errorText,
                duration = SnackbarDuration.Short
            )
            onClearError()
        }
    }

    // Плавный автоскролл только при получении фокуса полем поиска (открытие или явный тап)
    val isUpdateBannerVisible = updateState !is AppUpdateState.Hidden
    val currentHistoryHeaderIndex by rememberUpdatedState(
        if (isUpdateBannerVisible) HISTORY_HEADER_ITEM_INDEX + 1 else HISTORY_HEADER_ITEM_INDEX
    )
    LaunchedEffect(searchScrollTrigger) {
        if (searchScrollTrigger == 0 || uiState.isLoading) return@LaunchedEffect
        withTimeoutOrNull(220L) {
            snapshotFlow { currentImeBottomDp > 0.dp }.first { it }
        }
        val headerInfo = listState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == "history_header" }
        if (headerInfo != null) {
            listState.animateScrollBy(
                value = headerInfo.offset.toFloat(),
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            )
        } else {
            listState.animateScrollToItem(index = currentHistoryHeaderIndex)
        }
    }

    when {
        uiState.isLoading -> {
            HomeLoadingView(modifier = modifier)
        }

        // Полноэкранную заглушку показываем только при сбое первичной загрузки, когда нет данных
        errorText != null && uiState.accounts.isEmpty() -> {
            HomeErrorView(
                message = errorText,
                onDismiss = onClearError,
                modifier = modifier
            )
        }

        else -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .pointerInput(isSearchVisible) {
                        if (isSearchVisible) {
                            detectTapGestures(onTap = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                            })
                        }
                    }
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = contentPadding.calculateTopPadding(),
                        bottom = contentPadding.calculateBottomPadding() + ContentBottomClearance
                    )
                ) {
                    // Шапка профиля
                    item(key = "home_header", contentType = "home_header") {
                        HomeHeader(
                            userName = uiState.userName,
                            userAvatarPath = uiState.userAvatarPath,
                            onProfileClick = onProfileClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HomeScreenHorizontalPadding, vertical = 8.dp)
                        )
                    }

                    // Баннер доступного обновления приложения (показывается только при наличии обновления из магазина)
                    if (isUpdateBannerVisible) {
                        item(key = "home_update_banner", contentType = "home_update_banner") {
                            AppUpdateBanner(
                                state = updateState,
                                onStartUpdate = onStartUpdate,
                                onCompleteUpdate = onCompleteUpdate,
                                onDismiss = onDismissUpdate,
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .padding(horizontal = HomeScreenHorizontalPadding, vertical = 6.dp),
                            )
                        }
                    }

                    // Общий баланс
                    item(key = "home_balance", contentType = "home_balance") {
                        val periodBadge = uiState.currentMonthName
                            .takeIf { it.isNotBlank() }
                            ?.replaceFirstChar { it.titlecase(Locale.forLanguageTag("ru")) }
                        AccountBalanceCard(
                            title = stringResource(R.string.home_total_balance_title),
                            periodBadge = periodBadge,
                            balance = uiState.totalBalance,
                            isHidden = uiState.isBalanceHidden,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HomeScreenHorizontalPadding, vertical = 8.dp),
                            trailingContent = {
                                IconButton(
                                    onClick = onToggleBalanceVisibility,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(
                                                MaterialTheme.appColors.onBrand.copy(alpha = 0.14f),
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                if (uiState.isBalanceHidden) AppIcons.EyeOff else AppIcons.Eye
                                            ),
                                            contentDescription = stringResource(
                                                if (uiState.isBalanceHidden) {
                                                    R.string.home_show_balance_cd
                                                } else {
                                                    R.string.home_hide_balance_cd
                                                }
                                            ),
                                            modifier = Modifier.size(AppIconSize.CardAction),
                                            tint = MaterialTheme.appColors.onBrand
                                        )
                                    }
                                }
                            },
                            incomeAmount = uiState.monthlyIncome,
                            expenseAmount = uiState.monthlyExpense
                        )
                    }

                    // Карусель счетов
                    item(key = "home_accounts", contentType = "home_accounts") {
                        HomeAccountsSection(
                            accounts = uiState.accounts,
                            cardWidth = accountCardWidth,
                            cardSpacing = AccountCardSpacing,
                            horizontalPadding = HomeScreenHorizontalPadding,
                            onAccountClick = onAccountClick,
                            onAddAccountClick = { showAddAccountSheet = true },
                            isBalanceHidden = uiState.isBalanceHidden,
                            onOpenAccounts = {
                                focusManager.clearFocus(force = true)
                                onOpenAccounts()
                            },
                        )
                    }

                    // Заголовок ленты операций + кнопки поиска и фильтров
                    item(key = "history_header", contentType = "history_header") {
                        HomeHistoryHeader(
                            isSearchVisible = isSearchVisible,
                            hasSearchQuery = searchQuery.isNotBlank(),
                            activeFilterCount = uiState.historyFilter.activeFilterCount,
                            onToggleSearch = {
                                if (isSearchVisible) {
                                    shouldAutoFocusSearch = false
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    isSearchVisible = false
                                    if (searchQuery.isNotEmpty()) {
                                        updateSearchQuery("")
                                    }
                                } else {
                                    shouldAutoFocusSearch = true
                                    isSearchVisible = true
                                }
                            },
                            onOpenFilters = { showFilterSheet = true },
                            horizontalPadding = HomeScreenHorizontalPadding,
                            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                        )
                    }

                    // Раскрываемая строка поиска
                    item(key = "history_search", contentType = "history_search") {
                        HomeHistorySearchBar(
                            visible = isSearchVisible,
                            query = searchQuery,
                            focusRequester = searchFocusRequester,
                            onQueryChange = updateSearchQuery,
                            onClearQuery = { updateSearchQuery("") },
                            horizontalPadding = HomeScreenHorizontalPadding,
                            shouldRequestFocus = shouldAutoFocusSearch,
                            onFocusRequested = { shouldAutoFocusSearch = false },
                            onFocusGained = { searchScrollTrigger++ },
                        )
                    }

                    // Быстрый фильтр «Ровно N ₽» при поиске по числу
                    if (isSearchVisible && parsedQueryAmount != null && !isExactAmountActive) {
                        item(key = "history_exact_amount_chip", contentType = "history_exact_chip") {
                            HomeHistoryExactAmountQuickChip(
                                queryAmount = parsedQueryAmount,
                                isExactActive = false,
                                onToggle = {
                                    historyFilterActions.onUpdateFilter(
                                        uiState.historyFilter.copy(
                                            query = searchQuery,
                                            minAmount = parsedQueryAmount,
                                            maxAmount = parsedQueryAmount,
                                        )
                                    )
                                },
                                horizontalPadding = HomeScreenHorizontalPadding,
                            )
                        }
                    }

                    // Лента активных чипов (только если есть активные фильтры)
                    if (uiState.historyFilter.hasActiveFilters) {
                        item(key = "history_active_chips", contentType = "history_chips") {
                            HomeHistoryActiveChipsRow(
                                filter = uiState.historyFilter,
                                accountsMap = accountsMap,
                                categoriesMap = categoriesMap,
                                onOpenFilters = { showFilterSheet = true },
                                onUpdateFilter = historyFilterActions.onUpdateFilter,
                                horizontalPadding = HomeScreenHorizontalPadding,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                    }

                    // Сводка результатов поиска/фильтрации
                    if (uiState.historyFilter.isActive) {
                        item(key = "history_results_summary", contentType = "history_summary") {
                            HomeHistoryResultsSummary(
                                summary = uiState.filteredSummary,
                                isBalanceHidden = uiState.isBalanceHidden,
                                onResetAll = {
                                    isSearchVisible = false
                                    searchQuery = ""
                                    historyFilterActions.onResetFilters()
                                },
                                horizontalPadding = HomeScreenHorizontalPadding,
                            )
                        }
                    }

                    // Секция ленты операций
                    when {
                        uiState.historyFilter.isActive && uiState.recentTransaction.isEmpty() -> {
                            item(key = "history_empty_search", contentType = "history_empty_search") {
                                HomeHistoryEmptySearchCard(
                                    onResetAll = {
                                        isSearchVisible = false
                                        searchQuery = ""
                                        historyFilterActions.onResetFilters()
                                    },
                                    horizontalPadding = HomeScreenHorizontalPadding,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }

                        uiState.recentTransaction.isEmpty() -> {
                            item(key = "history_empty", contentType = "history_empty") {
                                HomeEmptyTransactionsView(horizontalPadding = HomeScreenHorizontalPadding)
                            }
                        }

                        uiState.historyFilter.isActive && !uiState.historyFilter.sortOrder.isDateSorted -> {
                            // Плоский список при сортировке по сумме (без заголовков дней — показываем дату в строке)
                            items(
                                items = uiState.flatFilteredTransactions,
                                key = { it.id },
                                contentType = { "flat_transaction_row" },
                            ) { tx ->
                                val colors = MaterialTheme.colorScheme
                                Surface(
                                    modifier = Modifier.padding(
                                        horizontal = HomeScreenHorizontalPadding,
                                        vertical = 4.dp,
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
                                ) {
                                    TransactionListRow(
                                        transaction = tx,
                                        category = categoriesMap[tx.categoryId],
                                        account = accountsMap[tx.accountId],
                                        targetAccount = accountsMap[tx.targetAccountId],
                                        trailingMode = TransactionTrailingMode.DATE,
                                        onClick = {
                                            onTransactionsClick(tx)
                                            focusManager.clearFocus(force = true)
                                        },
                                        isAmountHidden = uiState.isBalanceHidden,
                                    )
                                }
                            }
                        }

                        else -> {
                            uiState.groupedDays.forEach { dayGroup ->
                                transactionDayItems(
                                    dayGroup = dayGroup,
                                    categoriesMap = categoriesMap,
                                    accountsMap = accountsMap,
                                    onTransactionClick = { tx ->
                                        onTransactionsClick(tx)
                                        focusManager.clearFocus(force = true)
                                    },
                                    itemHorizontalPadding = HomeScreenHorizontalPadding,
                                    isAmountHidden = uiState.isBalanceHidden,
                                )
                            }
                        }
                    }

                    if (uiState.isLoadingMore) {
                        item(key = "pagination_loader", contentType = "pagination_loader") {
                            HomePaginationLoader()
                        }
                    }

                    if (isSearchVisible && imeBottomDp > 0.dp) {
                        item(key = "history_search_bottom_filler", contentType = "ime_filler") {
                            Spacer(modifier = Modifier.height(imeBottomDp))
                        }
                    }
                }

                AppSnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = contentPadding.calculateBottomPadding() + SnackbarBottomClearance)
                )
            }
        }
    }

    if (showAddAccountSheet) {
        AddAccountBottomSheet(
            onDismiss = { showAddAccountSheet = false },
            onAddClick = { name, initialBalance, isDefault, type, iconRes  ->
                onAddAccount(
                    name,
                    initialBalance,
                    isDefault,
                    type,
                    iconRes
                )
                snackbarScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(accountCreatedMessage)
                }
                showAddAccountSheet = false
            },
            onCheckDeletedAccount = onCheckDeletedAccount,
            onRestoreDeletedAccount = onRestoreDeletedAccount?.let { restore ->
                { accountId ->
                    restore(accountId)
                    snackbarScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(accountRestoredMessage)
                    }
                }
            },
            onPurgeDeletedAccount = onPurgeDeletedAccount,
            onGetAccountTransactions = onGetAccountTransactions,
            categories = uiState.categories,
            deletedAccounts = uiState.deletedAccounts,
            accounts = uiState.accounts,
            isBalanceHidden = uiState.isBalanceHidden,
        )
    }

    if (showFilterSheet) {
        HistoryFilterBottomSheet(
            initialFilter = uiState.historyFilter.copy(query = searchQuery),
            accounts = uiState.accounts,
            categories = uiState.categories,
            onCountMatches = historyFilterActions.onCountMatches,
            onApply = { newFilter ->
                historyFilterActions.onUpdateFilter(newFilter)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }
}

// =========================================================================
// 2. ВСПОМОГАТЕЛЬНЫЕ ПОДКОМПОНЕНТЫ (SUB-COMPOSABLES)
// =========================================================================

/**
 * Полноэкранный индикатор начальной загрузки данных.
 *
 * @param modifier Модификатор контейнера.
 */
@Composable
private fun HomeLoadingView(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

/**
 * Полноэкранный экран фатальной ошибки при отсутствии данных.
 *
 * @param message Текст сообщения об ошибке.
 * @param onDismiss Колбэк нажатия на кнопку подтверждения («Понятно»).
 * @param modifier Модификатор контейнера.
 */
@Composable
private fun HomeErrorView(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            Button(onClick = onDismiss) {
                Text("Понятно")
            }
        }
    }
}

/**
 * Показывает счета в горизонтальной карусели и анимирует перестановку карточек.
 *
 * @param accounts Активные счета в порядке репозитория. Счёт со звёздочкой идёт первым.
 * @param cardWidth Рассчитанная ширина одной карточки для адаптивной сетки.
 * @param cardSpacing Расстояние между соседними карточками.
 * @param horizontalPadding Отступ карусели от краев экрана.
 * @param onAccountClick Вызывается при нажатии на карточку счёта.
 * @param onAddAccountClick Вызывается при нажатии на карточку «+».
 * @param onOpenAccounts Вызывается при нажатии на «Все счета».
 * @param modifier Модификатор контейнера секции.
 */
@Composable
private fun HomeAccountsSection(
    accounts: List<Account>,
    cardWidth: Dp,
    cardSpacing: Dp,
    horizontalPadding: Dp,
    onAccountClick: (String) -> Unit,
    onAddAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    onOpenAccounts: () -> Unit = {},
) {
    val blockHorizontalPagerScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = Offset(available.x, 0f)

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity = Velocity(available.x, 0f)
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.home_my_accounts_title),
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        role = Role.Button,
                        onClick = onOpenAccounts
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_all_accounts_action),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.appColors.primaryAccent,
                )
                Icon(
                    painter = painterResource(AppIcons.ChevronRight),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.appColors.primaryAccent,
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(cardSpacing),
            modifier = Modifier.nestedScroll(blockHorizontalPagerScroll)
        ) {
            items(
                items = accounts,
                key = { it.id },
                contentType = { "account_card" },
            ) { account ->
                HomeAccountCard(
                    account = account,
                    modifier = Modifier
                        .width(cardWidth)
                        .animateItem(),
                    onClick = { onAccountClick(account.id) },
                    isBalanceHidden = isBalanceHidden,
                )
            }
            item(key = "add_account_button", contentType = "add_account_card") {
                AddAccountCardItem(
                    modifier = Modifier
                        .width(cardWidth)
                        .animateItem(),
                    onClick = onAddAccountClick
                )
            }
        }
    }
}

/**
 * Заголовок ленты последних операций со ссылкой перехода ко всей истории.
 *
 * @param horizontalPadding Горизонтальный отступ заголовка.
 * @param modifier Модификатор контейнера строки.
 */
@Composable
private fun HomeTransactionsHeader(
    horizontalPadding: Dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, top = 24.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "История",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Заглушка, отображаемая при отсутствии операций в истории.
 *
 * @param horizontalPadding Горизонтальный отступ блока.
 * @param modifier Модификатор контейнера.
 */
@Composable
private fun HomeEmptyTransactionsView(
    horizontalPadding: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = horizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Операций пока нет.\nНажмите +, чтобы добавить первую.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Индикатор дополнительной постраничной загрузки внизу списка операций.
 *
 * @param modifier Модификатор контейнера индикатора.
 */
@Composable
private fun HomePaginationLoader(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// =========================================================================
// 3. PREVIEWS & ТЕСТОВЫЕ ДАННЫЕ
// =========================================================================

private val PreviewAccounts = listOf(
    Account(
        id = "1",
        name = "Основная карта",
        balance = Money(45_200_00L),
        currency = "RUB",
        type = AccountType.CARD,
        isDefault = true
    ),
    Account(
        id = "2",
        name = "Накопительный",
        balance = Money(120_000_00L),
        currency = "RUB",
        type = AccountType.SAVINGS
    )
)
private val PreviewCategories = listOf(
    Category(
        id = "1",
        name = "Продукты",
        type = CategoryType.EXPENSE,
        iconRes = "ic_shopping_cart",
        budgetLimit = Money.ZERO
    )
)
private val PreviewTransactions = listOf(
    Transaction(
        id = "1",
        amount = Money(2_070_00L),
        categoryId = "1",
        accountId = "1",
        type = TransactionType.EXPENSE,
        dateTime = System.currentTimeMillis(),
        note = "Покупка продуктов"
    )
)
@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun HomeScreenLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        HomeScreenContent(
            uiState = HomeUiState(
                isLoading = false,
                totalBalance = Money(165_200_00L),
                monthlyIncome = Money(85_000_00L),
                monthlyExpense = Money(32_000_00L),
                currentMonthName = "ноябрь",
                accounts = PreviewAccounts,
                categories = PreviewCategories,
                recentTransaction = PreviewTransactions
            )
        )
    }
}
@Preview(name = "Dark Theme", showBackground = true)
@Composable
private fun HomeScreenDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        HomeScreenContent(
            uiState = HomeUiState(
                isLoading = false,
                totalBalance = Money(165_200_00L),
                monthlyIncome = Money(85_000_00L),
                monthlyExpense = Money(32_000_00L),
                currentMonthName = "ноябрь",
                accounts = PreviewAccounts,
                categories = PreviewCategories,
                recentTransaction = PreviewTransactions
            )
        )
    }
}
@Preview(name = "Empty State", showBackground = true)
@Composable
private fun HomeScreenEmptyPreview() {
    FinancetrackerTheme(darkTheme = false) {
        HomeScreenContent(
            uiState = HomeUiState(
                isLoading = false,
                totalBalance = Money.ZERO,
                accounts = PreviewAccounts,
                categories = PreviewCategories,
                recentTransaction = emptyList()
            )
        )
    }
}
@Preview(name = "Loading State", showBackground = true)
@Composable
private fun HomeScreenLoadingPreview() {
    FinancetrackerTheme(darkTheme = false) {
        HomeScreenContent(
            uiState = HomeUiState(
                isLoading = true
            )
        )
    }
}