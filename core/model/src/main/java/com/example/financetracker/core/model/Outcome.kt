package com.example.financetracker.core.model

/**
 * Типизированный результат с явной обработкой доменных ошибок без исключений.
 */
sealed interface Outcome<out E, out D> {
    data class Success<out D>(val data: D) : Outcome<Nothing, D>
    data class Failure<out E>(val error: E) : Outcome<E, Nothing>
}

inline fun <E, D> Outcome<E, D>.onSuccess(action: (D) -> Unit) : Outcome<E, D> {
    if (this is Outcome.Success) action(data)
    return this
}

inline fun <E, D> Outcome<E, D>.onFailure(action: (E) -> Unit) : Outcome<E, D> {
    if (this is Outcome.Failure) action(error)
    return this
}