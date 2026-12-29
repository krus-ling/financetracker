package com.example.financetracker.feature.home.presentation.sheets.transaction

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.input.AnimatedAmountCalculatorKeyboard
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.components.selector.TransactionTypeSelector
import com.example.financetracker.core.uikit.components.state.DeletedEntityChip
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.core.uikit.util.evaluateToMoneyOrNull
import com.example.financetracker.core.uikit.util.rememberHalfWidth

/**
 * Модальная шторка редактирования существующей финансовой операции (Расход, Доход или Перевод).
 *
 * Позволяет изменить тип, сумму, категорию, счёт (или маршрут перевода), дату и заметку,
 * сбросить несохранённые правки или переместить операцию в корзину с пересчётом балансов.
 * Кнопка «Сохранить» активна только при валидных полях и наличии изменений относительно исходной операции.
 *
 * @param transaction Исходная модель редактируемой операции.
 * @param categories Список доступных категорий пользователя.
 * @param accounts Список активных счетов пользователя.
 * @param onDismiss Закрытие шторки без сохранения.
 * @param onSave Сохранение обновлённой модели операции.
 * @param onDelete Перемещение операции в корзину (soft-delete).
 * @param isBalanceHidden Скрывать ли остатки на карточках счетов внутри формы.
 */
@Composable
fun EditTransactionSheet(
    transaction: Transaction,
    categories: List<Category>,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: (transactionId: String) -> Unit,
    isBalanceHidden: Boolean = false,
) {
    EditTransactionContent(
        transaction = transaction,
        categories = categories,
        accounts = accounts,
        onDismiss = onDismiss,
        onSave = onSave,
        onDelete = onDelete,
        isBalanceHidden = isBalanceHidden,
    )
}

/**
 * Хранит черновик редактируемой операции и управляет фокусом калькулятора.
 * Сохраняет сумму, вычисленную из текущего выражения.
 */
@Composable
private fun EditTransactionContent(
    transaction: Transaction,
    categories: List<Category>,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: (transactionId: String) -> Unit,
    isBalanceHidden: Boolean = false,
) {
    val initialAmountText = remember(transaction.id) {
        AmountFormatter.formatForInput(transaction.amount)
    }
    val initialNote = transaction.note.orEmpty()
    val availableCategories = remember(categories, transaction.categoryId) {
        categories.filter { !it.isHidden || it.id == transaction.categoryId }
    }
    val initialExpenseCategoryId = remember(transaction.id, availableCategories) {
        if (transaction.type == TransactionType.EXPENSE) {
            transaction.categoryId.ifBlank { null }
        } else {
            availableCategories.firstOrNull { it.type == CategoryType.EXPENSE }?.id
        }
    }
    val initialIncomeCategoryId = remember(transaction.id) {
        if (transaction.type == TransactionType.INCOME) {
            transaction.categoryId.ifBlank { null }
        } else {
            null
        }
    }
    val initialTargetAccountId = remember(transaction.id, accounts) {
        transaction.targetAccountId ?: accounts.firstOrNull { it.id != transaction.accountId }?.id
    }

    // Поля формы
    var selectedType by rememberSaveable(transaction.id) { mutableStateOf(transaction.type) }
    var amountText by rememberSaveable(transaction.id) { mutableStateOf(initialAmountText) }
    var note by rememberSaveable(transaction.id) { mutableStateOf(initialNote) }
    var selectedDateTime by rememberSaveable(transaction.id) { mutableLongStateOf(transaction.dateTime) }
    var selectedAccountId by rememberSaveable(transaction.id) { mutableStateOf(transaction.accountId) }
    var selectedTargetAccountId by rememberSaveable(transaction.id) { mutableStateOf(initialTargetAccountId) }
    var selectedExpenseCategoryId by rememberSaveable(transaction.id) { mutableStateOf(initialExpenseCategoryId) }
    var selectedIncomeCategoryId by rememberSaveable(transaction.id) { mutableStateOf(initialIncomeCategoryId) }

    var showDatePicker by remember { mutableStateOf(false) }
    var isCalculatorVisible by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val amountFocusRequester = remember { FocusRequester() }
    val accountListState = rememberLazyListState()
    val targetAccountListState = rememberLazyListState()
    val halfWidth = rememberHalfWidth(
        horizontalPadding = TransactionSheetHorizontalPadding,
        spacing = TransactionAccountCardSpacing
    ).coerceAtMost(220.dp)

    val filteredCategories = remember(selectedType, availableCategories) {
        when (selectedType) {
            TransactionType.EXPENSE -> availableCategories.filter { it.type == CategoryType.EXPENSE }
            TransactionType.INCOME -> availableCategories.filter { it.type == CategoryType.INCOME }
            TransactionType.TRANSFER -> emptyList()
        }
    }
    val targetAccounts = remember(accounts, selectedAccountId) {
        accounts.filter { it.id != selectedAccountId }
    }

    val parsedAmount = remember(amountText) { amountText.evaluateToMoneyOrNull() }
    val isAmountValid = parsedAmount != null && parsedAmount.isPositive

    val effectiveCategoryId = when (selectedType) {
        TransactionType.TRANSFER -> null
        TransactionType.INCOME -> selectedIncomeCategoryId
        TransactionType.EXPENSE -> selectedExpenseCategoryId
    }
    val effectiveTargetAccountId =
        if (selectedType == TransactionType.TRANSFER) selectedTargetAccountId else null

    val deletedCategoryName = remember(transaction.id, transaction.categoryNameSnapshot) {
        transaction.categoryNameSnapshot?.trim()?.takeIf { it.isNotEmpty() }
    }
    val hasDeletedCategorySnapshot = transaction.categoryId.isBlank() &&
            deletedCategoryName != null &&
            selectedType == transaction.type &&
            effectiveCategoryId == null

    val isSourceAccountValid = accounts.any { it.id == selectedAccountId }
    val isTransferValid = selectedType != TransactionType.TRANSFER ||
            (effectiveTargetAccountId != null &&
                    effectiveTargetAccountId != selectedAccountId &&
                    accounts.any { it.id == effectiveTargetAccountId })
    val isCategoryValid = selectedType != TransactionType.EXPENSE ||
            hasDeletedCategorySnapshot ||
            (effectiveCategoryId != null && filteredCategories.any { it.id == effectiveCategoryId })

    val isTransferMissingSecondAccount = selectedType == TransactionType.TRANSFER && accounts.size < 2

    val accountErrorMessage = when {
        !isSourceAccountValid -> "Исходный счёт удалён — выберите другой"
        isTransferMissingSecondAccount -> null
        selectedType == TransactionType.TRANSFER && !isTransferValid ->
            "Выберите счёт зачисления"
        else -> null
    }

    val hasDataChanges = selectedType != transaction.type ||
            (isAmountValid && parsedAmount != transaction.amount) ||
            (effectiveCategoryId ?: "") != transaction.categoryId ||
            selectedAccountId != transaction.accountId ||
            effectiveTargetAccountId != transaction.targetAccountId ||
            note.trim() != initialNote.trim() ||
            selectedDateTime != transaction.dateTime

    val hasUnsavedChanges = hasDataChanges ||
            amountText != initialAmountText ||
            note != initialNote

    val canSave = isAmountValid &&
            isSourceAccountValid &&
            isCategoryValid &&
            isTransferValid &&
            hasDataChanges &&
            !isSubmitting

    val resetToInitial: () -> Unit = {
        selectedType = transaction.type
        amountText = initialAmountText
        note = initialNote
        selectedDateTime = transaction.dateTime
        selectedAccountId = transaction.accountId
        selectedTargetAccountId = initialTargetAccountId
        selectedExpenseCategoryId = initialExpenseCategoryId
        selectedIncomeCategoryId = initialIncomeCategoryId
    }

    AppFormBottomSheet(
        title = "Редактирование",
        hasUnsavedChanges = hasUnsavedChanges,
        fillMaxHeight = true,
        titleTrailingContent = {
            EditTransactionHeaderActions(
                canReset = hasUnsavedChanges,
                onReset = resetToInitial,
                onDeleteClick = { showDeleteDialog = true }
            )
        },
        primaryButtonText = "Сохранить",
        isPrimaryEnabled = canSave,
        onPrimaryClick = {
            if (!canSave) {
                false
            } else {
                isSubmitting = true
                onSave(
                    transaction.copy(
                        amount = parsedAmount,
                        type = selectedType,
                        categoryId = effectiveCategoryId ?: "",
                        accountId = selectedAccountId,
                        targetAccountId = effectiveTargetAccountId,
                        note = note.trim(),
                        dateTime = selectedDateTime,
                        categoryNameSnapshot = if (hasDeletedCategorySnapshot) {
                            transaction.categoryNameSnapshot
                        } else {
                            null
                        },
                        categoryIconResSnapshot = if (hasDeletedCategorySnapshot) {
                            transaction.categoryIconResSnapshot
                        } else {
                            null
                        },
                    )
                )
                true
            }
        },
        bottomKeyboardContent = { clearFocus ->
            AnimatedAmountCalculatorKeyboard(
                visible = isCalculatorVisible,
                expression = amountText,
                onExpressionChange = { amountText = it },
                onDone = clearFocus,
            )
        },
        isBottomKeyboardVisible = isCalculatorVisible,
        onDismiss = onDismiss
    ) { clearFocus ->
        // 1. Селектор типа операции
        TransactionTypeSelector(
            selectedType = selectedType,
            onTypeSelected = { newType ->
                selectedType = newType
                if (newType == TransactionType.TRANSFER &&
                    (selectedTargetAccountId == null || selectedTargetAccountId == selectedAccountId)
                ) {
                    selectedTargetAccountId = accounts.firstOrNull { it.id != selectedAccountId }?.id
                }
            }
        )

        // 2. Поле суммы
        TransactionAmountField(
            amountText = amountText,
            isAmountError = !isAmountValid,
            focusRequester = amountFocusRequester,
            onAmountChange = { amountText = it },
            onDone = clearFocus,
            enableCalculator = true,
            onCalculatorFocusChanged = { isCalculatorVisible = it },
        )

        // 3. Статус удалённой категории (если снимок сохранён и новая категория ещё не выбрана)
        if (hasDeletedCategorySnapshot) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Удалённая категория:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DeletedEntityChip(
                        text = deletedCategoryName,
                        textStyle = MaterialTheme.typography.labelMedium,
                        contentDescription = "Удалённая категория, $deletedCategoryName",
                    )
                }
                Text(
                    text = "Можно сохранить без изменений или выбрать новую категорию ниже.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 4. Сетка категорий (Расход/Доход) или счёт «Откуда» (Перевод)
        TransactionCategoryOrSourceSection(
            selectedType = selectedType,
            categories = filteredCategories,
            selectedCategoryId = effectiveCategoryId,
            accounts = accounts,
            selectedSourceAccountId = selectedAccountId,
            cardWidth = halfWidth,
            accountListState = accountListState,
            isBalanceHidden = isBalanceHidden,
            onCategoryClick = { categoryId ->
                if (selectedType == TransactionType.INCOME) {
                    selectedIncomeCategoryId = categoryId
                } else {
                    selectedExpenseCategoryId = categoryId
                }
            },
            onSourceAccountSelected = { id ->
                selectedAccountId = id
                if (selectedTargetAccountId == id) {
                    selectedTargetAccountId = accounts.firstOrNull { it.id != id }?.id
                }
            },
            onAddNewAccount = {}
        )

        // 4. Основной счёт (Расход/Доход) или счёт зачисления «Куда» (Перевод)
        if (isTransferMissingSecondAccount) {
            TransferMissingAccountCard(
                hasOneAccount = accounts.size == 1,
                isErrorHighlighted = true,
                onCreateAccount = null,
            )
        } else {
            AccountSelectorSection(
                title = if (selectedType == TransactionType.TRANSFER) "Куда" else "Счёт",
                accounts = if (selectedType == TransactionType.TRANSFER) targetAccounts else accounts,
                selectedAccountId = if (selectedType == TransactionType.TRANSFER) {
                    selectedTargetAccountId
                } else {
                    selectedAccountId
                },
                cardWidth = halfWidth,
                isBalanceHidden = isBalanceHidden,
                onAccountSelected = { id ->
                    if (selectedType == TransactionType.TRANSFER) {
                        selectedTargetAccountId = id
                    } else {
                        selectedAccountId = id
                        if (selectedTargetAccountId == id) {
                            selectedTargetAccountId = accounts.firstOrNull { it.id != id }?.id
                        }
                    }
                },
                onAddNewAccount = {},
                lazyListState = if (selectedType == TransactionType.TRANSFER) {
                    targetAccountListState
                } else {
                    accountListState
                },
                showAddAccountButton = false,
                errorMessage = accountErrorMessage
            )
        }

        // 5. Дата и заметка
        TransactionDateAndNoteRow(
            selectedDateTime = selectedDateTime,
            note = note,
            dateWidth = halfWidth,
            onDateClick = { showDatePicker = true },
            onNoteChange = { if (it.length <= TransactionMaxNoteLength) note = it },
            onDone = clearFocus
        )
    }

    if (showDatePicker) {
        TransactionDatePickerDialog(
            currentDateTime = selectedDateTime,
            onDateSelected = { selectedDateTime = it },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showDeleteDialog) {
        DeleteTransactionConfirmDialog(
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                onDelete(transaction.id)
                onDismiss()
            }
        )
    }
}

/** Показывает действия сброса изменений и удаления в заголовке шторки. */
@Composable
private fun EditTransactionHeaderActions(
    canReset: Boolean,
    onReset: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    Row(
        modifier = Modifier.heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AnimatedVisibility(
            visible = canReset,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            TextButton(
                onClick = {
                    focusManager.clearFocus(force = true)
                    onReset()
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    painter = painterResource(AppIcons.Reset),
                    contentDescription = "Сбросить изменения",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Сбросить",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        IconButton(
            onClick = {
                focusManager.clearFocus(force = true)
                onDeleteClick()
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                painter = painterResource(AppIcons.Delete),
                contentDescription = "Удалить операцию",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Запрашивает подтверждение перед перемещением операции в корзину. */
@Composable
private fun DeleteTransactionConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить операцию?") },
        text = {
            Text("Операция переместится в корзину, а баланс счёта будет пересчитан.")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = "Удалить",
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

// =========================================================================
// PREVIEWS & ТЕСТОВЫЕ ДАННЫЕ
// =========================================================================

private val previewEditAccounts = listOf(
    Account(id = "1", name = "Основная карта", balance = Money(86_700_00L), isDefault = true),
    Account(id = "2", name = "Наличные", balance = Money(12_500_00L)),
    Account(id = "3", name = "Накопления", balance = Money(250_000_00L))
)

private val previewEditCategories = listOf(
    Category(id = "cat1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries"),
    Category(id = "cat2", name = "Кафе", type = CategoryType.EXPENSE, iconRes = "ic_category_cafe"),
    Category(id = "cat3", name = "Транспорт", type = CategoryType.EXPENSE, iconRes = "ic_category_transport"),
    Category(id = "cat4", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary"),
)

private val previewExpenseTransaction = Transaction(
    id = "tx1",
    amount = Money(1_450_50L),
    type = TransactionType.EXPENSE,
    categoryId = "cat1",
    accountId = "1",
    dateTime = 1764000000000L,
    note = "Пятёрочка"
)

private val previewTransferTransaction = Transaction(
    id = "tx2",
    amount = Money(15_000_00L),
    type = TransactionType.TRANSFER,
    categoryId = "",
    accountId = "1",
    targetAccountId = "3",
    dateTime = 1764000000000L,
    note = "Отложил на отпуск"
)

/** Редактирование расхода в светлой теме. */
@Preview(name = "1. Расход - Светлая", showBackground = true)
@Composable
private fun EditTransactionExpenseLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        EditTransactionContent(
            transaction = previewExpenseTransaction,
            categories = previewEditCategories,
            accounts = previewEditAccounts,
            onDismiss = {},
            onSave = {},
            onDelete = {}
        )
    }
}

/** Редактирование перевода в тёмной теме. */
@Preview(name = "2. Перевод - Тёмная", showBackground = true)
@Composable
private fun EditTransactionTransferDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        EditTransactionContent(
            transaction = previewTransferTransaction,
            categories = previewEditCategories,
            accounts = previewEditAccounts,
            onDismiss = {},
            onSave = {},
            onDelete = {}
        )
    }
}

/** Состояние формы при недоступном счёте исходной операции. */
@Preview(name = "3. Исходный счёт удалён - Светлая", showBackground = true)
@Composable
private fun EditTransactionDeletedAccountPreview() {
    FinancetrackerTheme(darkTheme = false) {
        EditTransactionContent(
            transaction = previewExpenseTransaction.copy(accountId = "deleted_acc"),
            categories = previewEditCategories,
            accounts = previewEditAccounts,
            onDismiss = {},
            onSave = {},
            onDelete = {}
        )
    }
}