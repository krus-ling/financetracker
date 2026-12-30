package com.example.financetracker.feature.home.presentation.sheets.transaction

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.core.uikit.util.evaluateToMoneyOrNull
import com.example.financetracker.core.uikit.util.rememberHalfWidth
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft

// =========================================================================
// СОСТОЯНИЕ ФОРМЫ (STATE HOLDER)
// =========================================================================

/**
 * Создаёт и синхронизирует состояние формы [QuickAddTransactionSheet].
 * Поля формы переживают поворот экрана и восстановление из [restoredDraft].
 */
@Composable
internal fun rememberQuickAddTransactionState(
    categories: List<Category>,
    accounts: List<Account>,
    initialType: TransactionType,
    initialAccountId: String?,
    preferredAccountSlot: QuickAddAccountSlot = QuickAddAccountSlot.SOURCE,
    preferredCategoryId: String? = null,
    restoredDraft: QuickAddTransactionDraft? = null,
    initialAmountText: String = "",
    initialNote: String = "",
    initialSubmitted: Boolean = false,
    initialFastInputExpanded: Boolean = false,
    initialSelectedCategoryId: String? = null,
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
    ) -> Unit
): QuickAddTransactionState {
    val amountFocusRequester = remember { FocusRequester() }
    val accountListState = rememberLazyListState()
    val targetAccountListState = rememberLazyListState()
    val halfWidth = rememberHalfWidth(
        horizontalPadding = TransactionSheetHorizontalPadding,
        spacing = TransactionAccountCardSpacing
    ).coerceAtMost(220.dp)
    val initialDateTime = rememberSaveable {
        restoredDraft?.selectedDateTime?.takeIf { it > 0L } ?: System.currentTimeMillis()
    }
    val defaultSourceAccountId = remember(accounts, initialAccountId, restoredDraft) {
        restoredDraft?.selectedAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: resolvePreferredAccountId(accounts, initialAccountId)
    }
    val defaultTargetAccountId = remember(accounts, defaultSourceAccountId, restoredDraft) {
        restoredDraft?.selectedTargetAccountId?.takeIf { id ->
            id != defaultSourceAccountId && accounts.any { it.id == id }
        } ?: accounts.firstOrNull { it.id != defaultSourceAccountId }?.id
    }
    val defaultExpenseCategoryId = remember(categories, restoredDraft, initialSelectedCategoryId) {
        when {
            restoredDraft != null -> restoredDraft.selectedExpenseCategoryId?.takeIf { id ->
                categories.any { it.id == id && it.type == CategoryType.EXPENSE }
            } ?: categories.firstOrNull { it.type == CategoryType.EXPENSE }?.id
            else -> initialSelectedCategoryId?.takeIf { id ->
                categories.any { it.id == id && it.type == CategoryType.EXPENSE }
            } ?: categories.firstOrNull { it.type == CategoryType.EXPENSE }?.id
        }
    }
    val defaultIncomeCategoryId = remember(categories, restoredDraft, initialSelectedCategoryId) {
        when {
            restoredDraft != null -> restoredDraft.selectedIncomeCategoryId?.takeIf { id ->
                categories.any { it.id == id && it.type == CategoryType.INCOME }
            }
            else -> initialSelectedCategoryId?.takeIf { id ->
                categories.any { it.id == id && it.type == CategoryType.INCOME }
            }
        }
    }

    val selectedTypeState = rememberSaveable {
        mutableStateOf(restoredDraft?.selectedType ?: initialType)
    }
    val amountTextState = rememberSaveable {
        mutableStateOf(restoredDraft?.amountText ?: initialAmountText)
    }
    val noteState = rememberSaveable {
        mutableStateOf(restoredDraft?.note ?: initialNote)
    }
    val selectedDateTimeState = rememberSaveable {
        mutableLongStateOf(initialDateTime)
    }
    val selectedAccountIdState = rememberSaveable {
        mutableStateOf(defaultSourceAccountId)
    }
    val selectedTargetAccountIdState = rememberSaveable {
        mutableStateOf(defaultTargetAccountId)
    }
    val selectedExpenseCategoryIdState = rememberSaveable {
        mutableStateOf(defaultExpenseCategoryId)
    }
    val selectedIncomeCategoryIdState = rememberSaveable {
        mutableStateOf(defaultIncomeCategoryId)
    }
    val submittedState = rememberSaveable {
        mutableStateOf(restoredDraft?.submitted ?: initialSubmitted)
    }
    val fastInputTextState = rememberSaveable {
        mutableStateOf(restoredDraft?.fastInputText ?: "")
    }
    val lastFastInputTextState = rememberSaveable {
        mutableStateOf(restoredDraft?.lastFastInputText ?: "")
    }
    val fastInputExpandedState = rememberSaveable {
        mutableStateOf(restoredDraft?.isFastInputExpanded ?: initialFastInputExpanded)
    }
    val userChangedCategoryState = rememberSaveable {
        mutableStateOf(restoredDraft?.userChangedCategory ?: false)
    }
    val userChangedAccountState = rememberSaveable {
        mutableStateOf(restoredDraft?.userChangedAccount ?: false)
    }
    val userChangedTargetAccountState = rememberSaveable {
        mutableStateOf(restoredDraft?.userChangedTargetAccount ?: false)
    }
    val userChangedDateState = rememberSaveable {
        mutableStateOf(restoredDraft?.userChangedDate ?: false)
    }
    val isDateFromFastInputState = rememberSaveable {
        mutableStateOf(restoredDraft?.isDateFromFastInput ?: false)
    }
    val lastAppliedPreferredAccountIdState = rememberSaveable {
        mutableStateOf(
            if (restoredDraft != null) {
                null
            } else {
                initialAccountId.takeIf { id -> accounts.any { it.id == id } }
            }
        )
    }
    val lastAppliedPreferredCategoryIdState = rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val state = remember {
        QuickAddTransactionState(
            initialDateTime = initialDateTime,
            initialAccounts = accounts,
            initialCategories = categories,
            selectedTypeState = selectedTypeState,
            amountTextState = amountTextState,
            noteState = noteState,
            selectedDateTimeState = selectedDateTimeState,
            selectedAccountIdState = selectedAccountIdState,
            selectedTargetAccountIdState = selectedTargetAccountIdState,
            selectedExpenseCategoryIdState = selectedExpenseCategoryIdState,
            selectedIncomeCategoryIdState = selectedIncomeCategoryIdState,
            submittedState = submittedState,
            fastInputTextState = fastInputTextState,
            lastFastInputTextState = lastFastInputTextState,
            isFastInputExpandedState = fastInputExpandedState,
            userChangedCategoryState = userChangedCategoryState,
            userChangedAccountState = userChangedAccountState,
            userChangedTargetAccountState = userChangedTargetAccountState,
            userChangedDateState = userChangedDateState,
            isDateFromFastInputState = isDateFromFastInputState,
            lastAppliedPreferredAccountIdState = lastAppliedPreferredAccountIdState,
            lastAppliedPreferredCategoryIdState = lastAppliedPreferredCategoryIdState,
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

    LaunchedEffect(accounts, initialAccountId, preferredAccountSlot) {
        state.applyPreferredAccountIfNew(initialAccountId, preferredAccountSlot)
    }

    LaunchedEffect(categories, preferredCategoryId) {
        state.applyPreferredCategoryIfNew(preferredCategoryId)
    }

    return state
}

/**
 * Держатель состояния и бизнес-логики формы быстрого добавления операции.
 */
@Stable
internal class QuickAddTransactionState(
    private val initialDateTime: Long,
    initialAccounts: List<Account>,
    initialCategories: List<Category>,
    private val selectedTypeState: MutableState<TransactionType>,
    private val amountTextState: MutableState<String>,
    private val noteState: MutableState<String>,
    private val selectedDateTimeState: MutableLongState,
    private val selectedAccountIdState: MutableState<String?>,
    private val selectedTargetAccountIdState: MutableState<String?>,
    private val selectedExpenseCategoryIdState: MutableState<String?>,
    private val selectedIncomeCategoryIdState: MutableState<String?>,
    private val submittedState: MutableState<Boolean>,
    private val fastInputTextState: MutableState<String>,
    private val lastFastInputTextState: MutableState<String>,
    private val isFastInputExpandedState: MutableState<Boolean>,
    private val userChangedCategoryState: MutableState<Boolean>,
    private val userChangedAccountState: MutableState<Boolean>,
    private val userChangedTargetAccountState: MutableState<Boolean>,
    private val userChangedDateState: MutableState<Boolean>,
    private val isDateFromFastInputState: MutableState<Boolean>,
    private val lastAppliedPreferredAccountIdState: MutableState<String?>,
    private val lastAppliedPreferredCategoryIdState: MutableState<String?>,
    val amountFocusRequester: FocusRequester,
    val accountListState: LazyListState,
    val targetAccountListState: LazyListState,
    val halfWidth: Dp,
    onAddClick: (Money, String?, String, String?, TransactionType, String, Long, () -> Unit) -> Unit,
    onLearnFromFastInput: (String, String?, String?, Boolean, Boolean) -> Unit
) {
    /** Внешние данные и колбэки */
    var categories by mutableStateOf(initialCategories)
    var accounts by mutableStateOf(initialAccounts)
    var onAddClick by mutableStateOf(onAddClick)
    var onLearnFromFastInput by mutableStateOf(onLearnFromFastInput)

    /* Поля формы */
    var selectedType: TransactionType
        get() = selectedTypeState.value
        set(value) { selectedTypeState.value = value }

    var amountText: String
        get() = amountTextState.value
        set(value) { amountTextState.value = value }

    var note: String
        get() = noteState.value
        set(value) { noteState.value = value }

    var selectedDateTime: Long
        get() = selectedDateTimeState.longValue
        set(value) { selectedDateTimeState.longValue = value }

    var selectedAccountId: String?
        get() = selectedAccountIdState.value
        set(value) { selectedAccountIdState.value = value }

    var selectedTargetAccountId: String?
        get() = selectedTargetAccountIdState.value
        set(value) { selectedTargetAccountIdState.value = value }

    var selectedExpenseCategoryId: String?
        get() = selectedExpenseCategoryIdState.value
        set(value) { selectedExpenseCategoryIdState.value = value }

    var selectedIncomeCategoryId: String?
        get() = selectedIncomeCategoryIdState.value
        set(value) { selectedIncomeCategoryIdState.value = value }

    /** UI-состояния диалога и отправки */
    var showDatePicker by mutableStateOf(false)
    var submitted: Boolean
        get() = submittedState.value
        set(value) { submittedState.value = value }
    private var isSubmitting by mutableStateOf(false)

    /** Состояние быстрого ввода и приоритета ручного выбора */
    var fastInputText: String
        get() = fastInputTextState.value
        set(value) { fastInputTextState.value = value }

    var isFastInputExpanded: Boolean
        get() = isFastInputExpandedState.value
        set(value) { isFastInputExpandedState.value = value }

    private var lastFastInputText: String
        get() = lastFastInputTextState.value
        set(value) { lastFastInputTextState.value = value }

    private var userChangedCategory: Boolean
        get() = userChangedCategoryState.value
        set(value) { userChangedCategoryState.value = value }

    private var userChangedAccount: Boolean
        get() = userChangedAccountState.value
        set(value) { userChangedAccountState.value = value }

    private var userChangedTargetAccount: Boolean
        get() = userChangedTargetAccountState.value
        set(value) { userChangedTargetAccountState.value = value }

    private var userChangedDate: Boolean
        get() = userChangedDateState.value
        set(value) { userChangedDateState.value = value }

    private var isDateFromFastInput: Boolean
        get() = isDateFromFastInputState.value
        set(value) { isDateFromFastInputState.value = value }

    private var lastAppliedPreferredAccountId: String?
        get() = lastAppliedPreferredAccountIdState.value
        set(value) { lastAppliedPreferredAccountIdState.value = value }

    private var lastAppliedPreferredCategoryId: String?
        get() = lastAppliedPreferredCategoryIdState.value
        set(value) { lastAppliedPreferredCategoryIdState.value = value }

    // --- Вычисляемые свойства ---

    /** Счета зачисления для перевода (исключая выбранный счёт списания). */
    val targetAccounts: List<Account> by derivedStateOf {
        accounts.filter { it.id != selectedAccountId }
    }

    /** Признак того, что для перевода не хватает второго счёта (показывается сразу, без submit). */
    val isTransferMissingSecondAccount: Boolean by derivedStateOf {
        selectedType == TransactionType.TRANSFER && accounts.size < 2
    }

    /** Категории, отфильтрованные под текущий тип операции. */
    val filteredCategories: List<Category> by derivedStateOf {
        when (selectedType) {
            TransactionType.EXPENSE -> categories.filter { it.type == CategoryType.EXPENSE }
            TransactionType.INCOME -> categories.filter { it.type == CategoryType.INCOME }
            TransactionType.TRANSFER -> emptyList()
        }
    }

    /** Сумма из поля ввода, вычисленная независимо от нажатия «=». */
    private val parsedAmount: Money? by derivedStateOf { amountText.evaluateToMoneyOrNull() }

    /** Признак корректно введённой положительной суммы. */
    val isAmountValid: Boolean by derivedStateOf {
        parsedAmount?.isPositive == true
    }

    /** Признак наличия введённых пользователем данных в форме операции. */
    val hasUnsavedChanges: Boolean by derivedStateOf {
        fastInputText.isNotBlank() ||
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
            isTransferMissingSecondAccount -> null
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

    // --- Сохранение черновика и синхронизация ---

    /** Снимает текущее состояние формы для возврата после создания счёта. */
    fun toDraft(): QuickAddTransactionDraft = QuickAddTransactionDraft(
        selectedType = selectedType,
        amountText = amountText,
        note = note,
        selectedDateTime = selectedDateTime,
        selectedAccountId = selectedAccountId,
        selectedTargetAccountId = selectedTargetAccountId,
        selectedExpenseCategoryId = selectedExpenseCategoryId,
        selectedIncomeCategoryId = selectedIncomeCategoryId,
        submitted = submitted,
        fastInputText = fastInputText,
        lastFastInputText = lastFastInputText,
        isFastInputExpanded = isFastInputExpanded,
        userChangedCategory = userChangedCategory,
        userChangedAccount = userChangedAccount,
        userChangedTargetAccount = userChangedTargetAccount,
        userChangedDate = userChangedDate,
        isDateFromFastInput = isDateFromFastInput,
    )

    /**
     * Синхронизирует выбранные счета (источник и зачисление).
     * Вызывается при обновлении списка счетов или при принудительной смене счёта списания.
     */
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

    /**
     * Применяет новый предвыбор, как только счёт появится в списке активных счетов.
     * Для [QuickAddAccountSlot.TARGET] сохраняет исходный счёт в «Откуда» и ставит новый в «Куда».
     */
    fun applyPreferredAccountIfNew(
        preferredAccountId: String?,
        slot: QuickAddAccountSlot = QuickAddAccountSlot.SOURCE,
    ) {
        if (preferredAccountId == null || preferredAccountId == lastAppliedPreferredAccountId) return
        if (accounts.none { it.id == preferredAccountId }) return
        if (slot == QuickAddAccountSlot.TARGET &&
            selectedAccountId != null &&
            selectedAccountId != preferredAccountId
        ) {
            selectedTargetAccountId = preferredAccountId
        } else {
            selectedAccountId = preferredAccountId
            if (selectedTargetAccountId == preferredAccountId) {
                selectedTargetAccountId = accounts.firstOrNull { it.id != preferredAccountId }?.id
            }
        }
        lastAppliedPreferredAccountId = preferredAccountId
    }

    /**
     * Выбирает новую категорию, как только она появится в списке из Room.
     */
    fun applyPreferredCategoryIfNew(preferredCategoryId: String?) {
        if (preferredCategoryId == null || preferredCategoryId == lastAppliedPreferredCategoryId) return
        val category = categories.firstOrNull { it.id == preferredCategoryId } ?: return
        if (category.type == CategoryType.INCOME) {
            selectedIncomeCategoryId = category.id
        } else {
            selectedExpenseCategoryId = category.id
        }
        lastAppliedPreferredCategoryId = preferredCategoryId
    }

    /**
     * Синхронизирует категорию по умолчанию (первую доступную категорию расхода),
     * если выбранная категория больше не актуальна.
     */
    fun syncCategories() {
        val expenseList = categories.filter { it.type == CategoryType.EXPENSE }
        if (selectedExpenseCategoryId == null || expenseList.none { it.id == selectedExpenseCategoryId }) {
            selectedExpenseCategoryId = expenseList.firstOrNull()?.id
        }
    }

    /**
     * Устанавливает категорию, запоминая ручной выбор, чтобы парсер быстрого
     * ввода не перезаписал его.
     */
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

    /**
     * Устанавливает исходный счёт (списание), запоминая ручной выбор.
     * При совпадении с целевым счётом (перевод) сбрасывает целевой счёт.
     */
    fun selectSourceAccount(accountId: String) {
        if (isFastInputExpanded || lastFastInputText.isNotBlank()) {
            userChangedAccount = true
        }
        selectedAccountId = accountId
        if (selectedTargetAccountId == accountId) {
            selectedTargetAccountId = accounts.firstOrNull { it.id != accountId }?.id
        }
    }

    /** Устанавливает счёт зачисления и учитывает ручной выбор при быстром вводе. */
    fun selectTargetAccount(accountId: String) {
        if (isFastInputExpanded || lastFastInputText.isNotBlank()) {
            userChangedTargetAccount = true
        }
        selectedTargetAccountId = accountId
    }

    /** Устанавливает выбранную дату и защищает её от замены при разборе быстрого ввода. */
    fun selectDateFromPicker(newDateTime: Long) {
        selectedDateTime = newDateTime
        userChangedDate = true
        isDateFromFastInput = false
    }

    /**
     * Применяет разобранный черновик операции из компонента быстрого ввода FastInputSection.
     * Обновляет форму без затирания полей, которые пользователь успел изменить вручную (account, category, date).
     */
    fun applyFastInputDraft(draft: ParsedTransactionDraft) {
        if (draft.rawText.isBlank()) {
            // При закрытии быстрого ввода (X) или очистке строки сохраняем уже выбранные поля,
            // но сбрасываем контекст обучения для предыдущей фразы
            fastInputText = ""
            lastFastInputText = ""
            userChangedCategory = false
            userChangedAccount = false
            userChangedTargetAccount = false
            return
        }
        fastInputText = draft.rawText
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
        if (!userChangedTargetAccount && draft.type == TransactionType.TRANSFER) {
            draft.targetAccountId
                ?.takeIf { it != selectedAccountId && accounts.any { acc -> acc.id == it } }
                ?.let { targetId -> selectedTargetAccountId = targetId }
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
     * Валидирует форму, защищает от двойного нажатия и сохраняет новую операцию.
     * Если данные вводились через умную строку быстрого ввода, инициирует
     * обучение (обновление синонимов) для парсера.
     *
     * @return `true`, если операция отправлена на сохранение и шторку можно закрывать.
     */
    fun submit(): Boolean {
        if (isSubmitting) return false
        submitted = true

        val validAmount = parsedAmount?.takeIf { it.isPositive } ?: return false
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
        val phrase = lastFastInputText
        val categoryChanged = userChangedCategory
        val accountChanged = userChangedAccount
        onAddClick(
            validAmount,
            chosenCategory,
            chosenAccount,
            chosenTargetAccount,
            selectedType,
            note.trim(),
            selectedDateTime
        ) {
            if (phrase.isNotBlank()) {
                onLearnFromFastInput(phrase, chosenCategory, chosenAccount, categoryChanged, accountChanged)
            }
        }
        return true
    }
}