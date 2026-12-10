package com.example.financetracker.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.navigation.ScreenKey
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.presentation.AnalyticsScreen
import com.example.financetracker.feature.analytics.presentation.AnalyticsScreenContent
import com.example.financetracker.feature.analytics.presentation.AnalyticsUiState
import com.example.financetracker.feature.analytics.presentation.categorydetail.CategoryAnalyticsScreen
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import com.example.financetracker.feature.home.presentation.accountdetail.AccountDetailScreen
import com.example.financetracker.feature.home.presentation.home.HomeScreenContent
import com.example.financetracker.feature.home.presentation.home.HomeUiState
import com.example.financetracker.feature.home.presentation.home.HomeViewModel
import com.example.financetracker.feature.home.presentation.sheets.account.AddAccountBottomSheet
import com.example.financetracker.feature.home.presentation.sheets.transaction.EditTransactionSheet
import com.example.financetracker.feature.home.presentation.sheets.transaction.QuickAddTransactionSheet
import com.example.financetracker.feature.profile.presentation.categories.CategoriesScreen
import com.example.financetracker.feature.profile.presentation.profile.ProfileScreen
import com.example.financetracker.feature.profile.presentation.trash.TrashScreen
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate

internal typealias OnOpenCategoryDetail = (
    categoryId: String,
    periodType: AnalyticsPeriodType,
    startDate: LocalDate,
    endDate: LocalDate,
) -> Unit

@Composable
fun MainScaffold(
    homeViewModel: HomeViewModel = koinViewModel()
) {

    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    MainScaffoldContent(
        homeUiState = homeUiState,
        onAddTransaction = { amount, categoryId, accountId, targetAccountId, type, note, dateTime ->
            homeViewModel.addTransaction(
                amount = amount,
                categoryId = categoryId,
                accountId = accountId,
                targetAccountId = targetAccountId,
                type = type,
                note = note,
                dateTime = dateTime
            )
        },
        onCreateAccount = { name, initialBalance, isDefault, type ->
            homeViewModel.createAccount(name, initialBalance, isDefault = isDefault, type = type)
        },
        onRestoreAccount = { accountId ->
            homeViewModel.restoreAccount(accountId)
        },
        onPurgeAccount = { accountId ->
            homeViewModel.purgeAccount(accountId)
        },
        onCheckDeletedAccount = { name ->
            homeViewModel.findDeletedAccountByName(name)
        },
        onGetAccountTransactions = { accountId, limit ->
            homeViewModel.getAccountTransactions(accountId, limit)
        },
        onUpdateTransaction = { transaction ->
            homeViewModel.updateTransaction(transaction)
        },
        onDeleteTransaction = { transactionId ->
            homeViewModel.deleteTransaction(transactionId)
        },
        onLoadMore = {
            homeViewModel.loadMoreTransactions()
        },
        onToggleBalanceVisibility = { homeViewModel.toggleBalanceVisibility() },
        onLearnFromFastInput = { rawText, categoryId, accountId, catChanged, accChanged ->
            homeViewModel.learnFromFastInput(rawText, categoryId, accountId, catChanged, accChanged)
        },
        onParseFastInput = { text, defaultAccId ->
            homeViewModel.parseFastInput(text, defaultAccId)
        },
        onClearError = {
            homeViewModel.clearError()
        },
        analyticsContent = { padding, isBalanceHidden, onOpenCategories, onOpenCategoryDetail ->
            AnalyticsScreen(
                contentPadding = padding,
                isBalanceHidden = isBalanceHidden,
                onOpenCategories = onOpenCategories,
                onOpenCategoryDetail = onOpenCategoryDetail
            )
        },
    )
}

@Composable
internal fun MainScaffoldContent(
    homeUiState: HomeUiState,
    onAddTransaction: (Money, String?, String, String?, TransactionType, String, Long) -> Unit,
    onCreateAccount: (String, Money, Boolean, AccountType) -> Unit = { _, _, _, _ -> },
    onCheckDeletedAccount: suspend (String) -> Account? = { null },
    onRestoreAccount: (String) -> Unit = {},
    onPurgeAccount: (String) -> Unit = {},
    onGetAccountTransactions: suspend (String, Int) -> List<Transaction> = { _, _ -> emptyList() },
    onUpdateTransaction: (Transaction) -> Unit = {},
    onDeleteTransaction: (String) -> Unit = {},
    onLoadMore: () -> Unit = {},
    onLearnFromFastInput: (String, String?, String?, Boolean, Boolean) -> Unit = { _, _, _, _, _ -> },
    onParseFastInput: (suspend (text: String, defaultAccountId: String?) -> ParsedTransactionDraft)? = null,
    onToggleBalanceVisibility: () -> Unit = {},
    analyticsContent: @Composable (
        contentPadding: PaddingValues,
        isBalanceHidden: Boolean,
        onOpenCategories: () -> Unit,
        onOpenCategoryDetail: OnOpenCategoryDetail,
    ) -> Unit = { padding, isBalanceHidden, _, _ ->
        AnalyticsScreenContent(
            uiState = AnalyticsUiState(
                periodStartDate = LocalDate.of(2026, 5, 1),
                periodEndDate = LocalDate.of(2026, 5, 31),
                isLoading = false,
            ),
            isBalanceHidden = isBalanceHidden,
            contentPadding = padding,
        )
    },
    onClearError: () -> Unit = {}
) {

    // Стек навигации Navigation 3 для детальных экранов (автоматически переживает поворот экрана и смерть процесса)
    val backStack = rememberNavBackStack(ScreenKey.Home)

    val navigateTo: (ScreenKey) -> Unit = { targetKey ->
        if (backStack.lastOrNull() != targetKey) {
            backStack.add(targetKey)
        }
    }
    val navigateBackSafely: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }
    val popScreen: (ScreenKey) -> Unit = { expectedKey ->
        if (backStack.size > 1 && backStack.lastOrNull() == expectedKey) {
            backStack.removeLastOrNull()
        }
    }

    val currentKey = backStack.lastOrNull() ?: ScreenKey.Home
    val currentHomeUiState by rememberUpdatedState(homeUiState)

    // Скрытый detail-экран отключает локальный BackHandler вкладок во время анимации выхода
    val isDetailOpen = currentKey != ScreenKey.Home
    val currentIsDetailOpen by rememberUpdatedState(isDetailOpen)

    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    var quickAddType by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    var quickAddAccountId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddAccountSheet by rememberSaveable { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }

    // NavDisplay отрисовывает экраны, задаёт общие переходы и управляет системным "Назад"
    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        onBack = navigateBackSafely,
        transitionSpec = NavigationTransitions.horizontalPush(),
        popTransitionSpec = NavigationTransitions.horizontalPop(),
        predictivePopTransitionSpec = NavigationTransitions.horizontalPredictivePop()
    ) { key ->
        when (key) {
            // Основной экран с горизонтальным свайпом вкладок и нижней панелью
            is ScreenKey.Home -> NavEntry(key) {
                MainTabsContent(
                    homeUiState = currentHomeUiState,
                    isBackHandlerEnabled = !currentIsDetailOpen,
                    onCreateAccount = onCreateAccount,
                    onAccountClick = { accountId ->
                        navigateTo(ScreenKey.AccountDetail(accountId))
                    },
                    onCheckDeletedAccount = onCheckDeletedAccount,
                    onRestoreAccount = onRestoreAccount,
                    onPurgeAccount = onPurgeAccount,
                    onGetAccountTransactions = onGetAccountTransactions,
                    onLoadMore = onLoadMore,
                    onClearError = onClearError,
                    onOpenCategories = {
                        navigateTo(ScreenKey.Categories)
                    },
                    onOpenTrash = {
                        navigateTo(ScreenKey.Trash)
                    },
                    onOpenCategoryDetail = { categoryId, periodType, startDate, endDate ->
                        navigateTo(
                            ScreenKey.CategoryAnalytics(
                                categoryId = categoryId,
                                periodTypeName = periodType.name,
                                startEpochDay = startDate.toEpochDay(),
                                endEpochDay = endDate.toEpochDay(),
                            )
                        )
                    },
                    onAddTransactionClick = {
                        quickAddType = TransactionType.EXPENSE
                        quickAddAccountId = null
                        showQuickAdd = true
                    },
                    onTransactionClick = { editingTransaction = it },
                    onToggleBalanceVisibility = onToggleBalanceVisibility,
                    analyticsContent = analyticsContent,
                )
            }

            is ScreenKey.AccountDetail -> NavEntry(key) {
                AccountDetailScreen(
                    accountId = key.accountId,
                    onBack = { popScreen(key) },
                    isBalanceHidden = currentHomeUiState.isBalanceHidden,
                    onToggleBalanceVisibility = onToggleBalanceVisibility,
                    onActionClick = { type ->
                        showQuickAdd = true
                        quickAddType = type
                        quickAddAccountId = key.accountId
                    },
                    onTransactionClick = { transaction ->
                        editingTransaction = transaction
                    },
                )
            }

            is ScreenKey.Categories -> NavEntry(key) {
                CategoriesScreen(
                    onBack = { popScreen(key) },
                )
            }

            is ScreenKey.CategoryAnalytics -> NavEntry(key) {
                val periodType = AnalyticsPeriodType.entries
                    .find { it.name == key.periodTypeName } ?: AnalyticsPeriodType.MONTH
                CategoryAnalyticsScreen(
                    categoryId = key.categoryId,
                    periodType = periodType,
                    periodStartDate = LocalDate.ofEpochDay(key.startEpochDay),
                    periodEndDate = LocalDate.ofEpochDay(key.endEpochDay),
                    isBalanceHidden = currentHomeUiState.isBalanceHidden,
                    onBack = { popScreen(key) },
                    onTransactionClick = { editingTransaction = it }
                )
            }

            is ScreenKey.Trash -> NavEntry(key) {
                TrashScreen(
                    onBack = { popScreen(key) },
                    onOpenAccountDetails = { accountId ->
                        navigateTo(ScreenKey.AccountDetail(accountId))
                    },
                    isBalanceHidden = currentHomeUiState.isBalanceHidden
                )
            }

            else -> NavEntry(key) {}
        }
    }

    if (showQuickAdd) {
        QuickAddTransactionSheet(
            categories = homeUiState.categories,
            accounts = homeUiState.accounts,
            initialType = quickAddType,
            initialAccountId = quickAddAccountId,
            onDismiss = { showQuickAdd = false },
            onAddNewAccount = {
                showQuickAdd = false
                showAddAccountSheet = true
            },
            onAddClick = { amount, categoryId, accountId, targetAccountId, type, note, dateTime ->
                onAddTransaction(
                    amount,
                    categoryId,
                    accountId,
                    targetAccountId,
                    type,
                    note,
                    dateTime
                )
            },
            onLearnFromFastInput = onLearnFromFastInput,
            onParseFastInput = onParseFastInput,
        )
    }

    if (showAddAccountSheet) {
        AddAccountBottomSheet(
            onDismiss = {
                showAddAccountSheet = false
                // При закрытии возвращаем шторку операции назад
                showQuickAdd = true
            },
            onAddClick = { name, initialBalance, isDefault, type ->
                onCreateAccount(name, initialBalance, isDefault, type)
                showAddAccountSheet = false
                // После успешного создания возвращаем шторку операции
                showQuickAdd = true
            },
            onCheckDeletedAccount = onCheckDeletedAccount,
            onRestoreDeletedAccount = { accountId ->
                onRestoreAccount(accountId)
                showAddAccountSheet = false
                showQuickAdd = true
            },
            onPurgeDeletedAccount = { accountId ->
                onPurgeAccount(accountId)
            },
            onGetAccountTransactions = { id -> onGetAccountTransactions(id, 100) },
            categories = currentHomeUiState.categories,
            deletedAccounts = currentHomeUiState.deletedAccounts,
            accounts = currentHomeUiState.accounts,
            isBalanceHidden = currentHomeUiState.isBalanceHidden,
        )
    }

    editingTransaction?.let { transaction ->
        EditTransactionSheet(
            transaction = transaction,
            categories = homeUiState.categories,
            accounts = homeUiState.accounts,
            onDismiss = { editingTransaction = null },
            onSave = onUpdateTransaction,
            onDelete = onDeleteTransaction
        )
    }
}

@Composable
private fun MainTabsContent(
    homeUiState: HomeUiState,
    isBackHandlerEnabled: Boolean,
    onCreateAccount: (String, Money, Boolean, AccountType) -> Unit,
    onAccountClick: (String) -> Unit,
    onCheckDeletedAccount: suspend (String) -> Account?,
    onRestoreAccount: (String) -> Unit,
    onPurgeAccount: (String) -> Unit,
    onGetAccountTransactions: suspend (String, Int) -> List<Transaction>,
    onLoadMore: () -> Unit,
    onClearError: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenCategoryDetail: OnOpenCategoryDetail,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    onToggleBalanceVisibility: () -> Unit,
    analyticsContent: @Composable (
        contentPadding: PaddingValues,
        isBalanceHidden: Boolean,
        onOpenCategories: () -> Unit,
        onOpenCategoryDetail: OnOpenCategoryDetail,
    ) -> Unit,
) {
    // Пейджер для горизонтального свайпа между тремя вкладками
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { NavTab.entries.size }
    )
    val coroutineScope = rememberCoroutineScope()

    // Активная вкладка синхронизирована с целевой страницей свайпа
    val currentTab = NavTab.entries[pagerState.targetPage]

    // Нажатие Назад на Аналитике или Профиле возвращает на Главную
    BackHandler(enabled = isBackHandlerEnabled && pagerState.targetPage != 0) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(0)
        }
    }

    Scaffold(
        bottomBar = {
            BottomNavBar(
                currentTab = currentTab,
                onTabSelected = { tab ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(tab.ordinal)
                    }
                }
            )
        },
        floatingActionButton = {
            // Кнопка + плавно появляется только на Главной странице
            AnimatedVisibility(
                visible = pagerState.targetPage == 0,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                FloatingActionButton(
                    onClick = onAddTransactionClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Добавить операцию")
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            // Предварительная загрузка соседних вкладок для 120 fps
            beyondViewportPageCount = 1
        ) { page ->
            when (page) {
                0 -> HomeScreenContent(
                    uiState = homeUiState,
                    contentPadding = innerPadding,
                    onAddAccount = onCreateAccount,
                    onAccountClick = onAccountClick,
                    onCheckDeletedAccount = onCheckDeletedAccount,
                    onRestoreDeletedAccount = onRestoreAccount,
                    onPurgeDeletedAccount = onPurgeAccount,
                    onGetAccountTransactions = { id -> onGetAccountTransactions(id, 100) },
                    onLoadMore = onLoadMore,
                    onClearError = onClearError,
                    onTransactionsClick = onTransactionClick,
                    onToggleBalanceVisibility = onToggleBalanceVisibility,
                )

                1 -> analyticsContent(
                    innerPadding,
                    homeUiState.isBalanceHidden,
                    onOpenCategories,
                    onOpenCategoryDetail,
                )

                2 -> ProfileScreen(
                    modifier = Modifier.padding(innerPadding),
                    onOpenCategories = onOpenCategories,
                    onOpenTrash = onOpenTrash
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MainScaffoldLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        MainScaffoldContent(
            homeUiState = HomeUiState(
                isLoading = false,
                totalBalance = Money(43_965_72L),
                accounts = listOf(
                    Account(id = "1", name = "Основная карта", balance = Money(43_965_72L), currency = "RUB", isDefault = true)
                )
            ),
            onAddTransaction = { _, _, _, _, _, _, _ -> },
            onCreateAccount = { _, _, _, _ -> },

        )
    }
}
@Preview(showBackground = true)
@Composable
private fun MainScaffoldDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        MainScaffoldContent(
            homeUiState = HomeUiState(
                isLoading = false,
                totalBalance = Money(43_965_72L),
                accounts = listOf(
                    Account(id = "1", name = "Основная карта", balance = Money(43_965_72L), currency = "RUB", isDefault = true)
                )
            ),
            onAddTransaction = { _, _, _, _, _, _, _ -> },
            onCreateAccount = { _, _, _, _ -> },

        )
    }
}
