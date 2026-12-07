package com.example.financetracker.core.model

/**
 * Ожидаемые бизнес-ошибки при создании, изменении и удалении операций.
 */
sealed interface TransactionError {
    data object InvalidAmount : TransactionError
    data object SourceAccountUnavailable : TransactionError
    data object TargetAccountUnavailable : TransactionError
    data object SameAccountTransfer : TransactionError
    data object NotFound : TransactionError
    data object AlreadyDeleted : TransactionError
    data object CannotRestoreHidden : TransactionError
}