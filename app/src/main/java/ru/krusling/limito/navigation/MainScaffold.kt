package ru.krusling.limito.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import ru.krusling.limito.core.uikit.components.feedback.AppSnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import ru.krusling.limito.R
import ru.krusling.limito.core.model.Account
import ru.krusling.limito.core.model.AccountType
import ru.krusling.limito.core.model.AppSettings
import ru.krusling.limito.core.model.AppUpdateState
import ru.krusling.limito.core.model.CategoryType
import ru.krusling.limito.core.model.Money
import ru.krusling.limito.core.model.QuickAddDefaultMode
import ru.krusling.limito.core.model.Transaction
import ru.krusling.limito.core.model.TransactionType
import ru.krusling.limito.core.model.repository.AppSettingsRepository
import ru.krusling.limito.core.navigation.ScreenKey
import ru.krusling.limito.core.uikit.theme.FinancetrackerTheme
import ru.krusling.limito.feature.analytics.presentation.AnalyticsScreen
import ru.krusling.limito.feature.analytics.presentation.AnalyticsScreenContent
import ru.krusling.limito.feature.analytics.presentation.AnalyticsUiState
import ru.krusling.limito.feature.analytics.presentation.categorydetail.CategoryAnalyticsScreen
import ru.krusling.limito.feature.analytics.presentation.model.AnalyticsPeriodType
import ru.krusling.limito.feature.home.domain.model.ParsedTransactionDraft
import ru.krusling.limito.feature.home.presentation.accountdetail.AccountDetailScreen
import ru.krusling.limito.feature.home.presentation.home.HomeHistoryFilterActions
import ru.krusling.limito.feature.home.presentation.home.HomeUiState
import ru.krusling.limito.feature.home.presentation.home.HomeViewModel
import ru.krusling.limito.feature.home.presentation.sheets.account.AddAccountBottomSheet
import ru.krusling.limito.feature.home.presentation.sheets.transaction.EditTransactionSheet
import ru.krusling.limito.feature.home.presentation.sheets.transaction.QuickAddAccountSlot
import ru.krusling.limito.feature.home.presentation.sheets.transaction.QuickAddTransactionDraft
import ru.krusling.limito.feature.home.presentation.sheets.transaction.QuickAddTransactionSheet
import ru.krusling.limito.feature.profile.presentation.about.AboutScreen
import ru.krusling.limito.feature.profile.presentation.about.LegalDocumentScreen
import ru.krusling.limito.feature.profile.presentation.about.LegalDocumentType
import ru.krusling.limito.feature.profile.presentation.about.LicensesScreen
import ru.krusling.limito.feature.profile.presentation.accounts.AccountsScreen
import ru.krusling.limito.feature.profile.presentation.categories.CategoriesScreen
import ru.krusling.limito.feature.profile.presentation.categories.sheet.AddCategorySheet
import ru.krusling.limito.feature.profile.presentation.monthlylimits.MonthlyLimitsScreen
import ru.krusling.limito.feature.profile.presentation.trash.TrashScreen
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.LocalDate

internal typealias OnOpenCategoryDetail = (
    categoryId: String,
    periodType: AnalyticsPeriodType,
    startDate: LocalDate,
    endDate: LocalDate,
) -> Unit

@Composable
fun MainScaffold(
    homeViewModel: HomeViewModel = koinViewModel(),
    appSettingsRepository: AppSettingsRepository = koinInject(),
    updateState: AppUpdateState = AppUpdateState.Hidden,
    onStartUpdate: () -> Unit = {},
    onCompleteUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
) {
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val recentFastInputPhrases by homeViewModel.recentFastInputPhrases.collectAsStateWithLifecycle()
    val settingsFlow = remember(appSettingsRepository) { appSettingsRepository.observeSettings() }
    val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())

    MainScaffoldContent(
        homeUiState = homeUiState,
        quickAddDefaultMode = settings.quickAddDefaultMode,
        quickAddLongPressVoice = settings.quickAddLongPressVoice,
        onAddTransaction = { amount, categoryId, accountId, targetAccountId, type, note, dateTime, onSaved ->
            homeViewModel.addTransaction(
                amount = amount,
                categoryId = categoryId,
                accountId = accountId,
                targetAccountId = targetAccountId,
                type = type,
                note = note,
                dateTime = dateTime,
                onSaved = onSaved
            )
        },
        onCreateAccount = { name, initialBalance, isDefault, type, iconRes, onCreated ->
            homeViewModel.createAccount(
                name = name,
                initialBalance = initialBalance,
                isDefault = isDefault,
                type = type,
                iconRes = iconRes,
                onCreated = onCreated,
            )
        },
        onCreateCategory = { name, type, iconRes, budgetLimit, onCreated ->
            homeViewModel.createCategory(
                name = name,
                type = type,
                iconRes = iconRes,
                budgetLimit = budgetLimit,
                onCreated = onCreated,
            )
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
        onGetTransactionById = { id ->
            homeViewModel.getTransactionById(id)
        },
        onUpdateTransaction = { transaction ->
            homeViewModel.updateTransaction(transaction)
        },
        onDeleteTransaction = { transactionId, onDeleted ->
            homeViewModel.deleteTransaction(transactionId, onDeleted)
        },
        onRestoreTransaction = { transactionId ->
            homeViewModel.restoreTransaction(transactionId)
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
        limitsContent = { padding, isBalanceHidden, listState ->
            MonthlyLimitsScreen(
                contentPadding = padding,
                listState = listState,
                isBalanceHidden = isBalanceHidden,
            )
        },
        analyticsContent = { padding, isBalanceHidden, isAnalyticsBackEnabled, listState, onOpenMonthlyLimits, onOpenCategoryDetail ->
            AnalyticsScreen(
                contentPadding = padding,
                isBalanceHidden = isBalanceHidden,
                isBackHandlerEnabled = isAnalyticsBackEnabled,
                listState = listState,
                onOpenMonthlyLimits = onOpenMonthlyLimits,
                onOpenCategoryDetail = onOpenCategoryDetail
            )
        },
        recentFastInputPhrases = recentFastInputPhrases,
        onClearFastInputHistory = { homeViewModel.clearFastInputHistory() },
        historyFilterActions = remember(homeViewModel) {
            HomeHistoryFilterActions(
                onSearchQueryChange = homeViewModel::updateHistorySearchQuery,
                onUpdateFilter = homeViewModel::updateHistoryFilter,
                onResetFilters = homeViewModel::resetHistoryFilters,
                onCountMatches = homeViewModel::countFilteredTransactions,
            )
        },
        updateState = updateState,
        onStartUpdate = onStartUpdate,
        onCompleteUpdate = onCompleteUpdate,
        onDismissUpdate = onDismissUpdate,
    )
}

private enum class AddAccountOrigin { QUICK_ADD, ACCOUNTS }

@Composable
internal fun MainScaffoldContent(
    homeUiState: HomeUiState,
    onAddTransaction: (Money, String?, String, String?, TransactionType, String, Long, () -> Unit) -> Unit,
    onCreateAccount: (String, Money, Boolean, AccountType, String?, (String) -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onCreateCategory: (String, CategoryType, String, Money?, (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onCheckDeletedAccount: suspend (String) -> Account? = { null },
    onRestoreAccount: (String) -> Unit = {},
    onPurgeAccount: (String) -> Unit = {},
    onGetAccountTransactions: suspend (String, Int) -> List<Transaction> = { _, _ -> emptyList() },
    onGetTransactionById: suspend (String) -> Transaction? = { null },
    onUpdateTransaction: (Transaction) -> Unit = {},
    onDeleteTransaction: (String, () -> Unit) -> Unit = { _, _ -> },
    onRestoreTransaction: (String) -> Unit = {},
    onLoadMore: () -> Unit = {},
    onLearnFromFastInput: (String, String?, String?, Boolean, Boolean) -> Unit = { _, _, _, _, _ -> },
    onParseFastInput: (suspend (text: String, defaultAccountId: String?) -> ParsedTransactionDraft)? = null,
    onToggleBalanceVisibility: () -> Unit = {},
    limitsContent: @Composable (
        contentPadding: PaddingValues,
        isBalanceHidden: Boolean,
        listState: LazyListState,
    ) -> Unit = { _, _, _ -> },
    analyticsContent: @Composable (
        contentPadding: PaddingValues,
        isBalanceHidden: Boolean,
        isAnalyticsBackEnabled: Boolean,
        listState: LazyListState,
        onOpenMonthlyLimits: () -> Unit,
        onOpenCategoryDetail: OnOpenCategoryDetail,
    ) -> Unit = { padding, isBalanceHidden, _, listState, _, _ ->
        AnalyticsScreenContent(
            uiState = AnalyticsUiState(
                periodStartDate = LocalDate.of(2026, 5, 1),
                periodEndDate = LocalDate.of(2026, 5, 31),
                isLoading = false,
            ),
            isBalanceHidden = isBalanceHidden,
            contentPadding = padding,
            listState = listState,
        )
    },
    recentFastInputPhrases: List<String> = emptyList(),
    onClearFastInputHistory: () -> Unit = {},
    historyFilterActions: HomeHistoryFilterActions = HomeHistoryFilterActions(),
    onClearError: () -> Unit = {},
    quickAddDefaultMode: QuickAddDefaultMode = QuickAddDefaultMode.MANUAL,
    quickAddLongPressVoice: Boolean = true,
    updateState: AppUpdateState = AppUpdateState.Hidden,
    onStartUpdate: () -> Unit = {},
    onCompleteUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
) {

    // Стек навигации Navigation 3 для детальных экранов (автоматически переживает поворот экрана и смерть процесса)
    val backStack = rememberNavBackStack(ScreenKey.Home)
    val navigator = remember(backStack) { AppNavigator(backStack) }

    val currentHomeUiState by rememberUpdatedState(homeUiState)
    val currentIsDetailOpen by rememberUpdatedState(navigator.isDetailOpen)

    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    // Фиксируем режим для конкретного открытия, даже если настройки изменятся позже.
    var quickAddLaunchMode by rememberSaveable { mutableStateOf(QuickAddDefaultMode.MANUAL) }
    var quickAddType by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    var quickAddAccountId by rememberSaveable { mutableStateOf<String?>(null) }
    var quickAddAccountSlot by rememberSaveable { mutableStateOf(QuickAddAccountSlot.SOURCE) }
    var quickAddCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var addCategoryTypeFromQuickAdd by rememberSaveable { mutableStateOf<CategoryType?>(null) }
    var quickAddDraft by rememberSaveable(stateSaver = QuickAddTransactionDraft.NullableSaver) {
        mutableStateOf<QuickAddTransactionDraft?>(null)
    }
    var addAccountOrigin by rememberSaveable {
        mutableStateOf<AddAccountOrigin?>(null)
    }
    var editingTransactionId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var detailBackOverride by remember { mutableStateOf<(() -> Unit)?>(null) }

    val openTransactionEditor: (Transaction) -> Unit = { tx ->
        editingTransactionId = tx.id
        editingTransaction = tx
    }
    val closeTransactionEditor: () -> Unit = {
        editingTransactionId = null
        editingTransaction = null
    }

    LaunchedEffect(editingTransactionId) {
        val id = editingTransactionId ?: return@LaunchedEffect
        if (editingTransaction?.id == id) return@LaunchedEffect
        val restored = currentHomeUiState.recentTransaction.firstOrNull { it.id == id }
            ?: onGetTransactionById(id)
        if (restored != null) {
            editingTransaction = restored
        } else {
            editingTransactionId = null
        }
    }

    val scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)
    val undoSnackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val transactionMovedToTrashMessage = stringResource(R.string.transaction_moved_to_trash)
    val undoActionLabel = stringResource(R.string.action_undo)

    val resources = LocalResources.current
    val showSnackbarMessage: (
        message: String,
        actionLabel: String?,
        duration: SnackbarDuration,
        onAction: (() -> Unit)?,
    ) -> Unit = { message, actionLabel, duration, onAction ->
        snackbarScope.launch {
            undoSnackbarHostState.currentSnackbarData?.dismiss()
            val result = undoSnackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                withDismissAction = actionLabel != null,
                duration = duration,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
        onBack = navigator::navigateBack,
        transitionSpec = NavigationTransitions.horizontalPush(scrimColor),
        popTransitionSpec = NavigationTransitions.horizontalPop(scrimColor),
        predictivePopTransitionSpec = NavigationTransitions.horizontalPredictivePop(scrimColor),
        entryProvider = entryProvider {
            entry<ScreenKey.Home> {
                MainTabsContent(
                    homeUiState = currentHomeUiState,
                    isBackHandlerEnabled = !currentIsDetailOpen,
                    onCreateAccount = { name, initialBalance, isDefault, type, iconRes ->
                        onCreateAccount(name, initialBalance, isDefault, type, iconRes) {}
                    },
                    onAccountClick = { accountId ->
                        navigator.navigateTo(ScreenKey.AccountDetail(accountId))
                    },
                    onCheckDeletedAccount = onCheckDeletedAccount,
                    onRestoreAccount = onRestoreAccount,
                    onPurgeAccount = onPurgeAccount,
                    onGetAccountTransactions = onGetAccountTransactions,
                    onLoadMore = onLoadMore,
                    onClearError = onClearError,
                    onOpenCategories = {
                        navigator.navigateTo(ScreenKey.Categories)
                    },
                    onOpenTrash = {
                        navigator.navigateTo(ScreenKey.Trash)
                    },
                    onOpenCategoryDetail = { categoryId, periodType, startDate, endDate ->
                        navigator.navigateTo(
                            ScreenKey.CategoryAnalytics(
                                categoryId = categoryId,
                                periodTypeName = periodType.name,
                                startEpochDay = startDate.toEpochDay(),
                                endEpochDay = endDate.toEpochDay(),
                            )
                        )
                    },
                    quickAddDefaultMode = quickAddDefaultMode,
                    quickAddLongPressVoice = quickAddLongPressVoice,
                    onAddTransactionClick = { mode ->
                        quickAddLaunchMode = mode
                        quickAddType = TransactionType.EXPENSE
                        quickAddAccountId = null
                        quickAddAccountSlot = QuickAddAccountSlot.SOURCE
                        quickAddDraft = null
                        showQuickAdd = true
                    },
                    onTransactionClick = openTransactionEditor,
                    onToggleBalanceVisibility = onToggleBalanceVisibility,
                    limitsContent = limitsContent,
                    analyticsContent = analyticsContent,
                    historyFilterActions = historyFilterActions,
                    onOpenAccounts = { navigator.navigateTo(ScreenKey.Accounts) },
                    onOpenAbout = { navigator.navigateTo(ScreenKey.About) },
                    updateState = updateState,
                    onStartUpdate = onStartUpdate,
                    onCompleteUpdate = onCompleteUpdate,
                    onDismissUpdate = onDismissUpdate,
                )
            }

            entry<ScreenKey.AccountDetail> { key ->
                AccountDetailScreen(
                    accountId = key.accountId,
                    onBack = { navigator.popScreen(key) },
                    isBalanceHidden = currentHomeUiState.isBalanceHidden,
                    onToggleBalanceVisibility = onToggleBalanceVisibility,
                    onActionClick = { type ->
                        quickAddLaunchMode = QuickAddDefaultMode.MANUAL
                        quickAddType = type
                        quickAddAccountId = key.accountId
                        quickAddAccountSlot = QuickAddAccountSlot.SOURCE
                        quickAddDraft = null
                        showQuickAdd = true
                    },
                    onTransactionClick = openTransactionEditor,
                    onAccountDeleted = { accountId, accountName ->
                        showSnackbarMessage(
                            resources.getString(
                                R.string.account_moved_to_trash,
                                accountName
                            ),
                            undoActionLabel,
                            SnackbarDuration.Long,
                        ) { onRestoreAccount(accountId) }
                    },
                )
            }

            entry<ScreenKey.Categories> { key ->
                CategoriesScreen(
                    onBack = { navigator.popScreen(key) },
                )
            }

            entry<ScreenKey.Accounts> { key ->
                AccountsScreen(
                    onBack = { navigator.popScreen(key) },
                    onAccountClick = { accountId ->
                        navigator.navigateTo(ScreenKey.AccountDetail(accountId))
                    },
                    onAddAccountClick = { addAccountOrigin = AddAccountOrigin.ACCOUNTS },
                    onOpenTrash = { navigator.navigateTo(ScreenKey.Trash) },
                    isBalanceHidden = currentHomeUiState.isBalanceHidden,
                    onToggleBalanceVisibility = onToggleBalanceVisibility,
                )
            }

            entry<ScreenKey.About> { key ->
                AboutScreen(
                    onBack = { navigator.popScreen(key) },
                    onOpenPrivacyPolicy = {
                        navigator.navigateTo(
                            ScreenKey.LegalDocument(LegalDocumentType.PRIVACY_POLICY.name)
                        )
                    },
                    onOpenTermsOfUse = {
                        navigator.navigateTo(
                            ScreenKey.LegalDocument(LegalDocumentType.TERMS_OF_USE.name)
                        )
                    },
                    onOpenLicenses = { navigator.navigateTo(ScreenKey.Licenses) },
                )
            }

            entry<ScreenKey.LegalDocument> { key ->
                val documentType = LegalDocumentType.entries
                    .find { it.name == key.documentTypeName }
                    ?: LegalDocumentType.PRIVACY_POLICY
                LegalDocumentScreen(
                    documentType = documentType,
                    onBack = { navigator.popScreen(key) },
                )
            }

            entry<ScreenKey.Licenses> { key ->
                LicensesScreen(
                    onBack = { navigator.popScreen(key) },
                )
            }

            entry<ScreenKey.CategoryAnalytics> { key ->
                val periodType = AnalyticsPeriodType.entries
                    .find { it.name == key.periodTypeName } ?: AnalyticsPeriodType.MONTH
                CategoryAnalyticsScreen(
                    categoryId = key.categoryId,
                    periodType = periodType,
                    periodStartDate = LocalDate.ofEpochDay(key.startEpochDay),
                    periodEndDate = LocalDate.ofEpochDay(key.endEpochDay),
                    isBalanceHidden = currentHomeUiState.isBalanceHidden,
                    onBack = { navigator.popScreen(key) },
                    onTransactionClick = openTransactionEditor,
                    onRegisterBackHandler = { detailBackOverride = it },
                )
            }

            entry<ScreenKey.Trash> { key ->
                TrashScreen(
                    onBack = { navigator.popScreen(key) },
                    onOpenAccountDetails = { accountId ->
                        navigator.navigateTo(ScreenKey.AccountDetail(accountId))
                    },
                    isBalanceHidden = currentHomeUiState.isBalanceHidden
                )
            }
        }
        )

        AppSnackbarHost(
            hostState = undoSnackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (navigator.isDetailOpen) 16.dp else 96.dp),
        )
    }

    // Перехватываем Back только когда вложенный экран зарегистрировал локальное действие
    // (например, сброс выделенного столбца в CategoryAnalyticsScreen);
    // во всех остальных случаях возврат идёт через нативный Predictive Back в NavDisplay.
    BackHandler(
        enabled = navigator.isDetailOpen && detailBackOverride != null,
        onBack = { detailBackOverride?.invoke() },
    )

    if (showQuickAdd) {
        QuickAddTransactionSheet(
            categories = homeUiState.categories,
            accounts = homeUiState.accounts,
            initialType = quickAddType,
            initialLaunchMode = quickAddLaunchMode,
            initialAccountId = quickAddAccountId,
            preferredAccountSlot = quickAddAccountSlot,
            preferredCategoryId = quickAddCategoryId,
            restoredDraft = quickAddDraft,
            isBalanceHidden = currentHomeUiState.isBalanceHidden,
            onDismiss = {
                showQuickAdd = false
                quickAddDraft = null
                quickAddAccountId = null
                quickAddCategoryId = null
                quickAddAccountSlot = QuickAddAccountSlot.SOURCE
            },
            onAddNewAccount = { draft, slot ->
                quickAddDraft = draft
                quickAddAccountSlot = slot
                quickAddAccountId = null
                showQuickAdd = false
                addAccountOrigin = AddAccountOrigin.QUICK_ADD
            },
            onAddNewCategory = { draft, categoryType ->
                quickAddDraft = draft
                quickAddCategoryId = null
                showQuickAdd = false
                addCategoryTypeFromQuickAdd = categoryType
            },
            onAddClick = { amount, categoryId, accountId, targetAccountId, type, note, dateTime, onSaved ->
                onAddTransaction(
                    amount,
                    categoryId,
                    accountId,
                    targetAccountId,
                    type,
                    note,
                    dateTime,
                    onSaved
                )
            },
            onLearnFromFastInput = onLearnFromFastInput,
            onParseFastInput = onParseFastInput,
            recentFastInputPhrases = recentFastInputPhrases,
            onClearFastInputHistory = onClearFastInputHistory,
        )
    }

    if (addAccountOrigin != null) {
        val returnToQuickAdd = addAccountOrigin == AddAccountOrigin.QUICK_ADD

        AddAccountBottomSheet(
            onDismiss = {
                addAccountOrigin = null
                showQuickAdd = returnToQuickAdd
            },
            onAddClick = { name, initialBalance, isDefault, type, iconRes ->
                onCreateAccount(name, initialBalance, isDefault, type, iconRes) { newId ->
                    if (returnToQuickAdd) quickAddAccountId = newId
                }
                showSnackbarMessage(
                    resources.getString(R.string.account_created),
                    null,
                    SnackbarDuration.Short,
                    null,
                )
                addAccountOrigin = null
                showQuickAdd = returnToQuickAdd
            },
            onCheckDeletedAccount = onCheckDeletedAccount,
            onRestoreDeletedAccount = { accountId ->
                onRestoreAccount(accountId)
                showSnackbarMessage(
                    resources.getString(R.string.account_restored),
                    null,
                    SnackbarDuration.Short,
                    null,
                )
                if (returnToQuickAdd) quickAddAccountId = accountId
                addAccountOrigin = null
                showQuickAdd = returnToQuickAdd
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

    addCategoryTypeFromQuickAdd?.let { initialCategoryType ->
        AddCategorySheet(
            initialType = initialCategoryType,
            onDismiss = {
                addCategoryTypeFromQuickAdd = null
                showQuickAdd = true
            },
            onAddCategory = { name, type, iconRes, budgetLimit ->
                onCreateCategory(name, type, iconRes, budgetLimit) { newId ->
                    quickAddCategoryId = newId
                }
                showSnackbarMessage(
                    resources.getString(R.string.category_created),
                    null,
                    SnackbarDuration.Short,
                    null,
                )
                addCategoryTypeFromQuickAdd = null
                showQuickAdd = true
            },
        )
    }

    editingTransaction?.let { transaction ->
        EditTransactionSheet(
            transaction = transaction,
            categories = homeUiState.categories,
            accounts = homeUiState.accounts,
            onDismiss = closeTransactionEditor,
            onSave = { updated ->
                onUpdateTransaction(updated)
                showSnackbarMessage(
                    resources.getString(R.string.transaction_saved),
                    null,
                    SnackbarDuration.Short,
                    null,
                )
            },
            onDelete = { txId ->
                onDeleteTransaction(txId) {
                    showSnackbarMessage(
                        transactionMovedToTrashMessage,
                        undoActionLabel,
                        SnackbarDuration.Long,
                    ) { onRestoreTransaction(txId) }
                }
            },
            isBalanceHidden = currentHomeUiState.isBalanceHidden,
        )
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
            onAddTransaction = { _, _, _, _, _, _, _, _ -> },
            onCreateAccount = { _, _, _, _, _, _ -> },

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
            onAddTransaction = { _, _, _, _, _, _, _, _ -> },
            onCreateAccount = { _, _, _, _, _, _ -> },

        )
    }
}
