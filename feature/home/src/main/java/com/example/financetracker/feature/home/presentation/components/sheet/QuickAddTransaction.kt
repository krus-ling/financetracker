package com.example.financetracker.feature.home.presentation.components.sheet

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.components.sheet.LocalAppFormSheetDismiss
import com.example.financetracker.core.uikit.components.transaction.TransactionTypeSelector
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.core.uikit.util.rememberHalfWidth
import com.example.financetracker.core.uikit.util.toAmountOrNull
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import com.example.financetracker.feature.home.presentation.components.fastinput.FastInputSection
import com.example.financetracker.feature.home.presentation.components.fastinput.FastInputTriggerChip
import com.example.financetracker.feature.home.presentation.components.transaction.AccountSelectorSection
import com.example.financetracker.feature.home.presentation.components.transaction.TransactionAccountCardSpacing
import com.example.financetracker.feature.home.presentation.components.transaction.TransactionAmountField
import com.example.financetracker.feature.home.presentation.components.transaction.TransactionCategoryOrSourceSection
import com.example.financetracker.feature.home.presentation.components.transaction.TransactionDateAndNoteRow
import com.example.financetracker.feature.home.presentation.components.transaction.TransactionDatePickerDialog
import com.example.financetracker.feature.home.presentation.components.transaction.TransactionMaxNoteLength
import com.example.financetracker.feature.home.presentation.components.transaction.TransactionSheetHorizontalPadding
import com.example.financetracker.feature.home.presentation.components.transaction.resolvePreferredAccountId

// =========================================================================
// 1. ОСНОВНЫЕ КОМПОНЕНТЫ ЭКРАНА (ENTRY POINTS)
// =========================================================================

/**
 * Модальная шторка быстрого создания новой операции (Расход, Доход или Перевод).
 *
 * Включает:
 * - Панель текстового/голосового быстрого ввода с AI/NLP-разбором ([FastInputSection]) с приоритетом
 *   ручных правок пользователя над автозаполнением;
 * - Селектор типа операции и поле суммы с быстрым сохранением через мини-кнопку;
 * - Сетку категорий с постраничной прокруткой ([CategoryGridSection]) или выбор счёта списания
 *   («Откуда» для перевода);
 * - Карусель выбора счёта ([AccountSelectorSection]) и строку даты/заметки ([TransactionDateAndNoteRow]).
 *
 * @param categories Список всех категорий пользователя (фильтруется по выбранному типу операции).
 * @param accounts Список доступных активных счетов.
 * @param onDismiss Закрытие шторки.
 * @param onAddNewAccount Переход к созданию нового счёта при нажатии на карточку «+».
 * @param initialType Начальный тип операции при открытии шторки.
 * @param initialAccountId Предвыбранный счёт (например, при открытии с детального экрана счёта).
 * @param onAddClick Колбэк сохранения новой операции с валидированными полями.
 * @param learnedCategoryKeywords Персональный словарь ключевых слов категорий для быстрого ввода.
 * @param learnedAccountAliases Персональный словарь алиасов счетов для быстрого ввода.
 * @param onLearnFromFastInput Обратная связь обучения после сохранения операции, заполненной через быстрый ввод.
 * @param onParseFastInput Асинхронный парсер фразы быстрого ввода (NLP + локальный BERT-эмбеддер).
 */
@Composable
fun QuickAddTransactionSheet(
    categories: List<Category>,
    accounts: List<Account> = emptyList(),
    onDismiss: () -> Unit,
    onAddNewAccount: () -> Unit,
    initialType: TransactionType = TransactionType.EXPENSE,
    initialAccountId: String? = null,
    onAddClick: (
        amount: Double,
        categoryId: String?,
        accountId: String,
        targetAccountId: String?,
        type: TransactionType,
        note: String,
        dateTime: Long
    ) -> Unit,
    learnedCategoryKeywords: Map<String, String> = emptyMap(),
    learnedAccountAliases: Map<String, String> = emptyMap(),
    onLearnFromFastInput: (
        rawText: String,
        categoryId: String?,
        accountId: String?,
        wasCategoryChanged: Boolean,
        wasAccountChanged: Boolean
    ) -> Unit = { _, _, _, _, _ -> },
    onParseFastInput: (suspend (text: String, defaultAccountId: String?) -> ParsedTransactionDraft)? = null,
) {
    QuickAddTransactionContent(
        categories = categories,
        accounts = accounts,
        onDismiss = onDismiss,
        onAddNewAccount = onAddNewAccount,
        initialType = initialType,
        initialAccountId = initialAccountId,
        onAddClick = onAddClick,
        learnedCategoryKeywords = learnedCategoryKeywords,
        learnedAccountAliases = learnedAccountAliases,
        onLearnFromFastInput = onLearnFromFastInput,
        onParseFastInput = onParseFastInput,
    )
}

@Composable
private fun QuickAddTransactionContent(
    categories: List<Category>,
    accounts: List<Account> = emptyList(),
    onDismiss: () -> Unit,
    onAddNewAccount: () -> Unit,
    initialType: TransactionType = TransactionType.EXPENSE,
    initialAccountId: String? = null,
    onAddClick: (
        amount: Double,
        categoryId: String?,
        accountId: String,
        targetAccountId: String?,
        type: TransactionType,
        note: String,
        dateTime: Long
    ) -> Unit,
    learnedCategoryKeywords: Map<String, String> = emptyMap(),
    learnedAccountAliases: Map<String, String> = emptyMap(),
    onLearnFromFastInput: (
        rawText: String,
        categoryId: String?,
        accountId: String?,
        wasCategoryChanged: Boolean,
        wasAccountChanged: Boolean
    ) -> Unit = { _, _, _, _, _ -> },
    onParseFastInput: (suspend (text: String, defaultAccountId: String?) -> ParsedTransactionDraft)? = null,
    initialAmountText: String = "",
    initialNote: String = "",
    initialSubmitted: Boolean = false,
    initialFastInputExpanded: Boolean = false,
    initialSelectedCategoryId: String? = null,
) {

    val state = rememberQuickAddTransactionState(
        categories = categories,
        accounts = accounts,
        initialType = initialType,
        initialAccountId = initialAccountId,
        initialAmountText = initialAmountText,
        initialNote = initialNote,
        initialSubmitted = initialSubmitted,
        initialFastInputExpanded = initialFastInputExpanded,
        initialSelectedCategoryId = initialSelectedCategoryId,
        onAddClick = onAddClick,
        onLearnFromFastInput = onLearnFromFastInput
    )

    val chipAlpha by animateFloatAsState(
        targetValue = if (state.isFastInputExpanded) 0f else 1f,
        label = "fastInputChipAlpha"
    )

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
                    .alpha(chipAlpha)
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
            if (!state.isFastInputExpanded) {
                state.amountFocusRequester.requestFocus()
            }
        },
    ) { clearFocus ->
        val dismissSheet = LocalAppFormSheetDismiss.current

        // 1. Быстрый ввод и селектор типа в одном контейнере
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            FastInputSection(
                isExpanded = state.isFastInputExpanded,
                onExpandedChange = { state.isFastInputExpanded = it },
                categories = categories,
                accounts = accounts,
                defaultAccountId = state.effectiveDefaultAccountId,
                onDraftParsed = state::applyFastInputDraft,
                bottomSpacing = 12.dp,
                learnedCategoryKeywords = learnedCategoryKeywords,
                learnedAccountAliases = learnedAccountAliases,
                onParseFastInput = onParseFastInput,
            )

            TransactionTypeSelector(
                selectedType = state.selectedType,
                onTypeSelected = { state.selectedType = it }
            )
        }

        // 2. Поле ввода суммы и кнопка быстрого сохранения
        TransactionAmountField(
            amountText = state.amountText,
            isAmountError = state.amountError,
            isAmountValid = state.isAmountValid,
            focusRequester = state.amountFocusRequester,
            onAmountChange = { state.amountText = it },
            onDone = clearFocus,
            onQuickSubmit = {
                if (state.submit()) {
                    clearFocus()
                    dismissSheet()
                }
            }
        )

        // 3. Сетка категорий (Расход/Доход) или счёт списания («Откуда»)
        TransactionCategoryOrSourceSection(
            selectedType = state.selectedType,
            categories = state.filteredCategories,
            selectedCategoryId = state.selectedCategoryId,
            accounts = accounts,
            selectedSourceAccountId = state.selectedAccountId,
            cardWidth = state.halfWidth,
            accountListState = state.accountListState,
            onCategoryClick = state::selectCategory,
            onSourceAccountSelected = state::selectSourceAccount,
            onAddNewAccount = onAddNewAccount
        )

        // 4. Основной счёт (Расход/Доход) или счёт зачисления «Куда» (Перевод)
        AccountSelectorSection(
            title = if (state.selectedType == TransactionType.TRANSFER) "Куда" else "Счёт",
            accounts = if (state.selectedType == TransactionType.TRANSFER) state.targetAccounts else accounts,
            selectedAccountId = if (state.selectedType == TransactionType.TRANSFER) {
                state.selectedTargetAccountId
            } else {
                state.selectedAccountId
            },
            cardWidth = state.halfWidth,
            onAccountSelected = { id ->
                if (state.selectedType == TransactionType.TRANSFER) {
                    state.selectTargetAccount(id)
                } else {
                    state.selectSourceAccount(id)
                }
            },
            onAddNewAccount = onAddNewAccount,
            lazyListState = if (state.selectedType == TransactionType.TRANSFER) {
                state.targetAccountListState
            } else {
                state.accountListState
            },
            errorMessage = state.accountErrorMessage
        )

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

// =========================================================================
// 2. СОСТОЯНИЕ ФОРМЫ (STATE HOLDER)
// =========================================================================

/**
 * Создаёт и синхронизирует состояние формы [QuickAddTransactionSheet].
 */
@Composable
private fun rememberQuickAddTransactionState(
    categories: List<Category>,
    accounts: List<Account>,
    initialType: TransactionType,
    initialAccountId: String?,
    initialAmountText: String = "",
    initialNote: String = "",
    initialSubmitted: Boolean = false,
    initialFastInputExpanded: Boolean = false,
    initialSelectedCategoryId: String? = null,
    onAddClick: (
        amount: Double,
        categoryId: String?,
        accountId: String,
        targetAccountId: String?,
        type: TransactionType,
        note: String,
        dateTime: Long
    ) -> Unit,
    onLearnFromFastInput: (
        rawText: String,
        categoryId: String?,
        accountId: String?,
        wasCategoryChanged: Boolean,
        wasAccountChanged: Boolean
    ) -> Unit
): QuickAddTransactionState {
    val amountFocusRequester = remember { FocusRequester() }
    val accountListState = rememberLazyListState()
    val targetAccountListState = rememberLazyListState()
    val halfWidth = rememberHalfWidth(
        horizontalPadding = TransactionSheetHorizontalPadding,
        spacing = TransactionAccountCardSpacing
    )
    val initialDateTime = remember { System.currentTimeMillis() }
    val fastInputExpandedState = rememberSaveable { mutableStateOf(initialFastInputExpanded) }
    val state = remember {
        QuickAddTransactionState(
            initialType = initialType,
            initialDateTime = initialDateTime,
            initialAccountId = initialAccountId,
            initialAccounts = accounts,
            initialCategories = categories,
            initialAmountText = initialAmountText,
            initialNote = initialNote,
            initialSubmitted = initialSubmitted,
            initialSelectedCategoryId = initialSelectedCategoryId,
            isFastInputExpandedState = fastInputExpandedState,
            amountFocusRequester = amountFocusRequester,
            accountListState = accountListState,
            targetAccountListState = targetAccountListState,
            halfWidth = halfWidth,
            onAddClick = onAddClick,
            onLearnFromFastInput = onLearnFromFastInput
        )
    }
    // Актуализируем ссылки на внешние списки и колбэки без пересоздания state
    state.categories = categories
    state.accounts = accounts
    state.onAddClick = onAddClick
    state.onLearnFromFastInput = onLearnFromFastInput

    // Синхронизация выбранных счетов при обновлении списка из БД или смене счёта списания
    LaunchedEffect(accounts, state.selectedAccountId) {
        state.syncAccounts(preferredAccountId = initialAccountId)
    }

    // Установка категории расхода по умолчанию при первой загрузке справочника
    LaunchedEffect(categories) {
        state.syncCategories()
    }

    return state
}

/**
 * Держатель состояния и бизнес-логики формы быстрого добавления операции.
 */
@Stable
private class QuickAddTransactionState(
    initialType: TransactionType,
    private val initialDateTime: Long,
    initialAccountId: String?,
    initialAccounts: List<Account>,
    initialCategories: List<Category>,
    initialAmountText: String = "",
    initialNote: String = "",
    initialSubmitted: Boolean = false,
    initialSelectedCategoryId: String? = null,
    private val isFastInputExpandedState: MutableState<Boolean>,
    val amountFocusRequester: FocusRequester,
    val accountListState: LazyListState,
    val targetAccountListState: LazyListState,
    val halfWidth: Dp,
    onAddClick: (Double, String?, String, String?, TransactionType, String, Long) -> Unit,
    onLearnFromFastInput: (String, String?, String?, Boolean, Boolean) -> Unit
) {
    /** Внешние данные и колбэки */
    var categories by mutableStateOf(initialCategories)
    var accounts by mutableStateOf(initialAccounts)
    var onAddClick by mutableStateOf(onAddClick)
    var onLearnFromFastInput by mutableStateOf(onLearnFromFastInput)

    /* Поля формы */
    var selectedType by mutableStateOf(initialType)
    var amountText by mutableStateOf(initialAmountText)
    var note by mutableStateOf(initialNote)
    var selectedDateTime by mutableLongStateOf(initialDateTime)
    var selectedAccountId by mutableStateOf(
        resolvePreferredAccountId(initialAccounts, initialAccountId)
    )
    var selectedTargetAccountId by mutableStateOf(
        initialAccounts.firstOrNull { it.id != selectedAccountId }?.id
    )
    var selectedExpenseCategoryId by mutableStateOf(
        initialSelectedCategoryId?.takeIf { id ->
            initialCategories.any { it.id == id && it.type == CategoryType.EXPENSE }
        } ?: initialCategories.firstOrNull { it.type == CategoryType.EXPENSE }?.id
    )
    var selectedIncomeCategoryId by mutableStateOf(
        initialSelectedCategoryId?.takeIf { id ->
            initialCategories.any { it.id == id && it.type == CategoryType.INCOME }
        }
    )

    /** UI-состояния диалога и отправки */
    var showDatePicker by mutableStateOf(false)
    var submitted by mutableStateOf(initialSubmitted)
    private var isSubmitting by mutableStateOf(false)

    /** Состояние быстрого ввода и приоритета ручного выбора */
    var isFastInputExpanded: Boolean
        get() = isFastInputExpandedState.value
        set(value) {
            isFastInputExpandedState.value = value
        }

    private var lastFastInputText by mutableStateOf("")
    private var userChangedCategory by mutableStateOf(false)
    private var userChangedAccount by mutableStateOf(false)
    private var userChangedDate by mutableStateOf(false)
    private var isDateFromFastInput by mutableStateOf(false)

    // --- Вычисляемые свойства ---

    /** Счета зачисления для перевода (исключая выбранный счёт списания). */
    val targetAccounts: List<Account> by derivedStateOf {
        accounts.filter { it.id != selectedAccountId }
    }

    /** Категории, отфильтрованные под текущий тип операции. */
    val filteredCategories: List<Category> by derivedStateOf {
        when (selectedType) {
            TransactionType.EXPENSE -> categories.filter { it.type == CategoryType.EXPENSE }
            TransactionType.INCOME -> categories.filter { it.type == CategoryType.INCOME }
            TransactionType.TRANSFER -> emptyList()
        }
    }

    private val parsedAmount: Double? by derivedStateOf { amountText.toAmountOrNull() }

    /** Признак корректно введённой положительной суммы. */
    val isAmountValid: Boolean by derivedStateOf {
        parsedAmount?.let { it.isFinite() && it > 0.0 } == true
    }

    /** Признак наличия введённых пользователем данных в форме операции. */
    val hasUnsavedChanges: Boolean by derivedStateOf {
        amountText.isNotBlank() ||
                note.isNotBlank() ||
                lastFastInputText.isNotBlank() ||
                userChangedDate ||
                isDateFromFastInput ||
                selectedIncomeCategoryId != null
    }

    /** Показывать ли ошибку в поле суммы. */
    val amountError: Boolean by derivedStateOf { submitted && !isAmountValid }

    /** Сообщение об ошибке выбора счёта после попытки сохранения. */
    val accountErrorMessage: String? by derivedStateOf {
        if (!submitted) return@derivedStateOf null
        when {
            selectedType == TransactionType.TRANSFER && accounts.size < 2 ->
                "Для перевода нужно минимум два счёта"
            selectedType != TransactionType.TRANSFER && accounts.isEmpty() ->
                "Создайте хотя бы один счёт"
            else -> null
        }
    }

    /** Идентификатор выбранной категории с учётом активного типа операции. */
    val selectedCategoryId: String?
        get() = if (selectedType == TransactionType.INCOME) {
            selectedIncomeCategoryId
        } else {
            selectedExpenseCategoryId
        }

    /** Базовый счёт, используемый парсером быстрого ввода по умолчанию. */
    val effectiveDefaultAccountId: String?
        get() = selectedAccountId ?: accounts.firstOrNull()?.id

    // --- Синхронизация и пользовательские действия ---

    fun syncAccounts(preferredAccountId: String?) {
        if (selectedAccountId == null || accounts.none { it.id == selectedAccountId }) {
            selectedAccountId = resolvePreferredAccountId(accounts, preferredAccountId)
        }
        val currentTargetStillValid = accounts.any {
            it.id == selectedTargetAccountId && it.id != selectedAccountId
        }
        if (selectedTargetAccountId == null || !currentTargetStillValid) {
            selectedTargetAccountId = accounts.firstOrNull { it.id != selectedAccountId }?.id
        }
    }

    fun syncCategories() {
        val expenseList = categories.filter { it.type == CategoryType.EXPENSE }
        if (selectedExpenseCategoryId == null || expenseList.none { it.id == selectedExpenseCategoryId }) {
            selectedExpenseCategoryId = expenseList.firstOrNull()?.id
        }
    }

    fun selectCategory(categoryId: String?) {
        if (isFastInputExpanded || lastFastInputText.isNotBlank()) {
            userChangedCategory = true
        }
        if (selectedType == TransactionType.INCOME) {
            selectedIncomeCategoryId = categoryId
        } else {
            selectedExpenseCategoryId = categoryId
        }
    }

    fun selectSourceAccount(accountId: String) {
        if (isFastInputExpanded || lastFastInputText.isNotBlank()) {
            userChangedAccount = true
        }
        selectedAccountId = accountId
        if (selectedTargetAccountId == accountId) {
            selectedTargetAccountId = accounts.firstOrNull { it.id != accountId }?.id
        }
    }

    fun selectTargetAccount(accountId: String) {
        selectedTargetAccountId = accountId
    }

    fun selectDateFromPicker(newDateTime: Long) {
        selectedDateTime = newDateTime
        userChangedDate = true
        isDateFromFastInput = false
    }

    fun applyFastInputDraft(draft: ParsedTransactionDraft) {
        if (draft.rawText.isBlank()) {
            // При закрытии быстрого ввода (X) или очистке строки сохраняем уже выбранные поля,
            // но сбрасываем контекст обучения для предыдущей фразы
            lastFastInputText = ""
            userChangedCategory = false
            userChangedAccount = false
            return
        }
        lastFastInputText = draft.rawText
        draft.amount?.let { amt ->
            amountText = AmountFormatter.formatForInput(amt)
        }
        selectedType = draft.type
        if (!userChangedCategory) {
            when (draft.type) {
                TransactionType.INCOME -> selectedIncomeCategoryId = draft.categoryId
                TransactionType.EXPENSE -> draft.categoryId?.let { selectedExpenseCategoryId = it }
                TransactionType.TRANSFER -> Unit
            }
        }
        if (!userChangedAccount) {
            draft.accountId?.let { accountId ->
                selectedAccountId = accountId
                if (selectedTargetAccountId == accountId) {
                    selectedTargetAccountId = accounts.firstOrNull { it.id != accountId }?.id
                }
            }
        }
        if (!userChangedDate) {
            val parsedDate = draft.date
            if (parsedDate != null) {
                selectedDateTime = parsedDate
                isDateFromFastInput = true
            } else if (isDateFromFastInput) {
                // Пользователь стёр дату в быстром вводе — возвращаем сегодняшнюю
                selectedDateTime = initialDateTime
                isDateFromFastInput = false
            }
        }
        note = draft.note
    }

    /**
     * Валидирует форму, защищает от повторного нажатия и сохраняет операцию.
     *
     * @return `true`, если операция отправлена на сохранение и шторку можно закрывать.
     */
    fun submit(): Boolean {
        if (isSubmitting) return false
        submitted = true

        val validAmount = parsedAmount?.takeIf { it.isFinite() && it > 0.0 } ?: return false
        val chosenCategory = when (selectedType) {
            TransactionType.TRANSFER -> null
            TransactionType.INCOME -> selectedIncomeCategoryId
            TransactionType.EXPENSE -> selectedExpenseCategoryId
                ?: filteredCategories.firstOrNull()?.id
        }
        val chosenAccount = effectiveDefaultAccountId ?: return false
        val chosenTargetAccount =
            if (selectedType == TransactionType.TRANSFER) selectedTargetAccountId else null

        val isCategoryValid = selectedType != TransactionType.EXPENSE || chosenCategory != null
        val isTransferValid = selectedType != TransactionType.TRANSFER ||
                (chosenTargetAccount != null && chosenAccount != chosenTargetAccount)

        if (!isCategoryValid || !isTransferValid) return false
        isSubmitting = true
        onAddClick(
            validAmount,
            chosenCategory,
            chosenAccount,
            chosenTargetAccount,
            selectedType,
            note.trim(),
            selectedDateTime
        )
        if (lastFastInputText.isNotBlank()) {
            onLearnFromFastInput(
                lastFastInputText,
                chosenCategory,
                chosenAccount,
                userChangedCategory,
                userChangedAccount
            )
        }
        return true
    }
}

// =========================================================================
// 4. PREVIEWS & ТЕСТОВЫЕ ДАННЫЕ
// =========================================================================

private val previewAccounts = listOf(
    Account(id = "1", name = "Основная карта", balance = 86700.0, isDefault = true),
    Account(id = "2", name = "Наличные", balance = 12500.0),
    Account(id = "3", name = "Накопления", balance = 250000.0)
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

// 1. Режим «Расход» (Светлая тема)
@Preview(name = "1. Расход - Светлая", showBackground = true)
@Composable
private fun QuickAddExpenseLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = previewAccounts,
            initialType = TransactionType.EXPENSE,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _ -> },
            onAddNewAccount = {}
        )
    }
}

// 2. Режим «Расход» (Тёмная тема)
@Preview(name = "2. Расход - Тёмная", showBackground = true)
@Composable
private fun QuickAddExpenseDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        QuickAddTransactionContent(
            categories = previewCategories,
            accounts = previewAccounts,
            initialType = TransactionType.EXPENSE,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _ -> },
            onAddNewAccount = {}
        )
    }
}

// 3. Режим «Доход» с введённой суммой и мини-кнопкой быстрого сохранения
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
            onAddClick = { _, _, _, _, _, _, _ -> },
            onAddNewAccount = {}
        )
    }
}

// 4. Режим «Перевод между счетами» (Светлая тема)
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
            onAddClick = { _, _, _, _, _, _, _ -> },
            onAddNewAccount = {}
        )
    }
}

// 5. Раскрытый быстрый ввод с подсказками и заполненной формой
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
            initialFastInputExpanded = true,
            initialSelectedCategoryId = "cat2",
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _ -> },
            onAddNewAccount = {}
        )
    }
}

// 6. Ошибки валидации: пустая сумма и отсутствие счетов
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
            onAddClick = { _, _, _, _, _, _, _ -> },
            onAddNewAccount = {}
        )
    }
}

// 7. Ошибка перевода при одном счёте (меньше 2 счетов)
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
            onAddClick = { _, _, _, _, _, _, _ -> },
            onAddNewAccount = {}
        )
    }
}

// 8. Несколько страниц категорий (проверка индикатора страниц)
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
            onAddClick = { _, _, _, _, _, _, _ -> },
            onAddNewAccount = {}
        )
    }
}

// 9. Быстрый ввод и ошибки в тёмной теме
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
            initialFastInputExpanded = true,
            onDismiss = {},
            onAddClick = { _, _, _, _, _, _, _ -> },
            onAddNewAccount = {}
        )
    }
}