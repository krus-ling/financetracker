package com.example.financetracker.core.uikit.util

import com.example.financetracker.core.model.Account

/**
 * Форматирует отображаемое имя счета с учетом его статуса:
 * активный, в корзине, окончательно удаленный со снимком имени или без него.
 */
fun formatTransactionAccountName(
    account: Account?,
    nameSnapshot: String? = null
): String = when {
    account != null && !account.isDeleted -> account.name
    account != null && account.isDeleted -> "${account.name} (в корзине)"
    !nameSnapshot.isNullOrBlank() -> "$nameSnapshot (удален)"
    else -> "Удаленный счет"
}