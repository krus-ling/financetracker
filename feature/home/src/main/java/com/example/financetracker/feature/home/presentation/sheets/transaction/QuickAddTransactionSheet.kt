package com.example.financetracker.feature.home.presentation.sheets.transaction

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.AccountIcon
import com.example.financetracker.core.uikit.components.account.AccountStyleRegistry
import com.example.financetracker.core.uikit.components.input.AnimatedAmountCalculatorKeyboard
import com.example.financetracker.core.uikit.components.selector.TransactionTypeSelector
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.components.voice.VoiceInputOverlay
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.feature.home.R
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import com.example.financetracker.feature.home.presentation.sheets.transaction.voice.rememberTransactionVoiceInputState

// =========================================================================
// ОСНОВНЫЕ КОМПОНЕНТЫ ЭКРАНА (ENTRY POINTS)
// =========================================================================

/**
 * Модальная шторка быстрого создания новой операции (Расход, Доход или Перевод).
 *
 * Включает:
 * - Панель текстового/голосового быстрого ввода с AI/NLP-разбором ([FastInputSection]) с приоритетом
 *   ручных правок пользователя над автозаполнением.
 * - Селектор типа операции и поле суммы со встроенным калькулятором.
 * - Сетку категорий с постраничной прокруткой
 * ([CategoryGridSection])
 * или выбор счёта списания
 *   («Откуда» для перевода).
 * - Карусель выбора счёта ([AccountSelectorSection]) и строку даты/заметки ([TransactionDateAndNoteRow]).
 *
 * @param categories Список всех категорий пользователя (фильтруется по выбранному типу операции).
 * @param accounts Список доступных активных счетов.
 * @param onDismiss Закрытие шторки.
 * @param onAddNewAccount Переход к созданию нового счёта при нажатии на карточку «+».
 * @param initialType Начальный тип операции при открытии шторки.
 * @param initialLaunchMode Режим нового ввода. Восстановление черновика не запускает диктовку повторно.
 * @param initialAccountId Предвыбранный счёт (например, при открытии с детального экрана счёта).
 * @param onAddClick Колбэк сохранения новой операции с валидированными полями.
 * @param onLearnFromFastInput Обратная связь обучения после сохранения операции, заполненной через быстрый ввод.
 * @param onParseFastInput Асинхронный парсер фразы быстрого ввода (NLP + локальный BERT-эмбеддер).
 * @param recentFastInputPhrases Недавние фразы, доступные в панели быстрого ввода.
 * @param onClearFastInputHistory Очищает список недавних фраз.
 */
@Composable
fun QuickAddTransactionSheet(
    categories: List<Category>,
    accounts: List<Account> = emptyList(),
    onDismiss: () -> Unit,
    onAddNewAccount: (draft: QuickAddTransactionDraft, slot: QuickAddAccountSlot) -> Unit,
    initialType: TransactionType = TransactionType.EXPENSE,
    initialAccountId: String? = null,
    preferredAccountSlot: QuickAddAccountSlot = QuickAddAccountSlot.SOURCE,
    preferredCategoryId: String? = null,
    onAddNewCategory: ((draft: QuickAddTransactionDraft, type: CategoryType) -> Unit)? = null,
    restoredDraft: QuickAddTransactionDraft? = null,
    isBalanceHidden: Boolean = false,
    onAddClick: (
        amount: Money,
        categoryId: String?,
        accountId: String,
        targetAccountId: String?,
        type: TransactionType,
        note: String,
        dateTime: Long,
        onSaved: () -> Unit
    ) -> Unit,
    onLearnFromFastInput: (
        rawText: String,
        categoryId: String?,
        accountId: String?,
        wasCategoryChanged: Boolean,
        wasAccountChanged: Boolean
    ) -> Unit = { _, _, _, _, _ -> },
    onParseFastInput: (suspend (text: String, defaultAccountId: String?) -> ParsedTransactionDraft)? = null,
    recentFastInputPhrases: List<String> = emptyList(),
    onClearFastInputHistory: () -> Unit = {},
    initialLaunchMode: QuickAddDefaultMode = QuickAddDefaultMode.MANUAL,
) {
    QuickAddTransactionContent(
        categories = categories,
        accounts = accounts,
        onDismiss = onDismiss,
        onAddNewAccount = onAddNewAccount,
        initialType = initialType,
        initialLaunchMode = initialLaunchMode,
        initialAccountId = initialAccountId,
        preferredAccountSlot = preferredAccountSlot,
        preferredCategoryId = preferredCategoryId,
        onAddNewCategory = onAddNewCategory,
        restoredDraft = restoredDraft,
        isBalanceHidden = isBalanceHidden,
        onAddClick = onAddClick,
        onLearnFromFastInput = onLearnFromFastInput,
        onParseFastInput = onParseFastInput,
        recentFastInputPhrases = recentFastInputPhrases,
        onClearFastInputHistory = onClearFastInputHistory,
    )
}

/**
 * Собирает форму создания операции и управляет калькулятором по фокусу поля суммы.
 * При открытии панели быстрого ввода калькулятор скрывается.
 */
@Composable
private fun QuickAddTransactionContent(
    categories: List<Category>,
    accounts: List<Account> = emptyList(),
    onDismiss: () -> Unit,
    onAddNewAccount: (draft: QuickAddTransactionDraft, slot: QuickAddAccountSlot) -> Unit,
    initialType: TransactionType = TransactionType.EXPENSE,
    initialAccountId: String? = null,
    preferredAccountSlot: QuickAddAccountSlot = QuickAddAccountSlot.SOURCE,
    preferredCategoryId: String? = null,
    onAddNewCategory: ((draft: QuickAddTransactionDraft, type: CategoryType) -> Unit)? = null,
    restoredDraft: QuickAddTransactionDraft? = null,
    isBalanceHidden: Boolean = false,
    onAddClick: (
        amount: Money,
        categoryId: String?,
        accountId: String,
        targetAccountId: String?,
        type: TransactionType,
        note: String,
        dateTime: Long,
        onSaved: () -> Unit
    ) -> Unit,
    onLearnFromFastInput: (
        rawText: String,
        categoryId: String?,
        accountId: String?,
        wasCategoryChanged: Boolean,
        wasAccountChanged: Boolean
    ) -> Unit = { _, _, _, _, _ -> },
    onParseFastInput: (suspend (text: String, defaultAccountId: String?) -> ParsedTransactionDraft)? = null,
    recentFastInputPhrases: List<String> = emptyList(),
    onClearFastInputHistory: () -> Unit = {},
    initialAmountText: String = "",
    initialNote: String = "",
    initialSubmitted: Boolean = false,
    initialLaunchMode: QuickAddDefaultMode = QuickAddDefaultMode.MANUAL,
    initialSelectedCategoryId: String? = null,
) {

    val visibleCategories = remember(categories) {
        categories.filter { !it.isHidden }
    }

    val state = rememberQuickAddTransactionState(
        categories = visibleCategories,
        accounts = accounts,
        initialType = initialType,
        initialAccountId = initialAccountId,
        preferredAccountSlot = preferredAccountSlot,
        preferredCategoryId = preferredCategoryId,
        restoredDraft = restoredDraft,
        initialAmountText = initialAmountText,
        initialNote = initialNote,
        initialSubmitted = initialSubmitted,
        initialFastInputExpanded = initialLaunchMode != QuickAddDefaultMode.MANUAL,
        initialSelectedCategoryId = initialSelectedCategoryId,
        onAddClick = onAddClick,
        onLearnFromFastInput = onLearnFromFastInput
    )

    val selectedAccount = remember(accounts, state.selectedAccountId) {
        accounts.find { it.id == state.selectedAccountId }
    }

    val voiceState = rememberTransactionVoiceInputState(
        categories = visibleCategories,
        accounts = accounts,
        defaultAccountId = state.effectiveDefaultAccountId,
        onParseFastInput = onParseFastInput,
        onFinalResult = { spokenText -> state.fastInputText = spokenText }
    )

    val fastInputFocusRequester = remember { FocusRequester() }
    var sheetOpened by remember { mutableStateOf(false) }
    // Черновик содержит состояние панели. При повороте сохраняем факт обработки запуска.
    var pendingLaunch by rememberSaveable {
        mutableStateOf(initialLaunchMode.takeIf { restoredDraft == null && it != QuickAddDefaultMode.MANUAL })
    }

    val chipAlphaState = animateFloatAsState(
        targetValue = if (state.isFastInputExpanded) 0f else 1f,
        label = "fastInputChipAlpha"
    )

    var isCalculatorVisible by remember { mutableStateOf(false) }
    val showCalculator = isCalculatorVisible && !state.isFastInputExpanded && !voiceState.isActive

    AppFormBottomSheet(
        title = "Новая операция",
        hasUnsavedChanges = state.hasUnsavedChanges,
        fillMaxHeight = true,
        titleTrailingContent = {
            val focusManager = LocalFocusManager.current
            // Гасим прозрачностью без удаления из Row, чтобы высота строки заголовка не прыгала
            FastInputTriggerChip(
                onClick = {
                    focusManager.clearFocus()
                    state.isFastInputExpanded = true
                },
                enabled = !state.isFastInputExpanded,
                modifier = Modifier
                    .graphicsLayer { alpha = chipAlphaState.value }
                    .then(
                        if (state.isFastInputExpanded) {
                            Modifier.clearAndSetSemantics {}
                        } else {
                            Modifier
                        }
                    )
            )
        },
        primaryButtonText = "Добавить",
        cancelButtonText = "Назад",
        onPrimaryClick = { state.submit() },
        onDismiss = onDismiss,
        onSheetOpened = {
            sheetOpened = true
            if (!state.isFastInputExpanded) {
                state.amountFocusRequester.requestFocus()
            }
        },
        bottomKeyboardContent = { clearFocus ->
            AnimatedAmountCalculatorKeyboard(
                visible = showCalculator,
                expression = state.amountText,
                onExpressionChange = { state.amountText = it },
                onDone = clearFocus,
            )
        },
        overlayContent = {
            VoiceInputOverlay(
                state = voiceState.uiState,
                onCancel = voiceState::cancel,
                onStop = voiceState::stop,
                onOpenSettings = voiceState::openSettings,
            )
        },
        isOverlayActive = voiceState.isActive,
        isBottomKeyboardVisible = showCalculator,
    ) { clearFocus ->

        LaunchedEffect(sheetOpened) {
            if (!sheetOpened) return@LaunchedEffect
            val mode = pendingLaunch ?: return@LaunchedEffect
            pendingLaunch = null
            if (!state.isFastInputExpanded || voiceState.isActive) return@LaunchedEffect
            when (mode) {
                QuickAddDefaultMode.FAST_TEXT -> fastInputFocusRequester.requestFocus()
                QuickAddDefaultMode.VOICE -> voiceState.start(clearFocus)
                QuickAddDefaultMode.MANUAL -> Unit
            }
        }

        // последний активный BackHandler перехватывает событие первым
        BackHandler(enabled = state.isFastInputExpanded) {
            clearFocus()
            state.isFastInputExpanded = false
        }

        BackHandler(enabled = voiceState.isActive) {
            voiceState.cancel()
        }

        // 1. Быстрый ввод и селектор типа в одном контейнере
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            TransactionTypeSelector(
                selectedType = state.selectedType,
                onTypeSelected = { state.selectedType = it }
            )

            FastInputSection(
                isExpanded = state.isFastInputExpanded,
                onExpandedChange = { expanded ->
                    if (!expanded) voiceState.cancel()
                    state.isFastInputExpanded = expanded
                },
                inputText = state.fastInputText,
                onInputTextChange = { state.fastInputText = it },
                onVoiceClick = { voiceState.start(clearFocus) },
                categories = visibleCategories,
                defaultAccountId = state.effectiveDefaultAccountId,
                onDraftParsed = state::applyFastInputDraft,
                topSpacing = 12.dp,
                inputFocusRequester = fastInputFocusRequester,
                onParseFastInput = onParseFastInput,
                recentPhrases = recentFastInputPhrases,
                onClearHistory = onClearFastInputHistory,
            )
        }

        // 2. Поле ввода суммы и компактная плашка выбранного счёта при открытом калькуляторе
        Column(modifier = Modifier.fillMaxWidth()) {
            TransactionAmountField(
                amountText = state.amountText,
                isAmountError = state.amountError,
                focusRequester = state.amountFocusRequester,
                onAmountChange = { state.amountText = it },
                onDone = clearFocus,
                enableCalculator = true,
                onCalculatorFocusChanged = { focused ->
                    isCalculatorVisible = focused
                    if (focused) {
                        voiceState.cancel()
                        state.isFastInputExpanded = false
                    }
                },
            )

            AnimatedVisibility(
                visible = showCalculator &&
                    state.selectedType != TransactionType.TRANSFER &&
                    selectedAccount != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                selectedAccount?.let { account ->
                    SelectedAccountSummaryChip(
                        account = account,
                        isBalanceHidden = isBalanceHidden,
                        onClick = clearFocus,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        // 3. Сетка категорий (Расход/Доход) или счёт списания («Откуда»)
        TransactionCategoryOrSourceSection(
            selectedType = state.selectedType,
            categories = state.filteredCategories,
            selectedCategoryId = state.selectedCategoryId,
            accounts = accounts,
            selectedSourceAccountId = state.selectedAccountId,
            cardWidth = state.halfWidth,
            accountListState = state.accountListState,
            isBalanceHidden = isBalanceHidden,
            onCategoryClick = state::selectCategory,
            onSourceAccountSelected = state::selectSourceAccount,
            onAddNewAccount = { onAddNewAccount(state.toDraft(), QuickAddAccountSlot.SOURCE) },
            onAddNewCategory = onAddNewCategory?.let { callback ->
                {
                    val type = if (state.selectedType == TransactionType.INCOME) {
                        CategoryType.INCOME
                    } else {
                        CategoryType.EXPENSE
                    }
                    callback(state.toDraft(), type)
                }
            },
        )

        // 4. Основной счёт (Расход/Доход) или счёт зачисления «Куда» (Перевод)
        if (state.isTransferMissingSecondAccount) {
            TransferMissingAccountCard(
                hasOneAccount = accounts.size == 1,
                isErrorHighlighted = state.submitted,
                onCreateAccount = { onAddNewAccount(state.toDraft(), QuickAddAccountSlot.TARGET) },
            )
        } else {
            AccountSelectorSection(
                title = if (state.selectedType == TransactionType.TRANSFER) "Куда" else "Счёт",
                accounts = if (state.selectedType == TransactionType.TRANSFER) state.targetAccounts else accounts,
                selectedAccountId = if (state.selectedType == TransactionType.TRANSFER) {
                    state.selectedTargetAccountId
                } else {
                    state.selectedAccountId
                },
                cardWidth = state.halfWidth,
                isBalanceHidden = isBalanceHidden,
                onAccountSelected = { id ->
                    if (state.selectedType == TransactionType.TRANSFER) {
                        state.selectTargetAccount(id)
                    } else {
                        state.selectSourceAccount(id)
                    }
                },
                onAddNewAccount = {
                    val slot = if (state.selectedType == TransactionType.TRANSFER) {
                        QuickAddAccountSlot.TARGET
                    } else {
                        QuickAddAccountSlot.SOURCE
                    }
                    onAddNewAccount(state.toDraft(), slot)
                },
                lazyListState = if (state.selectedType == TransactionType.TRANSFER) {
                    state.targetAccountListState
                } else {
                    state.accountListState
                },
                errorMessage = state.accountErrorMessage,
            )
        }

        // 5. Дата и заметка
        TransactionDateAndNoteRow(
            selectedDateTime = state.selectedDateTime,
            note = state.note,
            dateWidth = state.halfWidth,
            onDateClick = { state.showDatePicker = true },
            onNoteChange = { if (it.length <= TransactionMaxNoteLength) state.note = it },
            onDone = clearFocus
        )
    }

    if (state.showDatePicker) {
        TransactionDatePickerDialog(
            currentDateTime = state.selectedDateTime,
            onDateSelected = state::selectDateFromPicker,
            onDismiss = { state.showDatePicker = false }
        )
    }
}

/** Компактная кликабельная плашка выбранного счёта под суммой при открытом калькуляторе. */
@Composable
private fun SelectedAccountSummaryChip(
    account: Account,
    isBalanceHidden: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accountStyle = remember(account.iconRes, account.type) {
        AccountStyleRegistry.getStyle(account.iconRes, account.type)
    }
    val formattedBalance = remember(account.balance) {
        AmountFormatter.format(account.balance)
    }
    val contentDesc = stringResource(R.string.quick_add_selected_account_cd, account.name)

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = contentDesc },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AccountIcon(style = accountStyle, size = 20.dp)
            Text(
                text = account.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (isBalanceHidden) {
                    stringResource(R.string.amount_hidden_placeholder)
                } else {
                    "$formattedBalance ₽"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

// =========================================================================
// PREVIEWS & ТЕСТОВЫЕ ДАННЫЕ
// =========================================================================

private val previewAccounts = listOf(
    Account(id = "1", name = "Основная карта", balance = Money(86_700_00L), isDefault = true),
    Account(id = "2", name = "Наличные", balance = Money(12_500_00L)),
    Account(id = "3", name = "Накопления", balance = Money(250_000_00L))
)
private val previewCategories = listOf(
    Category(id = "cat1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries"),
    Category(id = "cat2", name = "Кафе", type = CategoryType.EXPENSE, iconRes = "ic_category_cafe"),
    Category(id = "cat3", name = "Транспорт", type = CategoryType.EXPENSE, iconRes = "ic_category_transport"),
    Category(id = "cat4", name = "Одежда", type = CategoryType.EXPENSE, iconRes = "ic_category_clothing"),
    Category(id = "cat5", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary"),
    Category(id = "cat6", name = "Фриланс", type = CategoryType.INCOME, iconRes = "ic_category_freelance"),
    Category(id = "cat7", name = "Здоровье", type = CategoryType.EXPENSE, iconRes = "ic_category_health")
)

/** Форма расхода в светлой теме. */
@Preview(name = "1. Расход - Светлая", showBackground = true)
@Composable
private fun QuickAddExpenseLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = previewAccounts,
            initialType = TransactionType.EXPENSE,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Форма расхода в тёмной теме. */
@Preview(name = "2. Расход - Тёмная", showBackground = true)
@Composable
private fun QuickAddExpenseDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = previewAccounts,
            initialType = TransactionType.EXPENSE,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Форма дохода с заполненной суммой и выбранной категорией. */
@Preview(name = "3. Доход - Заполнен", showBackground = true)
@Composable
private fun QuickAddIncomeLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = previewAccounts,
            initialType = TransactionType.INCOME,
            initialAmountText = "50000",
            initialSelectedCategoryId = "cat5",
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Форма перевода с полями выбора счёта списания и счёта зачисления. */
@Preview(name = "4. Перевод - Светлая", showBackground = true)
@Composable
private fun QuickAddTransferLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = previewAccounts,
            initialType = TransactionType.TRANSFER,
            initialAmountText = "15000",
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Раскрытая панель быстрого ввода над заполненной формой. */
@Preview(name = "5. Быстрый ввод - Светлая", showBackground = true)
@Composable
private fun QuickAddFastInputExpandedPreview() {
    FinancetrackerTheme(darkTheme = false) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = previewAccounts,
            initialType = TransactionType.EXPENSE,
            initialAmountText = "450",
            initialNote = "Капучино",
            initialLaunchMode = QuickAddDefaultMode.FAST_TEXT,
            initialSelectedCategoryId = "cat2",
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Ошибки при пустой сумме и отсутствии счетов. */
@Preview(name = "6. Ошибки: сумма и нет счетов", showBackground = true)
@Composable
private fun QuickAddErrorsNoAccountsPreview() {
    FinancetrackerTheme(darkTheme = false) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = emptyList(),
            initialType = TransactionType.EXPENSE,
            initialAmountText = "",
            initialSubmitted = true,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Ошибка перевода, когда доступен один счёт. */
@Preview(name = "7. Ошибка: перевод с 1 счётом", showBackground = true)
@Composable
private fun QuickAddTransferSingleAccountErrorPreview() {
    FinancetrackerTheme(darkTheme = false) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = listOf(previewAccounts.first()),
            initialType = TransactionType.TRANSFER,
            initialAmountText = "1000",
            initialSubmitted = true,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Сетка категорий с несколькими страницами. */
@Preview(name = "8. Много категорий (2 стр.)", showBackground = true)
@Composable
private fun QuickAddMultiPageCategoriesPreview() {
    val manyCategories = previewCategories + listOf(
        Category(id = "cat8", name = "Дом", type = CategoryType.EXPENSE, iconRes = "ic_category_home"),
        Category(id = "cat9", name = "Питомцы", type = CategoryType.EXPENSE, iconRes = "ic_category_pets"),
        Category(id = "cat10", name = "Развлечения", type = CategoryType.EXPENSE, iconRes = "ic_category_entertainment"),
        Category(id = "cat11", name = "Связь", type = CategoryType.EXPENSE, iconRes = "ic_category_phone"),
        Category(id = "cat12", name = "Подарки", type = CategoryType.EXPENSE, iconRes = "ic_category_gift")
    )
    FinancetrackerTheme(darkTheme = false) {
        QuickAddTransactionContent(
            categories = manyCategories,
            accounts = previewAccounts,
            initialType = TransactionType.EXPENSE,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Раскрытый быстрый ввод с ошибками формы в тёмной теме. */
@Preview(name = "9. Быстрый ввод и ошибки - Тёмная", showBackground = true)
@Composable
private fun QuickAddFastInputErrorsDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = emptyList(),
            initialType = TransactionType.EXPENSE,
            initialAmountText = "0",
            initialSubmitted = true,
            initialLaunchMode = QuickAddDefaultMode.FAST_TEXT,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Ранняя подсказка при выборе перевода с одним счётом (до нажатия «Добавить»). */
@Preview(name = "10. Перевод с 1 счётом (до submit)", showBackground = true)
@Composable
private fun QuickAddTransferSingleAccountPromptPreview() {
    FinancetrackerTheme(darkTheme = false) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = listOf(previewAccounts.first()),
            initialType = TransactionType.TRANSFER,
            initialAmountText = "500",
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}

/** Скрытые балансы счетов в форме перевода. */
@Preview(name = "11. Скрытые балансы - Тёмная", showBackground = true)
@Composable
private fun QuickAddHiddenBalancesDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = previewAccounts,
            initialType = TransactionType.TRANSFER,
            initialAmountText = "15000",
            isBalanceHidden = true,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _, _ -> },
            onAddNewAccount = { _, _ -> }
        )
    }
}