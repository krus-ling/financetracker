package com.example.financetracker.core.uikit.error

import androidx.annotation.StringRes
import com.example.financetracker.core.model.TransactionError
import com.example.financetracker.core.uikit.R

/**
 * Типизированные ошибки пользовательского интерфейса.
 * Тексты хранятся в строковых ресурсах и разрешаются на уровне Compose UI.
 */
sealed interface UiError {
    data object InvalidAmount : UiError
    data object AccountRequired : UiError
    data object SourceAccountUnavailable : UiError
    data object TargetAccountRequired : UiError
    data object TargetAccountUnavailable : UiError
    data object SameAccountTransfer : UiError
    data object TransactionNotFound : UiError
    data object TransactionAlreadyDeleted : UiError
    data object RestoreTransactionFailed : UiError
    data object UnknownError : UiError
}

fun TransactionError.toUiError(): UiError = when (this) {
    TransactionError.InvalidAmount -> UiError.InvalidAmount
    TransactionError.SourceAccountUnavailable -> UiError.SourceAccountUnavailable
    TransactionError.TargetAccountUnavailable -> UiError.TargetAccountUnavailable
    TransactionError.SameAccountTransfer -> UiError.SameAccountTransfer
    TransactionError.NotFound -> UiError.TransactionNotFound
    TransactionError.AlreadyDeleted -> UiError.TransactionAlreadyDeleted
    TransactionError.CannotRestoreHidden -> UiError.RestoreTransactionFailed
}

@StringRes
fun UiError.toMessage(): Int = when (this) {
    UiError.InvalidAmount -> R.string.error_invalid_amount
    UiError.AccountRequired -> R.string.error_account_required
    UiError.SourceAccountUnavailable -> R.string.error_source_account_unavailable
    UiError.TargetAccountRequired -> R.string.error_target_account_required
    UiError.TargetAccountUnavailable -> R.string.error_target_account_unavailable
    UiError.SameAccountTransfer -> R.string.error_same_account_transfer
    UiError.TransactionNotFound -> R.string.error_transaction_not_found
    UiError.TransactionAlreadyDeleted -> R.string.error_transaction_already_deleted
    UiError.RestoreTransactionFailed -> R.string.error_restore_transaction_failed
    UiError.UnknownError -> R.string.error_unknown
}