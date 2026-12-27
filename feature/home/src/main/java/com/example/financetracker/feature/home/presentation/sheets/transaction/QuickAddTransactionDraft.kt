package com.example.financetracker.feature.home.presentation.sheets.transaction

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.example.financetracker.core.model.TransactionType

/**
 * Слот выбора счёта в форме [QuickAddTransactionSheet], из которого пользователь
 * перешёл к созданию нового счёта.
 */
enum class QuickAddAccountSlot {
    SOURCE,
    TARGET,
}

/**
 * Снимок черновика формы [QuickAddTransactionSheet] для сохранения между
 * поворотами экрана и переходом к созданию нового счёта.
 */
data class QuickAddTransactionDraft(
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val note: String = "",
    val selectedDateTime: Long = 0L,
    val selectedAccountId: String? = null,
    val selectedTargetAccountId: String? = null,
    val selectedExpenseCategoryId: String? = null,
    val selectedIncomeCategoryId: String? = null,
    val submitted: Boolean = false,
    val fastInputText: String = "",
    val lastFastInputText: String = "",
    val isFastInputExpanded: Boolean = false,
    val userChangedCategory: Boolean = false,
    val userChangedAccount: Boolean = false,
    val userChangedTargetAccount: Boolean = false,
    val userChangedDate: Boolean = false,
    val isDateFromFastInput: Boolean = false,
) {
    /** Кодирует черновик в список Bundle-совместимых значений. */
    fun toSaveableList(): List<Any?> = listOf(
        selectedType.name,
        amountText,
        note,
        selectedDateTime,
        selectedAccountId,
        selectedTargetAccountId,
        selectedExpenseCategoryId,
        selectedIncomeCategoryId,
        submitted,
        fastInputText,
        lastFastInputText,
        isFastInputExpanded,
        userChangedCategory,
        userChangedAccount,
        userChangedTargetAccount,
        userChangedDate,
        isDateFromFastInput,
    )

    companion object {
        /** Восстанавливает черновик из списка, созданного [toSaveableList]. */
        fun fromSaveableList(list: List<Any?>): QuickAddTransactionDraft {
            val typeName = list[0] as? String
            val type = TransactionType.entries.find { it.name == typeName } ?: TransactionType.EXPENSE
            return QuickAddTransactionDraft(
                selectedType = type,
                amountText = list[1] as? String ?: "",
                note = list[2] as? String ?: "",
                selectedDateTime = (list[3] as? Long) ?: 0L,
                selectedAccountId = list[4] as? String,
                selectedTargetAccountId = list[5] as? String,
                selectedExpenseCategoryId = list[6] as? String,
                selectedIncomeCategoryId = list[7] as? String,
                submitted = (list[8] as? Boolean) ?: false,
                fastInputText = list[9] as? String ?: "",
                lastFastInputText = list[10] as? String ?: "",
                isFastInputExpanded = (list[11] as? Boolean) ?: false,
                userChangedCategory = (list[12] as? Boolean) ?: false,
                userChangedAccount = (list[13] as? Boolean) ?: false,
                userChangedTargetAccount = (list[14] as? Boolean) ?: false,
                userChangedDate = (list[15] as? Boolean) ?: false,
                isDateFromFastInput = (list[16] as? Boolean) ?: false,
            )
        }

        /** `Saver` для обязательного черновика. */
        val Saver: Saver<QuickAddTransactionDraft, Any> = listSaver(
            save = { it.toSaveableList() },
            restore = { fromSaveableList(it) },
        )

        /** `Saver` для nullable-черновика в `MainScaffold`. */
        val NullableSaver: Saver<QuickAddTransactionDraft?, Any> = Saver(
            save = { draft ->
                if (draft == null) emptyList<Any?>() else ArrayList(draft.toSaveableList())
            },
            restore = { raw ->
                @Suppress("UNCHECKED_CAST")
                val list = raw as? List<Any?> ?: return@Saver null
                if (list.isEmpty()) null else fromSaveableList(list)
            },
        )
    }
}
