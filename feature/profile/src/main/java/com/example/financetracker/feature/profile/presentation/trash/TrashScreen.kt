package com.example.financetracker.feature.profile.presentation.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import com.example.financetracker.core.uikit.components.feedback.AppSnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.scroll.BottomEdgeFade
import com.example.financetracker.core.uikit.components.scroll.StandardBottomEdgeFadeHeight
import com.example.financetracker.core.uikit.components.scroll.rememberBottomEdgeFadeAlpha
import com.example.financetracker.core.uikit.components.selector.AppSegmentedControl
import com.example.financetracker.core.uikit.components.topbar.CollapsibleTopBar
import com.example.financetracker.core.uikit.components.topbar.CompactTopBarHeight
import com.example.financetracker.core.uikit.components.topbar.rememberTopBarCollapseFraction
import com.example.financetracker.core.uikit.error.toMessage
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.trash.components.DeletedAccountCard
import com.example.financetracker.feature.profile.presentation.trash.components.DeletedTransactionCard
import com.example.financetracker.feature.profile.presentation.trash.components.PurgeConfirmDialog
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.collections.get

private enum class TrashTab { ACCOUNTS, TRANSACTIONS }

/**
 * Корневой экран «Корзина» (Stateful).
 *
 * Подключает [TrashViewModel], считывает [TrashUiState]
 * и передаёт состояние и методы управления в [TrashScreenContent].
 *
 * @param onBack Нажатие кнопки «Назад».
 * @param modifier Модификатор корневого контейнера.
 * @param onOpenAccountDetails Переход к деталям счёта из выпадающего списка операций.
 * @param viewModel Экземпляр [TrashViewModel], предоставляемый через Koin.
 */
@Composable
fun TrashScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    onOpenAccountDetails: ((String) -> Unit)? = null,
    viewModel: TrashViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TrashScreenContent(
        uiState = uiState,
        onBack = onBack,
        onRestoreAccount = viewModel::restoreAccount,
        onPurgeAccount = viewModel::purgeAccount,
        modifier = modifier,
        isBalanceHidden = isBalanceHidden,
        onPurgeAllAccounts = viewModel::purgeAllDeletedAccounts,
        onGetAccountTransactions = { id -> viewModel.getAccountTransactions(id, 100) },
        onOpenAccountDetails = onOpenAccountDetails,
        onRestoreTransaction = viewModel::restoreTransaction,
        onPurgeTransaction = viewModel::purgeTransaction,
        onPurgeAllTransactions = viewModel::purgeAllDeletedTransactions,
        onClearError = viewModel::clearError,
    )
}

/**
 * Презентационный экран «Корзина» (Stateless).
 *
 * Отображает:
 * 1. Верхнюю панель с кнопкой возврата и действием «Очистить»;
 * 2. Переключатель вкладок «Счета» / «Операции» ([AppSegmentedControl]);
 * 3. Список удалённых счетов ([DeletedAccountCard]) и удалённых операций ([DeletedTransactionCard]);
 * 4. Заглушку пустого состояния ([TrashEmptyState]);
 * 5. Диалоги подтверждения безвозвратного удаления элементов ([PurgeConfirmDialog]).
 *
 * @param uiState Состояние экрана с удалёнными счетами, операциями и ошибками.
 * @param onBack Нажатие кнопки «Назад».
 * @param onRestoreAccount Восстановление счёта из корзины.
 * @param onPurgeAccount Безвозвратное удаление счёта.
 * @param modifier Модификатор корневого контейнера.
 * @param onPurgeAllAccounts Очистка всех удалённых счетов.
 * @param onGetAccountTransactions Получение сохранённых операций счёта.
 * @param onOpenAccountDetails Навигация к деталям счёта.
 * @param onRestoreTransaction Восстановление операции из корзины.
 * @param onPurgeTransaction Безвозвратное удаление операции.
 * @param onPurgeAllTransactions Очистка всех удалённых операций.
 * @param onClearError Сброс ошибки после её показа в Snackbar.
 * @param initialTab Выбранная вкладка по умолчанию (по умолчанию «Счета»).
 */
@Composable
private fun TrashScreenContent(
    uiState: TrashUiState,
    onBack: () -> Unit,
    onRestoreAccount: (String) -> Unit,
    onPurgeAccount: (String) -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    onPurgeAllAccounts: () -> Unit = {},
    onGetAccountTransactions: (suspend (String) -> List<Transaction>)? = null,
    onOpenAccountDetails: ((String) -> Unit)? = null,
    onRestoreTransaction: (String) -> Unit = {},
    onPurgeTransaction: (String) -> Unit = {},
    onPurgeAllTransactions: () -> Unit = {},
    onClearError: () -> Unit = {},
    initialTab: TrashTab = TrashTab.ACCOUNTS
) {
    var accountToPurge by remember { mutableStateOf<Account?>(null) }
    var expandedAccountId by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedTransactionId by rememberSaveable { mutableStateOf<String?>(null) }
    val categoriesMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val accountsMap = remember(uiState.allAccounts) { uiState.allAccounts.associateBy { it.id } }

    val dateFormat = remember {
        SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("ru"))
    }

    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var hasAutoSelectedTab by rememberSaveable { mutableStateOf(false) }
    var transactionToPurge by remember { mutableStateOf<Transaction?>(null) }
    val accountsListState = rememberLazyListState()
    val transactionsListState = rememberLazyListState()
    val activeListState = if (selectedTab == TrashTab.ACCOUNTS) accountsListState else transactionsListState
    val collapseFraction = rememberTopBarCollapseFraction(activeListState)
    val bottomFadeAlpha = rememberBottomEdgeFadeAlpha(activeListState)
    val layoutDirection = LocalLayoutDirection.current

    val snackbarHostState = remember { SnackbarHostState() }

    var showPurgeAllDialog by remember { mutableStateOf(false) }
    val canClearCurrentTab = when (selectedTab) {
        TrashTab.ACCOUNTS -> uiState.deletedAccounts.isNotEmpty()
        TrashTab.TRANSACTIONS -> uiState.deletedTransactions.isNotEmpty()
    }

    val snackbarScope = rememberCoroutineScope()
    val resources = LocalResources.current
    val showTrashMessage: (Int) -> Unit = { messageRes ->
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = resources.getString(messageRes),
                duration = SnackbarDuration.Short,
            )
        }
    }

    val errorText = uiState.error?.let { stringResource(it.toMessage()) }

    LaunchedEffect(uiState.isLoading, uiState.deletedAccounts.isEmpty(), uiState.deletedTransactions.isEmpty()) {
        if (!uiState.isLoading && !hasAutoSelectedTab) {
            hasAutoSelectedTab = true
            if (selectedTab == TrashTab.ACCOUNTS &&
                uiState.deletedAccounts.isEmpty() &&
                uiState.deletedTransactions.isNotEmpty()
            ) {
                selectedTab = TrashTab.TRANSACTIONS
            }
        }
    }

    LaunchedEffect(uiState.error) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(
                message = errorText,
                duration = SnackbarDuration.Short
            )
            onClearError()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { AppSnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        val topAndSideInsets = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            start = innerPadding.calculateStartPadding(layoutDirection),
            end = innerPadding.calculateEndPadding(layoutDirection),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(topAndSideInsets)
                .consumeWindowInsets(topAndSideInsets),
        ) {
            LazyColumn(
                state = activeListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = CompactTopBarHeight + 8.dp,
                    end = 16.dp,
                    bottom = 24.dp + innerPadding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "trash_tabs") {
                    AppSegmentedControl(
                        items = TrashTab.entries,
                        selectedItem = selectedTab,
                        onItemSelected = {
                            hasAutoSelectedTab = true
                            selectedTab = it
                        },
                        modifier = Modifier.padding(bottom = 4.dp),
                        label = { tab ->
                            when (tab) {
                                TrashTab.ACCOUNTS -> if (uiState.deletedAccounts.isNotEmpty()) {
                                    "Счета (${uiState.deletedAccounts.size})"
                                } else "Счета"

                                TrashTab.TRANSACTIONS -> if (uiState.deletedTransactions.isNotEmpty()) {
                                    "Операции (${uiState.deletedTransactions.size})"
                                } else "Операции"
                            }
                        }
                    )
                }

                when (selectedTab) {
                    TrashTab.ACCOUNTS -> {
                        if (uiState.deletedAccounts.isEmpty()) {
                            item(key = "empty_accounts") {
                                TrashEmptyState(
                                    subtitle = "Здесь появятся удалённые счета. Их можно восстановить со всей историей или удалить навсегда."
                                )
                            }
                        } else {
                            items(uiState.deletedAccounts, key = { it.id }) { account ->
                                val isExpanded = expandedAccountId == account.id
                                val deletedDateText = account.deletedAt?.let { dateFormat.format(Date(it)) }
                                DeletedAccountCard(
                                    account = account,
                                    isExpanded = isExpanded,
                                    deletedDateText = deletedDateText,
                                    categoriesMap = categoriesMap,
                                    accountsMap = accountsMap,
                                    onToggleExpand = {
                                        expandedAccountId = if (isExpanded) null else account.id
                                    },
                                    onRestore = {
                                        onRestoreAccount(account.id)
                                        showTrashMessage(R.string.trash_account_restored)
                                    },
                                    onPurge = { accountToPurge = account },
                                    onGetAccountTransactions = onGetAccountTransactions,
                                    onOpenAccountDetails = onOpenAccountDetails,
                                    isBalanceHidden = isBalanceHidden
                                )
                            }
                        }
                    }

                    TrashTab.TRANSACTIONS -> {
                        if (uiState.deletedTransactions.isEmpty()) {
                            item(key = "empty_transactions") {
                                TrashEmptyState(
                                    subtitle = "Здесь появятся удалённые операции. Их можно восстановить или удалить навсегда."
                                )
                            }
                        } else {
                            items(uiState.deletedTransactions, key = { it.id }) { transaction ->
                                val isExpanded = expandedTransactionId == transaction.id
                                val deletedDateText = transaction.deletedAt?.let { dateFormat.format(Date(it)) }
                                val transactionDateText = dateFormat.format(Date(transaction.dateTime))
                                DeletedTransactionCard(
                                    transaction = transaction,
                                    category = categoriesMap[transaction.categoryId],
                                    account = accountsMap[transaction.accountId],
                                    targetAccount = accountsMap[transaction.targetAccountId],
                                    isExpanded = isExpanded,
                                    deletedDateText = deletedDateText,
                                    transactionDateText = transactionDateText,
                                    onToggleExpand = {
                                        expandedTransactionId = if (isExpanded) null else transaction.id
                                    },
                                    onRestore = {
                                        onRestoreTransaction(transaction.id)
                                        showTrashMessage(R.string.trash_transaction_restored)
                                    },
                                    onPurge = { transactionToPurge = transaction },
                                    isBalanceHidden = isBalanceHidden,
                                )
                            }
                        }
                    }
                }
            }

            BottomEdgeFade(
                alpha = { bottomFadeAlpha.value },
                height = StandardBottomEdgeFadeHeight + innerPadding.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            CollapsibleTopBar(
                title = "Корзина",
                backContentDescription = "Назад",
                onBack = onBack,
                collapseFraction = { collapseFraction.value },
                actions = if (canClearCurrentTab) {
                    {
                        TextButton(
                            onClick = { showPurgeAllDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Text(
                                text = "Очистить",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                } else {
                    null
                },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }

    accountToPurge?.let { account ->
        PurgeConfirmDialog(
            title = "Удалить счёт навсегда?",
            description = "Счёт «${account.name}» будет полностью удалён из памяти устройства.",
            warningText = "Скрытые операции этого счёта будут удалены безвозвратно, а оставленные в истории сохранят его название. Это действие нельзя отменить.",
            onDismiss = { accountToPurge = null },
            onConfirm = {
                onPurgeAccount(account.id)
                showTrashMessage(R.string.trash_account_purged)
                accountToPurge = null
            }
        )
    }

    transactionToPurge?.let { transaction ->
        PurgeConfirmDialog(
            title = "Удалить операцию навсегда?",
            description = "Операция будет полностью удалена из памяти устройства.",
            warningText = "Баланс счёта уже пересчитан при удалении в корзину. Это действие нельзя отменить.",
            onDismiss = { transactionToPurge = null },
            onConfirm = {
                onPurgeTransaction(transaction.id)
                showTrashMessage(R.string.trash_transaction_purged)
                transactionToPurge = null
            }
        )
    }

    if (showPurgeAllDialog) {
        when (selectedTab) {
            TrashTab.ACCOUNTS -> {
                PurgeConfirmDialog(
                    title = "Очистить счета (${uiState.deletedAccounts.size})?",
                    description = "Все счета из корзины будут полностью удалены из памяти устройства.",
                    warningText = "Скрытые операции этих счетов будут удалены безвозвратно, а оставленные в истории сохранят названия счетов. Это действие нельзя отменить.",
                    onDismiss = { showPurgeAllDialog = false },
                    onConfirm = {
                        onPurgeAllAccounts()
                        expandedAccountId = null
                        showPurgeAllDialog = false
                        showTrashMessage(R.string.trash_cleared)
                    }
                )
            }

            TrashTab.TRANSACTIONS -> {
                PurgeConfirmDialog(
                    title = "Очистить операции (${uiState.deletedTransactions.size})?",
                    description = "Все удалённые операции из корзины будут полностью удалены из памяти устройства.",
                    warningText = "Балансы счетов уже пересчитаны при удалении в корзину. Это действие нельзя отменить.",
                    onDismiss = { showPurgeAllDialog = false },
                    onConfirm = {
                        onPurgeAllTransactions()
                        expandedTransactionId = null
                        showPurgeAllDialog = false
                        showTrashMessage(R.string.trash_cleared)
                    }
                )
            }
        }
    }
}

@Composable
private fun TrashEmptyState(subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 72.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(AppIcons.Delete),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Text(
                text = "В корзине пусто",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// =========================================================================
// PREVIEWS & ТЕСТОВЫЕ ДАННЫЕ
// =========================================================================

private val previewTrashAccounts = listOf(
    Account(
        id = "acc1",
        name = "Тинькофф Black",
        balance = Money(42_500_00L),
        type = AccountType.CARD,
        isDeleted = true,
        deletedAt = 1764000000000L
    ),
    Account(
        id = "acc2",
        name = "Накопления",
        balance = Money(120_000_00L),
        type = AccountType.SAVINGS,
        isDeleted = true,
        deletedAt = 1763900000000L
    )
)

private val previewTrashActiveAccount = Account(
    id = "acc_active",
    name = "Основная карта",
    balance = Money(54_000_00L),
    type = AccountType.CARD
)

private val previewTrashCategories = listOf(
    Category(id = "cat1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries"),
    Category(id = "cat2", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary"),
)

private val previewTrashTransactions = listOf(
    Transaction(
        id = "tx1",
        amount = Money(1_890_00L),
        type = TransactionType.EXPENSE,
        categoryId = "cat1",
        accountId = "acc_active",
        dateTime = 1763950000000L,
        note = "Магнит",
        isDeleted = true,
        deletedAt = 1764000000000L
    ),
    Transaction(
        id = "tx2",
        amount = Money(5_000_00L),
        type = TransactionType.TRANSFER,
        categoryId = "",
        accountId = "acc_active",
        targetAccountId = "acc1",
        dateTime = 1763920000000L,
        note = "Перевод на удалённый счёт",
        isDeleted = true,
        deletedAt = 1763990000000L
    )
)

@Preview(name = "1. Счета - Светлая", showBackground = true)
@Composable
private fun TrashScreenAccountsLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        TrashScreenContent(
            uiState = TrashUiState(
                isLoading = false,
                deletedAccounts = previewTrashAccounts,
                deletedTransactions = previewTrashTransactions,
                allAccounts = previewTrashAccounts + previewTrashActiveAccount,
                categories = previewTrashCategories,
            ),
            onBack = {},
            onRestoreAccount = {},
            onPurgeAccount = {},
            initialTab = TrashTab.ACCOUNTS
        )
    }
}

@Preview(name = "2. Операции - Светлая", showBackground = true)
@Composable
private fun TrashScreenTransactionsLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        TrashScreenContent(
            uiState = TrashUiState(
                isLoading = false,
                deletedAccounts = previewTrashAccounts,
                deletedTransactions = previewTrashTransactions,
                allAccounts = previewTrashAccounts + previewTrashActiveAccount,
                categories = previewTrashCategories,
            ),
            onBack = {},
            onRestoreAccount = {},
            onPurgeAccount = {},
            initialTab = TrashTab.TRANSACTIONS
        )
    }
}

@Preview(name = "3. Операции - Тёмная", showBackground = true)
@Composable
private fun TrashScreenTransactionsDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        TrashScreenContent(
            uiState = TrashUiState(
                isLoading = false,
                deletedAccounts = previewTrashAccounts,
                deletedTransactions = previewTrashTransactions,
                allAccounts = previewTrashAccounts + previewTrashActiveAccount,
                categories = previewTrashCategories,
            ),
            onBack = {},
            onRestoreAccount = {},
            onPurgeAccount = {},
            initialTab = TrashTab.TRANSACTIONS
        )
    }
}

@Preview(name = "4. Пустая корзина - Светлая", showBackground = true)
@Composable
private fun TrashScreenEmptyPreview() {
    FinancetrackerTheme(darkTheme = false) {
        TrashScreenContent(
            uiState = TrashUiState(
                isLoading = false,
                deletedAccounts = emptyList(),
                deletedTransactions = emptyList(),
            ),
            onBack = {},
            onRestoreAccount = {},
            onPurgeAccount = {},
            initialTab = TrashTab.TRANSACTIONS
        )
    }
}