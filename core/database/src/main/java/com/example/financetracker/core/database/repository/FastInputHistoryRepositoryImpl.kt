package com.example.financetracker.core.database.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.financetracker.core.database.preferences.appPreferencesDataStore
import com.example.financetracker.core.model.repository.FastInputHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Реализация [FastInputHistoryRepository] на базе DataStore Preferences (`app_preferences`).
 */
class FastInputHistoryRepositoryImpl(
    private val context: Context
) : FastInputHistoryRepository {

    override fun observeRecentPhrases(): Flow<List<String>> =
        context.appPreferencesDataStore.data.map { prefs ->
            prefs[KEY_PHRASES]
                ?.split('\n')
                ?.filter { it.isNotBlank() }
                .orEmpty()
        }

    override suspend fun addPhrase(phrase: String) {
        val clean = phrase.replace('\n', ' ').replace('\r', ' ').trim()
        if (clean.isBlank()) return
        context.appPreferencesDataStore.edit { prefs ->
            val current = prefs[KEY_PHRASES]
                ?.split('\n')
                ?.filter { it.isNotBlank() }
                .orEmpty()
            val updated = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) })
                .take(MAX_PHRASES)
            prefs[KEY_PHRASES] = updated.joinToString("\n")
        }
    }

    override suspend fun clearHistory() {
        context.appPreferencesDataStore.edit { prefs ->
            prefs.remove(KEY_PHRASES)
        }
    }

    companion object {
        private const val MAX_PHRASES = 6
        private val KEY_PHRASES = stringPreferencesKey("fast_input_recent_phrases")
    }
}