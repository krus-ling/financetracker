package com.example.financetracker.feature.home.presentation.sheets.transaction

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Dp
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
 */
@Composable
internal fun rememberQuickAddTransactionState(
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

    LaunchedEffect(accounts, initialAccountId) {
        state.applyPreferredAccountIfNew(initialAccountId)
    }

    return state
}

/**
 * Держатель состояния и бизнес-логики формы быстрого добавления операции.
 *
 * @property lastAppliedPreferredAccountId Последний применённый внешний предвыбор.
 *   Повторные обновления списка счетов с тем же ID сохраняют ручной выбор пользователя.
 */
@Stable
internal class QuickAddTransactionState(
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
    onAddClick: (Money, String?, String, String?, TransactionType, String, Long, () -> Unit) -> Unit,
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
    var fastInputText by mutableStateOf("")
    var isFastInputExpanded: Boolean
        get() = isFastInputExpandedState.value
        set(value) {
            isFastInputExpandedState.value = value
        }

    private var lastFastInputText by mutableStateOf("")
    private var userChangedCategory by mutableStateOf(false)
    private var userChangedAccount by mutableStateOf(false)
    private var userChangedTargetAccount by mutableStateOf(false)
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

    private var lastAppliedPreferredAccountId: String? = initialAccountId.takeIf { id -> initialAccounts.any { it.id == id } }

    // --- Синхронизация и пользовательские действия ---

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
     * При необходимости выбирает другой счёт зачисления, чтобы источник и получатель различались.
     *
     * @param preferredAccountId Счёт, переданный при открытии или возврате в форму операции.
     */
    fun applyPreferredAccountIfNew(preferredAccountId: String?) {
        if (preferredAccountId == null || preferredAccountId == lastAppliedPreferredAccountId) return
        if (accounts.none { it.id == preferredAccountId }) return
        selectedAccountId = preferredAccountId
        if (selectedTargetAccountId == preferredAccountId) {
            selectedTargetAccountId = accounts.firstOrNull { it.id != preferredAccountId }?.id
        }
        lastAppliedPreferredAccountId = preferredAccountId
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