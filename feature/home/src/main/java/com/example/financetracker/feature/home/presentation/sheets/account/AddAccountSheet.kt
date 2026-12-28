package com.example.financetracker.feature.home.presentation.sheets.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.input.AnimatedAmountCalculatorKeyboard
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.components.sheet.LocalAppFormSheetDismiss
import com.example.financetracker.core.uikit.components.selector.AppSegmentedControl
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.home.R

// =========================================================================
// ОСНОВНЫЕ КОМПОНЕНТЫ ЭКРАНА (ENTRY POINTS)
// =========================================================================

/**
 * Модальная шторка создания нового счёта с проверкой совпадений в корзине.
 * Занимает всю доступную высоту во всех режимах.
 *
 * Поддерживает три режима:
 * 1. **Создание счёта** — ввод названия (до 30 символов), выбор типа, начального баланса и флага
 *    «по умолчанию»;
 * 2. **Счёт найден в корзине** — если в корзине найден удалённый счёт с тем же именем, предлагает
 *    восстановить его (с предпросмотром последних операций) либо безвозвратно заменить новым;
 * 3. **Просмотр операций** — полная история операций удалённого счёта с группировкой по дням.
 *
 * @param onDismiss Закрытие шторки.
 * @param onAddClick Сохранение нового счёта.
 * @param onCheckDeletedAccount Асинхронный поиск удалённого счёта по имени в корзине.
 * @param onRestoreDeletedAccount Восстановление выбранного счёта из корзины по `id`.
 * @param onPurgeDeletedAccount Безвозвратное удаление счёта из корзины при перезаписи тем же именем.
 * @param onGetAccountTransactions Загрузчик операций счёта для предпросмотра и полной истории.
 * @param categories Справочник категорий для отображения строк операций.
 * @param accounts Активные счета (используются для отображения маршрутов переводов в корзине).
 * @param deletedAccounts Список удалённых счетов из состояния экрана.
 */
@Composable
fun AddAccountBottomSheet(
    onDismiss: () -> Unit,
    onAddClick: (name: String, initialBalance: Money, isDefault: Boolean, type: AccountType, iconRes: String?) -> Unit,
    onCheckDeletedAccount: (suspend (String) -> Account?)? = null,
    onRestoreDeletedAccount: ((String) -> Unit)? = null,
    onPurgeDeletedAccount: ((String) -> Unit)? = null,
    onGetAccountTransactions: (suspend (String) -> List<Transaction>)? = null,
    categories: List<Category> = emptyList(),
    accounts: List<Account> = emptyList(),
    deletedAccounts: List<Account> = emptyList(),
    isBalanceHidden: Boolean = false,
) {
    AddAccountBottomSheetContent(
        onDismiss = onDismiss,
        onAddClick = onAddClick,
        onCheckDeletedAccount = onCheckDeletedAccount,
        onRestoreDeletedAccount = onRestoreDeletedAccount,
        onPurgeDeletedAccount = onPurgeDeletedAccount,
        onGetAccountTransactions = onGetAccountTransactions,
        categories = categories,
        accounts = accounts,
        deletedAccounts = deletedAccounts,
        isBalanceHidden = isBalanceHidden,
    )
}

/**
 * Внутренняя презентационная реализация шторки создания счёта (используется и в Preview).
 */
@Composable
private fun AddAccountBottomSheetContent(
    onDismiss: () -> Unit,
    onAddClick: (name: String, initialBalance: Money, isDefault: Boolean, type: AccountType, iconRes: String?) -> Unit,
    onCheckDeletedAccount: (suspend (String) -> Account?)? = null,
    onRestoreDeletedAccount: ((String) -> Unit)? = null,
    onPurgeDeletedAccount: ((String) -> Unit)? = null,
    onGetAccountTransactions: (suspend (String) -> List<Transaction>)? = null,
    categories: List<Category> = emptyList(),
    accounts: List<Account> = emptyList(),
    deletedAccounts: List<Account> = emptyList(),
    initialDeletedAccount: Account? = null,
    initialIsViewingAllTransactions: Boolean = false,
    initialIsRestoreSelected: Boolean = true,
    initialAccountName: String = "",
    initialBalanceText: String = "",
    initialSubmitted: Boolean = false,
    initialDeletedTransactions: List<Transaction> = emptyList(),
    isBalanceHidden: Boolean = false
) {
    val state = rememberAddAccountState(
        categories = categories,
        accounts = accounts,
        deletedAccounts = deletedAccounts,
        initialDeletedAccount = initialDeletedAccount,
        initialIsViewingAllTransactions = initialIsViewingAllTransactions,
        initialIsRestoreSelected = initialIsRestoreSelected,
        initialAccountName = initialAccountName,
        initialBalanceText = initialBalanceText,
        initialSubmitted = initialSubmitted,
        initialDeletedTransactions = initialDeletedTransactions,
        onAddClick = onAddClick,
        onCheckDeletedAccount = onCheckDeletedAccount,
        onRestoreDeletedAccount = onRestoreDeletedAccount,
        onPurgeDeletedAccount = onPurgeDeletedAccount,
        onGetAccountTransactions = onGetAccountTransactions,
    )

    val currentDeleted = state.currentDeleted

    var isCalculatorVisible by remember { mutableStateOf(false) }
    val showCalculator = isCalculatorVisible &&
            !state.isViewingAllTransactions &&
            !(currentDeleted != null && state.isRestoreSelected)

    AppFormBottomSheet(
        title = when {
            state.isViewingAllTransactions && currentDeleted != null -> currentDeleted.name
            currentDeleted != null -> stringResource(R.string.account_sheet_title_found_in_trash)
            else -> stringResource(R.string.account_sheet_title_new)
        },
        hasUnsavedChanges = state.hasUnsavedChanges,
        titleLeadingContent = if (state.isViewingAllTransactions) {
            {
                IconButton(
                    onClick = { state.isViewingAllTransactions = false },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        painter = painterResource(AppIcons.ArrowLeft),
                        contentDescription = stringResource(R.string.account_sheet_back_cd),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else null,
        titleTrailingContent = null,
        containerColor = if (state.isViewingAllTransactions) {
            MaterialTheme.colorScheme.background
        } else {
            MaterialTheme.colorScheme.surface
        },
        primaryButtonText = when {
            state.isViewingAllTransactions -> stringResource(R.string.account_sheet_back_to_account)
            currentDeleted == null -> stringResource(R.string.account_sheet_create)
            state.isRestoreSelected -> stringResource(R.string.account_sheet_primary_restore)
            state.isReplacingDeletedAccount -> stringResource(R.string.account_sheet_primary_replace)
            else -> stringResource(R.string.account_sheet_create)
        },
        cancelButtonText = if (state.isViewingAllTransactions) null else stringResource(R.string.account_sheet_cancel),
        isPrimaryEnabled = !state.isSubmitting && when {
            state.isViewingAllTransactions -> true
            currentDeleted != null && !state.isRestoreSelected -> state.isNameValid && state.isBalanceValid
            else -> true
        },
        onPrimaryClick = state::handlePrimaryClick,
        onDismiss = onDismiss,
        onSheetOpened = {
            if (state.currentDeleted == null) {
                state.nameFocusRequester.requestFocus()
            }
        },
        fillMaxHeight = true,
        isBottomKeyboardVisible = showCalculator,
        bottomKeyboardContent = { clearFocus ->
            AnimatedAmountCalculatorKeyboard(
                visible = showCalculator,
                expression = state.balanceText,
                onExpressionChange = { state.balanceText = it },
                onDone = clearFocus,
                allowNegative = true,
            )
        },
    ) { clearFocus ->
        val dismissSheet = LocalAppFormSheetDismiss.current

        SideEffect {
            state.requestDismiss = dismissSheet
        }

        // Перехватываем «Назад» внутри окна шторки, предотвращая стягивание Predictive Back
        BackHandler(enabled = state.isViewingAllTransactions) {
            state.isViewingAllTransactions = false
        }

        if (state.isViewingAllTransactions && currentDeleted != null) {

            // Полная история операций счёта из корзины
            DeletedAccountTransactionsContent(
                account = currentDeleted,
                transactions = state.deletedTransactions,
                categoriesMap = state.categoriesMap,
                accountsMap = state.accountsMap,
                isBalanceHidden = isBalanceHidden,
            )
        } else {
            // Переключатель режима (только если счёт найден в корзине)
            if (currentDeleted != null) {
                val restoreLabel = stringResource(R.string.account_sheet_mode_restore)
                val createNewLabel = stringResource(R.string.account_sheet_mode_create_new)
                AppSegmentedControl(
                    items = remember { listOf(true, false) },
                    selectedItem = state.isRestoreSelected,
                    onItemSelected = { state.isRestoreSelected = it },
                    label = { if (it) restoreLabel else createNewLabel }
                )
            }

            if (currentDeleted != null && state.isRestoreSelected) {
                // РЕЖИМ 1: Восстановление счета из корзины
                DeletedAccountRestoreSection(
                    account = currentDeleted,
                    transactions = state.deletedTransactions,
                    isLoadingTransactions = state.isLoadingTransactions,
                    categoriesMap = state.categoriesMap,
                    accountsMap = state.accountsMap,
                    onViewAllTransactions = { state.isViewingAllTransactions = true },
                    isBalanceHidden = isBalanceHidden,
                )
            } else {
                // РЕЖИМ 2: Создание нового счёта (или ввод имени заново поверх счёта из корзины)
                NewAccountFormSection(
                    accountName = state.accountName,
                    isNameError = state.nameError,
                    selectedType = state.selectedType,
                    balanceText = state.balanceText,
                    isBalanceError = state.balanceError,
                    isDefault = state.isDefault,
                    selectedIconRes = state.selectedIconRes,
                    onIconResChange = { state.selectedIconRes = it },
                    nameFocusRequester = state.nameFocusRequester,
                    replacingDeletedAccountName = if (currentDeleted != null && state.isReplacingDeletedAccount) {
                        currentDeleted.name
                    } else null,
                    onNameChange = { if (it.length <= MaxAccountNameLength) state.accountName = it },
                    onTypeSelected = { state.selectedType = it },
                    onBalanceChange = { state.balanceText = it },
                    onDefaultChange = { state.isDefault = it },
                    onBalanceCalculatorFocusChanged = { isCalculatorVisible = it },
                    onDone = clearFocus
                )
            }
        }
    }
}

// =========================================================================
// PREVIEWS & ТЕСТОВЫЕ ДАННЫЕ
// =========================================================================

private val previewCategories = listOf(
    Category(id = "cat1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries"),
    Category(id = "cat2", name = "Одежда", type = CategoryType.EXPENSE, iconRes = "ic_category_clothing"),
    Category(id = "cat3", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary")
)

private val previewDeletedAccount = Account(
    id = "del_1",
    name = "наличка",
    balance = Money(4_000_00L),
    type = AccountType.CASH,
    isDeleted = true,
    deletedAt = System.currentTimeMillis() - 86400000L * 3
)

private val previewActiveAccount = Account(
    id = "acc_1",
    name = "Основная карта",
    balance = Money(50_000_00L)
)

private val previewTransactions = listOf(
    Transaction(
        id = "tx1",
        amount = Money(500_00L),
        type = TransactionType.EXPENSE,
        categoryId = "cat2",
        accountId = "del_1",
        dateTime = System.currentTimeMillis(),
        note = "Футболка"
    ),
    Transaction(
        id = "tx2",
        amount = Money(500_00L),
        type = TransactionType.EXPENSE,
        categoryId = "cat1",
        accountId = "del_1",
        dateTime = System.currentTimeMillis() - 86400000L,
        note = "Магазин"
    ),
    Transaction(
        id = "tx3",
        amount = Money(2_000_00L),
        type = TransactionType.TRANSFER,
        categoryId = "",
        accountId = "acc_1",
        targetAccountId = "del_1",
        dateTime = System.currentTimeMillis() - 86400000L * 2,
        note = "Снятие наличных"
    ),
    Transaction(
        id = "tx4",
        amount = Money(390_00L),
        type = TransactionType.EXPENSE,
        categoryId = "cat1",
        accountId = "del_1",
        dateTime = System.currentTimeMillis() - 86400000L * 3,
        note = "Кофейня"
    ),
    Transaction(
        id = "tx5",
        amount = Money(1_200_00L),
        type = TransactionType.EXPENSE,
        categoryId = "cat2",
        accountId = "del_1",
        dateTime = System.currentTimeMillis() - 86400000L * 4,
        note = "Куртка"
    ),
    Transaction(
        id = "tx6",
        amount = Money(700_00L),
        type = TransactionType.EXPENSE,
        categoryId = "cat1",
        accountId = "del_1",
        dateTime = System.currentTimeMillis() - 86400000L * 5,
        note = "Продукты"
    )
)

/** Создание нового счёта в светлой теме. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "1. Новый счёт - Светлая", showBackground = true)
@Composable
private fun AddAccountBottomSheetNewPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> }
        )
    }
}

/** Создание нового счёта в тёмной теме. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "2. Новый счёт - Тёмная", showBackground = true)
@Composable
private fun AddAccountBottomSheetNewDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> }
        )
    }
}

/** Ошибки пустого имени и некорректного баланса. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "3. Ошибки валидации", showBackground = true)
@Composable
private fun AddAccountBottomSheetValidationErrorsPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> },
            initialAccountName = "",
            initialBalanceText = ".",
            initialSubmitted = true
        )
    }
}

/** Предложение восстановить счёт с расходами и переводами. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "4. Найден в корзине: Восстановить (с операциями)", showBackground = true)
@Composable
private fun AddAccountBottomSheetFoundInTrashPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> },
            initialDeletedAccount = previewDeletedAccount,
            initialDeletedTransactions = previewTransactions,
            categories = previewCategories,
            accounts = listOf(previewActiveAccount),
            onGetAccountTransactions = { previewTransactions }
        )
    }
}

/** Предложение восстановить счёт в тёмной теме. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "4б. Найден в корзине: Восстановить — Тёмная", showBackground = true)
@Composable
private fun AddAccountBottomSheetFoundInTrashDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> },
            initialDeletedAccount = previewDeletedAccount,
            initialDeletedTransactions = previewTransactions,
            categories = previewCategories,
            accounts = listOf(previewActiveAccount),
            onGetAccountTransactions = { previewTransactions }
        )
    }
}

/** Предложение восстановить счёт при крупном системном шрифте. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "4в. Найден в корзине: Крупный шрифт", widthDp = 360, fontScale = 1.3f, showBackground = true)
@Composable
private fun AddAccountBottomSheetFoundInTrashLargeFontPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> },
            initialDeletedAccount = previewDeletedAccount,
            initialDeletedTransactions = previewTransactions,
            categories = previewCategories,
            accounts = listOf(previewActiveAccount),
            onGetAccountTransactions = { previewTransactions }
        )
    }
}

/** Предложение восстановить счёт без истории операций. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "5. Найден в корзине: Восстановить (пусто)", showBackground = true)
@Composable
private fun AddAccountBottomSheetFoundInTrashEmptyPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> },
            initialDeletedAccount = previewDeletedAccount,
            initialDeletedTransactions = emptyList(),
            categories = previewCategories,
            accounts = listOf(previewActiveAccount)
        )
    }
}

/** Предупреждение при создании нового счёта с именем удалённого. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "6. Найден в корзине: Перезапись (баннер)", showBackground = true)
@Composable
private fun AddAccountBottomSheetOverwritePreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> },
            initialDeletedAccount = previewDeletedAccount,
            initialIsRestoreSelected = false,
            initialAccountName = "наличка",
            initialBalanceText = "1000",
            accounts = listOf(previewActiveAccount)
        )
    }
}

/** История операций удалённого счёта в светлой теме. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "7. Все операции - Светлая", showBackground = true)
@Composable
private fun AddAccountBottomSheetAllTransactionsPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> },
            initialDeletedAccount = previewDeletedAccount,
            initialIsViewingAllTransactions = true,
            initialDeletedTransactions = previewTransactions,
            categories = previewCategories,
            accounts = listOf(previewActiveAccount),
            onGetAccountTransactions = { previewTransactions }
        )
    }
}

/** История операций удалённого счёта в тёмной теме. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "8. Все операции - Тёмная", showBackground = true)
@Composable
private fun AddAccountBottomSheetAllTransactionsDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> },
            initialDeletedAccount = previewDeletedAccount,
            initialIsViewingAllTransactions = true,
            initialDeletedTransactions = previewTransactions,
            categories = previewCategories,
            accounts = listOf(previewActiveAccount),
            onGetAccountTransactions = { previewTransactions }
        )
    }
}

/** Пустая история операций удалённого счёта. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "9. Все операции - Пусто", showBackground = true)
@Composable
private fun AddAccountBottomSheetAllTransactionsEmptyPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AddAccountBottomSheetContent(
            onDismiss = {},
            onAddClick = { _, _, _, _, _ -> },
            initialDeletedAccount = previewDeletedAccount,
            initialIsViewingAllTransactions = true,
            initialDeletedTransactions = emptyList(),
            categories = previewCategories,
            accounts = listOf(previewActiveAccount)
        )
    }
}