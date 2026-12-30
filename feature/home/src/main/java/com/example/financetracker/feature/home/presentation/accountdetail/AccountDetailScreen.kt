package com.example.financetracker.feature.home.presentation.accountdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import com.example.financetracker.core.uikit.components.feedback.AppSnackbarHost
import com.example.financetracker.feature.home.R
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.DeletedAccountBanner
import com.example.financetracker.core.uikit.components.scroll.BottomEdgeFade
import com.example.financetracker.core.uikit.components.scroll.StandardBottomEdgeFadeHeight
import com.example.financetracker.core.uikit.components.scroll.rememberBottomEdgeFadeAlpha
import com.example.financetracker.core.uikit.components.topbar.CompactTopBarHeight
import com.example.financetracker.core.uikit.components.topbar.rememberTopBarCollapseFraction
import com.example.financetracker.core.uikit.components.transaction.TransactionTrailingMode
import com.example.financetracker.core.uikit.error.toMessage
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.home.presentation.accountdetail.components.AccountBalanceSection
import com.example.financetracker.feature.home.presentation.accountdetail.components.AccountDetailHorizontalPadding
import com.example.financetracker.feature.home.presentation.accountdetail.components.AccountDetailTopBar
import com.example.financetracker.feature.home.presentation.accountdetail.components.AccountPaginationLoader
import com.example.financetracker.feature.home.presentation.accountdetail.components.AccountQuickActionsRow
import com.example.financetracker.feature.home.presentation.accountdetail.components.AccountTransactionsEmptyState
import com.example.financetracker.feature.home.presentation.accountdetail.components.DeleteAccountConfirmDialog
import com.example.financetracker.feature.home.presentation.sheets.account.EditAccountBottomSheet
import com.example.financetracker.feature.home.presentation.components.TransactionHistoryPrefetchDistance
import com.example.financetracker.feature.home.presentation.components.isNearTransactionHistoryEnd
import com.example.financetracker.feature.home.presentation.components.transactionDayItems
import com.example.financetracker.feature.home.util.groupTransactionByDay
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf


/** Нижний отступ прокручиваемой ленты экрана деталей счёта */
private val ContentBottomClearance = 24.dp


// =========================================================================
// ОСНОВНЫЕ КОМПОНЕНТЫ ЭКРАНА (ENTRY POINTS)
// =========================================================================

/**
 * Корневой детальный экран счёта (Stateful).
 *
 * Подключает [AccountDetailViewModel], считывает [AccountDetailUiState]
 * и передаёт состояние и колбэки в презентационный компонент [AccountDetailScreenContent].
 *
 * @param accountId Идентификатор счёта.
 * @param onBack Нажатие кнопки «Назад».
 * @param modifier Модификатор корневого контейнера.
 * @param isBalanceHidden Признак скрытия сумм баланса и операций.
 * @param onToggleBalanceVisibility Вызывается при переключении видимости балансов.
 * @param onActionClick Вызывается при нажатии на быстрые действия («Расход», «Доход», «Перевод»).
 * @param onTransactionClick Вызывается при нажатии на операцию в ленте.
 * @param viewModel Экземпляр [AccountDetailViewModel], создаваемый через Koin с параметром `accountId`.
 */
@Composable
fun AccountDetailScreen(
    accountId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    onToggleBalanceVisibility: () -> Unit = {},
    onActionClick: (TransactionType) -> Unit = {},
    onTransactionClick: (Transaction) -> Unit = {},
    onAccountDeleted: (accountId: String, accountName: String) -> Unit = { _, _ -> },
    viewModel: AccountDetailViewModel = koinViewModel(key = accountId) { parametersOf(accountId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Фиксируем снимок счета в момент удаления, чтобы при анимации выхода
    // экран не перепрыгивал в вид «В корзине»
    var frozenAccount by remember(accountId) { mutableStateOf<Account?>(null) }
    val displayAccount = frozenAccount ?: uiState.account

    when {
        displayAccount != null -> {
            AccountDetailScreenContent(
                uiState = uiState.copy(account = displayAccount),
                onBack = onBack,
                onSave = viewModel::updateAccount,
                onDelete = { deletedTransactions ->
                    frozenAccount = displayAccount
                    viewModel.deleteAccount(deletedTransactions)
                    onAccountDeleted(displayAccount.id, displayAccount.name)
                    onBack()
                },
                onToggleDefaultAccount = viewModel::setDefaultAccount,
                onActionClick = onActionClick,
                onTransactionClick = { tx ->
                    if (!displayAccount.isDeleted) {
                        onTransactionClick(tx)
                    }
                },
                onLoadMore = viewModel::loadMoreTransactions,
                onClearError = viewModel::clearError,
                isBalanceHidden = isBalanceHidden,
                onToggleBalanceVisibility = onToggleBalanceVisibility,
                modifier = modifier
            )
        }

        uiState.isLoading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        else -> {
            LaunchedEffect(accountId) {
                onBack()
            }
        }
    }
}

/**
 * Презентационный детальный экран счёта (Stateless).
 *
 * Отображает:
 * 1. Верхнюю панель ([AccountDetailTopBar]) с названием счёта и кнопками редактирования/удаления;
 * 2. [Карточку баланса][com.example.financetracker.core.uikit.components.account.AccountDetailBalanceCard]
 *    со сводкой доходов и расходов и переключателем счёта по умолчанию или отметкой о корзине.
 * 3. Панель быстрых действий ([AccountQuickActionsRow]);
 * 4. Сгруппированную по дням ленту операций счёта с постраничной дозагрузкой;
 * 5. Шторку редактирования ([EditAccountBottomSheet]) и диалог подтверждения удаления
 *    ([DeleteAccountConfirmDialog]).
 *
 * @param uiState Состояние экрана с данными счёта, балансами и историями операций.
 * @param onBack Возврат на предыдущий экран.
 * @param onSave Сохранение обновлённых параметров счёта.
 * @param modifier Модификатор корневого контейнера экрана.
 * @param onDelete Перемещение счёта в корзину с флагом удаления связанных операций.
 * @param onToggleDefaultAccount Переключение статуса счёта по умолчанию.
 * @param onActionClick Вызывается при нажатии на быстрые действия («Расход», «Доход», «Перевод»).
 * @param onTransactionClick Вызывается при нажатии на строку операции в ленте.
 * @param onLoadMore Запрос следующей страницы истории операций.
 * @param onClearError Сброс ошибки после её показа в Snackbar.
 * @param isBalanceHidden Признак скрытия финансовых сумм.
 * @param onToggleBalanceVisibility Вызывается при клике на иконку «глаза».
 */
@Composable
fun AccountDetailScreenContent(
    uiState: AccountDetailUiState,
    onBack: () -> Unit,
    onSave: (Account) -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (Boolean) -> Unit = {},
    onToggleDefaultAccount: (Boolean) -> Unit = {},
    onActionClick: (TransactionType) -> Unit = {},
    onTransactionClick: (Transaction) -> Unit = {},
    onLoadMore: () -> Unit = {},
    onClearError: () -> Unit = {},
    isBalanceHidden: Boolean = false,
    onToggleBalanceVisibility: () -> Unit = {}
) {
    val account = uiState.account ?: return
    
    var isEditing by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val collapseFraction = rememberTopBarCollapseFraction(listState)
    val bottomFadeAlpha = rememberBottomEdgeFadeAlpha(listState)
    val layoutDirection = LocalLayoutDirection.current

    /** Хост для показа всплывающих уведомлений об ошибках и подтверждениях */
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val accountUpdatedMessage = stringResource(R.string.account_updated)
    val errorText = uiState.error?.let { stringResource(it.toMessage()) }

    LaunchedEffect(uiState.error) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(
                message = errorText,
                duration = SnackbarDuration.Short
            )
            onClearError()
        }
    }

    val canLoadMore by rememberUpdatedState(
        uiState.hasMoreTransactions &&
        !uiState.isLoadingMore &&
        !uiState.isLoading &&
        uiState.groupedDays.isNotEmpty()
    )

    val prefetchDistancePx = with(LocalDensity.current) { TransactionHistoryPrefetchDistance.roundToPx() }
    LaunchedEffect(listState, account.id, prefetchDistancePx) {
        snapshotFlow {
            canLoadMore && listState.layoutInfo.isNearTransactionHistoryEnd(prefetchDistancePx)
        }.collect { ready ->
            if (ready) onLoadMore()
        }
    }

    val accountsMap = remember(uiState.allAccounts) { uiState.allAccounts.associateBy { it.id } }
    val categoriesMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }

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
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = CompactTopBarHeight + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + ContentBottomClearance
                )
            ) {
                // Карточка баланса и месячной сводки
                item(key = "balance_card", contentType = "balance_card") {
                    AccountBalanceSection(
                        account = account,
                        monthName = uiState.currentMonthName,
                        monthlySummary = uiState.monthlySummary,
                        onToggleDefault = {
                            onToggleDefaultAccount(!account.isDefault)
                        },
                        isBalanceHidden = isBalanceHidden,
                        onToggleBalanceVisibility = onToggleBalanceVisibility
                    )
                }

                // Кнопки быстрых действий или баннер архивного счёта
                if (!account.isDeleted) {
                    item(key = "quick_actions", contentType = "quick_actions") {
                        AccountQuickActionsRow(
                            onActionClick = onActionClick,
                            modifier = Modifier
                                .padding(horizontal = AccountDetailHorizontalPadding)
                                .padding(top = 18.dp)
                        )
                    }
                } else {
                    item(key = "deleted_banner", contentType = "deleted_banner") {
                        DeletedAccountBanner(
                            modifier = Modifier
                                .padding(horizontal = AccountDetailHorizontalPadding)
                                .padding(top = 14.dp)
                        )
                    }
                }

                // Заголовок ленты операций
                item(key = "transactions_header", contentType = "transactions_header") {
                    Text(
                        text = "Операции",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(horizontal = AccountDetailHorizontalPadding)
                            .padding(top = 28.dp, bottom = 8.dp)
                    )
                }

                // Первичная загрузка, пустое состояние или список операций по дням
                when {
                    uiState.isLoading -> {
                        item(key = "initial_loader", contentType = "loader") {
                            AccountPaginationLoader()
                        }
                    }

                    uiState.groupedDays.isEmpty() -> {
                        item(key = "empty_transactions", contentType = "empty_state") {
                            AccountTransactionsEmptyState()
                        }
                    }

                    else -> {
                        uiState.groupedDays.forEach { dayGroup ->
                            // Передаем account = null, чтобы оба участника перевода разрешались accountsMap
                            transactionDayItems(
                                dayGroup = dayGroup,
                                categoriesMap = categoriesMap,
                                accountsMap = accountsMap,
                                account = null,
                                itemHorizontalPadding = AccountDetailHorizontalPadding,
                                onTransactionClick = onTransactionClick,
                                trailingMode = TransactionTrailingMode.TIME,
                                isAmountHidden = isBalanceHidden
                            )
                        }
                    }
                }

                // Индикатор дозагрузки следующей страницы внизу списка
                if (uiState.isLoadingMore) {
                    item(key = "pagination_loader", contentType = "loader") {
                        AccountPaginationLoader()
                    }
                }
            }

            BottomEdgeFade(
                alpha = { bottomFadeAlpha.value },
                height = StandardBottomEdgeFadeHeight + innerPadding.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            AccountDetailTopBar(
                accountName = account.name,
                isDeleted = account.isDeleted,
                onBack = onBack,
                onEditClick = { isEditing = true },
                onDeleteClick = { showDeleteDialog = true },
                collapseFraction = { collapseFraction.value },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
    if (isEditing) {
        EditAccountBottomSheet(
            account = uiState.account,
            onDismiss = { isEditing = false },
            onSave = { updated ->
                onSave(updated)
                snackbarScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(accountUpdatedMessage)
                }
            },
        )
    }

    if (showDeleteDialog) {
        DeleteAccountConfirmDialog(
            accountName = account.name,
            onDismiss = { showDeleteDialog = false },
            onConfirm = { deleteTransactions ->
                showDeleteDialog = false
                onDelete(deleteTransactions)
            }
        )
    }
}

// =========================================================================
// PREVIEWS & ТЕСТОВЫЕ ДАННЫЕ
// =========================================================================
private val PreviewActiveAccount = Account(
    id = "1",
    name = "Основная карта",
    balance = Money(125_000_00L),
    currency = "RUB",
    type = AccountType.CARD,
    isDefault = true
)
private val PreviewSavingsAccount = Account(
    id = "2",
    name = "Накопительный",
    balance = Money(50_000_00L),
    currency = "RUB",
    type = AccountType.SAVINGS
)
private val PreviewDeletedAccount = Account(
    id = "3",
    name = "Старая карта",
    balance = Money(4_200_00L),
    currency = "RUB",
    type = AccountType.CARD,
    isDeleted = true,
    deletedAt = 1_760_000_000_000L
)
private val PreviewCategories = listOf(
    Category(
        id = "cat1",
        name = "Продукты",
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_groceries"
    ),
    Category(
        id = "cat2",
        name = "Зарплата",
        type = CategoryType.INCOME,
        iconRes = "ic_category_salary"
    )
)
private val PreviewTransactions = listOf(
    Transaction(
        id = "tx1",
        amount = Money(1_850_00L),
        categoryId = "cat1",
        accountId = "1",
        type = TransactionType.EXPENSE,
        dateTime = System.currentTimeMillis(),
        note = "Супермаркет"
    ),
    Transaction(
        id = "tx2",
        amount = Money(15_000_00L),
        categoryId = "",
        accountId = "2",
        targetAccountId = "1",
        type = TransactionType.TRANSFER,
        dateTime = System.currentTimeMillis() - 3_600_000L,
        note = "Пополнение с накопительного"
    )
)
private val PreviewMonthlySummary = MonthlySummary(
    income = Money(85_000_00L),
    expense = Money(32_400_00L)
)
@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun AccountDetailScreenLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AccountDetailScreenContent(
            uiState = AccountDetailUiState(
                isLoading = false,
                account = PreviewActiveAccount,
                allAccounts = listOf(PreviewActiveAccount, PreviewSavingsAccount),
                categories = PreviewCategories,
                groupedDays = groupTransactionByDay(PreviewTransactions),
                monthlySummary = PreviewMonthlySummary,
                currentMonthName = "ноябрь"
            ),
            onBack = {},
            onSave = {}
        )
    }
}

@Preview(name = "Dark Theme", showBackground = true)
@Composable
private fun AccountDetailScreenDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AccountDetailScreenContent(
            uiState = AccountDetailUiState(
                isLoading = false,
                account = PreviewActiveAccount.copy(isDefault = false),
                allAccounts = listOf(PreviewActiveAccount, PreviewSavingsAccount),
                categories = PreviewCategories,
                groupedDays = groupTransactionByDay(PreviewTransactions),
                monthlySummary = PreviewMonthlySummary,
                currentMonthName = "ноябрь"
            ),
            onBack = {},
            onSave = {}
        )
    }
}

@Preview(name = "Empty State", showBackground = true)
@Composable
private fun AccountDetailScreenEmptyPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AccountDetailScreenContent(
            uiState = AccountDetailUiState(
                isLoading = false,
                account = PreviewActiveAccount,
                allAccounts = listOf(PreviewActiveAccount),
                categories = PreviewCategories,
                groupedDays = emptyList(),
                currentMonthName = "ноябрь"
            ),
            onBack = {},
            onSave = {}
        )
    }
}

@Preview(name = "Deleted Account", showBackground = true)
@Composable
private fun AccountDetailScreenDeletedPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AccountDetailScreenContent(
            uiState = AccountDetailUiState(
                isLoading = false,
                account = PreviewDeletedAccount,
                allAccounts = listOf(PreviewActiveAccount, PreviewDeletedAccount),
                categories = PreviewCategories,
                groupedDays = emptyList()
            ),
            onBack = {},
            onSave = {}
        )
    }
}