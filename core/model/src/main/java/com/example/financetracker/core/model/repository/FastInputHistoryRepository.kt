package com.example.financetracker.core.model.repository

import kotlinx.coroutines.flow.Flow

/**
 * Репозиторий истории последних фраз быстрого ввода операций.
 */
interface FastInputHistoryRepository {

    /** Возвращает поток последних уникальных фраз (от самой новой к старой). */
    fun observeRecentPhrases(): Flow<List<String>>

    /** Добавляет [phrase] в начало истории с регистронезависимой дедупликацией и лимитом. */
    suspend fun addPhrase(phrase: String)

    /** Полностью очищает сохранённую историю фраз. */
    suspend fun clearHistory()
}