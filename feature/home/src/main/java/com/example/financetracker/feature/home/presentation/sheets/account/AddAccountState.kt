package com.example.financetracker.feature.home.presentation.sheets.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.uikit.util.evaluateToMoneyOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.collections.orEmpty
import kotlin.coroutines.cancellation.CancellationException

/** Максимальная длина названия счёта */
internal const val MaxAccountNameLength = 30

// =========================================================================
// СОСТОЯНИЕ ФОРМЫ (STATE HOLDER)
// =========================================================================

/**
 * Создаёт и синхронизирует [AddAccountState] для шторки [AddAccountBottomSheet].
 */
@Composable
internal fun rememberAddAccountState(
    categories: List<Category>,
    accounts: List<Account>,
    deletedAccounts: List<Account>,
    initialDeletedAccount: Account?,
    initialIsViewingAllTransactions: Boolean,
    initialIsRestoreSelected: Boolean,
    initialAccountName: String,
    initialBalanceText: String,
    initialSubmitted: Boolean,
    initialDeletedTransactions: List<Transaction>,
    onAddClick: (name: String, initialBalance: Money, isDefault: Boolean, type: AccountType, iconRes: String?) -> Unit,
    onCheckDeletedAccount: (suspend (String) -> Account?)?,
    onRestoreDeletedAccount: ((String) -> Unit)?,
    onPurgeDeletedAccount: ((String) -> Unit)?,
    onGetAccountTransactions: (suspend (String) -> List<Transaction>)?,
): AddAccountState {
    val coroutineScope = rememberCoroutineScope()
    val nameFocusRequester = remember { FocusRequester() }

    val accountNameState = rememberSaveable { mutableStateOf(initialAccountName) }
    val balanceTextState = rememberSaveable { mutableStateOf(initialBalanceText) }
    val submittedState = rememberSaveable { mutableStateOf(initialSubmitted) }
    val isDefaultState = rememberSaveable { mutableStateOf(false) }
    val selectedTypeState = rememberSaveable { mutableStateOf(AccountType.CARD) }
    val selectedIconResState = rememberSaveable { mutableStateOf<String?>(null) }
    val deletedAccountNameState = rememberSaveable { mutableStateOf<String?>(null) }
    val isRestoreSelectedState = rememberSaveable { mutableStateOf(initialIsRestoreSelected) }
    val isViewingAllTransactionsState = rememberSaveable {
        mutableStateOf(initialIsViewingAllTransactions)
    }

    val state = remember {
        AddAccountState(
            coroutineScope = coroutineScope,
            nameFocusRequester = nameFocusRequester,
            accountNameState = accountNameState,
            balanceTextState = balanceTextState,
            submittedState = submittedState,
            isDefaultState = isDefaultState,
            selectedTypeState = selectedTypeState,
            selectedIconResState = selectedIconResState,
            deletedAccountNameState = deletedAccountNameState,
            isRestoreSelectedState = isRestoreSelectedState,
            isViewingAllTransactionsState = isViewingAllTransactionsState,
            initialDeletedAccount = initialDeletedAccount,
            initialCategories = categories,
            initialAccounts = accounts,
            initialDeletedAccounts = deletedAccounts,
            initialDeletedTransactions = initialDeletedTransactions,
            onAddClick = onAddClick,
            onCheckDeletedAccount = onCheckDeletedAccount,
            onRestoreDeletedAccount = onRestoreDeletedAccount,
            onPurgeDeletedAccount = onPurgeDeletedAccount,
            onGetAccountTransactions = onGetAccountTransactions,
        )
    }

    state.categories = categories
    state.accounts = accounts
    state.deletedAccounts = deletedAccounts
    state.onAddClick = onAddClick
    state.onCheckDeletedAccount = onCheckDeletedAccount
    state.onRestoreDeletedAccount = onRestoreDeletedAccount
    state.onPurgeDeletedAccount = onPurgeDeletedAccount
    state.onGetAccountTransactions = onGetAccountTransactions

    // После поворота экрана восстанавливаем найденный удалённый счёт из БД, если он не передан напрямую
    LaunchedEffect(state.deletedAccountName) {
        state.restoreDeletedAccountAfterRecreation()
    }

    // Загружаем операции выбранного счёта из корзины при его появлении
    LaunchedEffect(state.currentDeleted?.id) {
        state.loadDeletedTransactionsIfNeeded()
    }

    return state
}

/**
 * Держатель состояния и бизнес-логики формы создания счёта, поиска в корзине
 * и просмотра истории удалённого счёта.
 */
@Stable
internal class AddAccountState(
    private val coroutineScope: CoroutineScope,
    val nameFocusRequester: FocusRequester,
    private val accountNameState: MutableState<String>,
    private val balanceTextState: MutableState<String>,
    private val submittedState: MutableState<Boolean>,
    private val isDefaultState: MutableState<Boolean>,
    private val selectedTypeState: MutableState<AccountType>,
    private val selectedIconResState: MutableState<String?>,
    private val deletedAccountNameState: MutableState<String?>,
    private val isRestoreSelectedState: MutableState<Boolean>,
    private val isViewingAllTransactionsState: MutableState<Boolean>,
    initialDeletedAccount: Account?,
    initialCategories: List<Category>,
    initialAccounts: List<Account>,
    initialDeletedAccounts: List<Account>,
    initialDeletedTransactions: List<Transaction>,
    onAddClick: (String, Money, Boolean, AccountType, String?) -> Unit,
    onCheckDeletedAccount: (suspend (String) -> Account?)?,
    onRestoreDeletedAccount: ((String) -> Unit)?,
    onPurgeDeletedAccount: ((String) -> Unit)?,
    onGetAccountTransactions: (suspend (String) -> List<Transaction>)?,
) {
    // --- Внешние данные и колбэки ---
    var categories by mutableStateOf(initialCategories)
    var accounts by mutableStateOf(initialAccounts)
    var deletedAccounts by mutableStateOf(initialDeletedAccounts)
    var onAddClick by mutableStateOf(onAddClick)
    var onCheckDeletedAccount by mutableStateOf(onCheckDeletedAccount)
    var onRestoreDeletedAccount by mutableStateOf(onRestoreDeletedAccount)
    var onPurgeDeletedAccount by mutableStateOf(onPurgeDeletedAccount)
    var onGetAccountTransactions by mutableStateOf(onGetAccountTransactions)
    var requestDismiss: () -> Unit = {}

    // --- Поля формы (переживают поворот экрана через rememberSaveable) ---
    var accountName: String
        get() = accountNameState.value
        set(value) { accountNameState.value = value }

    var balanceText: String
        get() = balanceTextState.value
        set(value) { balanceTextState.value = value }

    var submitted: Boolean
        get() = submittedState.value
        set(value) { submittedState.value = value }

    var isDefault: Boolean
        get() = isDefaultState.value
        set(value) { isDefaultState.value = value }

    var selectedType: AccountType
        get() = selectedTypeState.value
        set(value) { selectedTypeState.value = value }

    var selectedIconRes: String?
        get() = selectedIconResState.value
        set(value) { selectedIconResState.value = value }

    var deletedAccountName: String?
        get() = deletedAccountNameState.value
        set(value) { deletedAccountNameState.value = value }

    var isRestoreSelected: Boolean
        get() = isRestoreSelectedState.value
        set(value) { isRestoreSelectedState.value = value }

    var isViewingAllTransactions: Boolean
        get() = isViewingAllTransactionsState.value
        set(value) { isViewingAllTransactionsState.value = value }

    // --- Асинхронное состояние счёта из корзины и отправки ---
    private var deletedAccount by mutableStateOf(initialDeletedAccount)
    var deletedTransactions by mutableStateOf(initialDeletedTransactions)
        private set
    var isLoadingTransactions by mutableStateOf(false)
        private set
    var isSubmitting by mutableStateOf(false)
        private set
    private var loadedTransactionsAccountId: String? =
        initialDeletedAccount?.id?.takeIf { initialDeletedTransactions.isNotEmpty() }

    // --- Вычисляемые свойства ---
    val currentDeleted: Account? by derivedStateOf {
        deletedAccount ?: deletedAccountName?.trim()?.let { name ->
            deletedAccounts.find { it.name.trim().equals(name, ignoreCase = true) }
        }
    }

    /** Признак наличия введённых данных или открытого режима восстановления счёта. */
    val hasUnsavedChanges: Boolean by derivedStateOf {
        accountName.isNotBlank() ||
                balanceText.isNotBlank() ||
                isDefault ||
                selectedType != AccountType.CARD ||
                selectedIconRes != null ||
                currentDeleted != null
    }

    val isNameValid: Boolean by derivedStateOf { accountName.trim().isNotEmpty() }

    val nameError: Boolean by derivedStateOf { submitted && !isNameValid }

    /** Вычисленный начальный баланс. Пустое поле соответствует нулю; отрицательный баланс разрешён. */
    private val parsedBalance: Money? by derivedStateOf {
        if (balanceText.isBlank()) {
            Money.ZERO
        } else {
            balanceText.evaluateToMoneyOrNull(allowNegative = true)
        }
    }

    val isBalanceValid: Boolean by derivedStateOf { parsedBalance != null }

    val balanceError: Boolean by derivedStateOf { submitted && !isBalanceValid }

    val isReplacingDeletedAccount: Boolean by derivedStateOf {
        val deletedName = currentDeleted?.name?.trim() ?: return@derivedStateOf false
        accountName.trim().equals(deletedName, ignoreCase = true)
    }

    val categoriesMap: Map<String, Category> by derivedStateOf {
        categories.associateBy { it.id }
    }

    val accountsMap: Map<String, Account> by derivedStateOf {
        buildMap {
            accounts.forEach { put(it.id, it) }
            deletedAccounts.forEach { put(it.id, it) }
            currentDeleted?.let { put(it.id, it) }
        }
    }

    // --- Загрузка и обработка действий ---
    /**
     * Восстанавливает найденный удалённый счёт из БД после поворота экрана,
     * если он не передан напрямую, используя сохранённое имя.
     */
    suspend fun restoreDeletedAccountAfterRecreation() {
        val name = deletedAccountName ?: return
        if (deletedAccount != null) return
        val found = onCheckDeletedAccount?.invoke(name) ?: return
        deletedAccount = found
    }

    /** Загружает операции, если история выбранного удалённого счёта ещё не загружена. */
    suspend fun loadDeletedTransactionsIfNeeded() {
        val id = currentDeleted?.id
        if (id == null) {
            deletedTransactions = emptyList()
            loadedTransactionsAccountId = null
            isLoadingTransactions = false
            return
        }
        if (loadedTransactionsAccountId == id) return

        isLoadingTransactions = true
        try {
            deletedTransactions = onGetAccountTransactions?.invoke(id).orEmpty()
            loadedTransactionsAccountId = id
        } catch (e: CancellationException) {
            throw e
        } finally {
            isLoadingTransactions = false
        }
    }

    /**
     * Обрабатывает нажатие главной кнопки: валидирует форму, ищет совпадения
     * в корзине (если счёт новый) или подтверждает восстановление/перезапись.
     */
    fun handlePrimaryClick(): Boolean {
        if (isSubmitting) return false

        if (isViewingAllTransactions) {
            isViewingAllTransactions = false
            return false
        }

        val deleted = currentDeleted
        return if (deleted == null) {
            submitted = true
            val validBalance = parsedBalance
            if (isNameValid && validBalance != null) {
                checkTrashAndCreateAccount(accountName.trim(), validBalance)
            }
            false
        } else if (isRestoreSelected) {
            isSubmitting = true
            onRestoreDeletedAccount?.invoke(deleted.id)
            true
        } else {
            submitted = true
            val validBalance = parsedBalance ?: return false
            if (!isNameValid) return false

            val trimmedName = accountName.trim()
            if (isReplacingDeletedAccount) {
                isSubmitting = true
                onPurgeDeletedAccount?.invoke(deleted.id)
                onAddClick(trimmedName, validBalance, isDefault, selectedType, selectedIconRes)
                true
            } else {
                // Пользователь изменил имя в «Создать новый» — не удаляем чужой счёт из корзины
                checkTrashAndCreateAccount(trimmedName, validBalance)
                false
            }
        }
    }

    /**
     * Проверяет наличие удалённого счёта с таким именем в корзине перед созданием.
     * Если найден — показывает окно конфликта, иначе создаёт новый счёт.
     */
    private fun checkTrashAndCreateAccount(trimmedName: String, balance: Money) {
        isSubmitting = true
        coroutineScope.launch {
            try {
                val found = onCheckDeletedAccount?.invoke(trimmedName)
                if (found != null) {
                    val txs = onGetAccountTransactions?.invoke(found.id).orEmpty()
                    deletedTransactions = txs
                    loadedTransactionsAccountId = found.id
                    deletedAccount = found
                    deletedAccountName = found.name
                    isRestoreSelected = true
                } else {
                    onAddClick(trimmedName, balance, isDefault, selectedType, selectedIconRes)
                    requestDismiss()
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                isSubmitting = false
            }
        }
    }
}