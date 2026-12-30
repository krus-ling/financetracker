package com.example.financetracker.feature.home.presentation.sheets.transaction

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Проверяет сохранение черновика, слот нового счёта и раннее предупреждение для переводов. */
class QuickAddTransactionStateTest {

    private val account1 = Account(id = "acc1", name = "Карта", balance = Money(10_000_00L), isDefault = true)
    private val account2 = Account(id = "acc2", name = "Наличные", balance = Money(5_000_00L))
    private val expenseCat = Category(id = "cat1", name = "Еда", type = CategoryType.EXPENSE, iconRes = "ic_food")
    private val incomeCat = Category(id = "cat2", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_salary")

    private fun createState(
        accounts: List<Account> = listOf(account1),
        draft: QuickAddTransactionDraft = QuickAddTransactionDraft(
            selectedDateTime = 1_764_000_000_000L,
            selectedAccountId = accounts.firstOrNull()?.id,
            selectedExpenseCategoryId = expenseCat.id,
        ),
    ): QuickAddTransactionState = QuickAddTransactionState(
        initialDateTime = 1_764_000_000_000L,
        initialAccounts = accounts,
        initialCategories = listOf(expenseCat, incomeCat),
        selectedTypeState = mutableStateOf(draft.selectedType),
        amountTextState = mutableStateOf(draft.amountText),
        noteState = mutableStateOf(draft.note),
        selectedDateTimeState = mutableLongStateOf(draft.selectedDateTime),
        selectedAccountIdState = mutableStateOf(draft.selectedAccountId),
        selectedTargetAccountIdState = mutableStateOf(draft.selectedTargetAccountId),
        selectedExpenseCategoryIdState = mutableStateOf(draft.selectedExpenseCategoryId),
        selectedIncomeCategoryIdState = mutableStateOf(draft.selectedIncomeCategoryId),
        submittedState = mutableStateOf(draft.submitted),
        fastInputTextState = mutableStateOf(draft.fastInputText),
        lastFastInputTextState = mutableStateOf(draft.lastFastInputText),
        isFastInputExpandedState = mutableStateOf(draft.isFastInputExpanded),
        userChangedCategoryState = mutableStateOf(draft.userChangedCategory),
        userChangedAccountState = mutableStateOf(draft.userChangedAccount),
        userChangedTargetAccountState = mutableStateOf(draft.userChangedTargetAccount),
        userChangedDateState = mutableStateOf(draft.userChangedDate),
        isDateFromFastInputState = mutableStateOf(draft.isDateFromFastInput),
        lastAppliedPreferredAccountIdState = mutableStateOf(null),
        lastAppliedPreferredCategoryIdState = mutableStateOf(null),
        amountFocusRequester = FocusRequester(),
        accountListState = LazyListState(),
        targetAccountListState = LazyListState(),
        halfWidth = 160.dp,
        onAddClick = { _, _, _, _, _, _, _, _ -> },
        onLearnFromFastInput = { _, _, _, _, _ -> },
    )

    @Test
    fun `draft round-trips through saveable list and preserves all fields`() {
        val original = QuickAddTransactionDraft(
            selectedType = TransactionType.TRANSFER,
            amountText = "100+50",
            note = "На отпуск",
            selectedDateTime = 1_764_123_456_000L,
            selectedAccountId = "acc1",
            selectedTargetAccountId = "acc2",
            selectedExpenseCategoryId = "cat1",
            selectedIncomeCategoryId = "cat2",
            submitted = true,
            fastInputText = "перевод 150",
            lastFastInputText = "перевод 150",
            isFastInputExpanded = true,
            userChangedCategory = true,
            userChangedAccount = true,
            userChangedTargetAccount = true,
            userChangedDate = true,
            isDateFromFastInput = false,
        )

        val restored = QuickAddTransactionDraft.fromSaveableList(original.toSaveableList())
        assertEquals(original, restored)
    }

    @Test
    fun `toDraft captures current form state for account creation round-trip`() {
        val state = createState(accounts = listOf(account1, account2))
        state.selectedType = TransactionType.TRANSFER
        state.amountText = "2500"
        state.note = "Сбережения"
        state.selectSourceAccount("acc1")
        state.selectTargetAccount("acc2")
        state.submitted = true

        val draft = state.toDraft()
        assertEquals(TransactionType.TRANSFER, draft.selectedType)
        assertEquals("2500", draft.amountText)
        assertEquals("Сбережения", draft.note)
        assertEquals("acc1", draft.selectedAccountId)
        assertEquals("acc2", draft.selectedTargetAccountId)
        assertTrue(draft.submitted)
    }

    @Test
    fun `applyPreferredAccountIfNew assigns target slot without overwriting source account`() {
        val state = createState(
            accounts = listOf(account1, account2),
            draft = QuickAddTransactionDraft(
                selectedType = TransactionType.TRANSFER,
                amountText = "100",
                selectedDateTime = 1_764_000_000_000L,
                selectedAccountId = "acc1",
                selectedTargetAccountId = null,
            ),
        )

        state.applyPreferredAccountIfNew(preferredAccountId = "acc2", slot = QuickAddAccountSlot.TARGET)

        assertEquals("acc1", state.selectedAccountId)
        assertEquals("acc2", state.selectedTargetAccountId)
    }

    @Test
    fun `applyPreferredAccountIfNew assigns source slot and keeps target distinct`() {
        val state = createState(
            accounts = listOf(account1, account2),
            draft = QuickAddTransactionDraft(
                selectedType = TransactionType.TRANSFER,
                amountText = "100",
                selectedDateTime = 1_764_000_000_000L,
                selectedAccountId = "acc1",
                selectedTargetAccountId = "acc2",
            ),
        )

        state.applyPreferredAccountIfNew(preferredAccountId = "acc2", slot = QuickAddAccountSlot.SOURCE)

        assertEquals("acc2", state.selectedAccountId)
        assertEquals("acc1", state.selectedTargetAccountId)
    }

    @Test
    fun `transfer with single account flags missing second account immediately without duplicate error`() {
        val state = createState(accounts = listOf(account1))
        state.selectedType = TransactionType.TRANSFER

        assertTrue(state.isTransferMissingSecondAccount)
        assertNull(state.accountErrorMessage)

        state.submitted = true
        assertNull(state.accountErrorMessage)

        state.accounts = listOf(account1, account2)
        assertFalse(state.isTransferMissingSecondAccount)
    }

    @Test
    fun `applyPreferredCategoryIfNew selects newly created category according to its type`() {
        val state = createState()
        val newExpense = Category(id = "cat_new_exp", name = "Спорт", type = CategoryType.EXPENSE, iconRes = "ic_sport")
        val newIncome = Category(id = "cat_new_inc", name = "Кэшбэк", type = CategoryType.INCOME, iconRes = "ic_cashback")

        state.categories = state.categories + newExpense
        state.applyPreferredCategoryIfNew("cat_new_exp")
        assertEquals("cat_new_exp", state.selectedExpenseCategoryId)

        state.categories = state.categories + newIncome
        state.applyPreferredCategoryIfNew("cat_new_inc")
        assertEquals("cat_new_inc", state.selectedIncomeCategoryId)
    }
}
