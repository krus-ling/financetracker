package com.example.financetracker.core.database.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_preferences")

/**
 * Хранилище настроек и флагов первичной инициализации (сидирования) базы данных.
 */
class SeedPreferences(private val context: Context) {

    /**
     * Поток с текущей сохранённой версией сидирования категорий (по умолчанию `0`).
     */
    val seedVersionFlow: Flow<Int> = context.appPreferencesDataStore.data.map { preferences ->
        preferences[KEY_SEED_VERSION] ?: 0
    }

    /**
     * Обновляет версию сидирования категорий до указанного значения [version].
     */
    suspend fun setSeedVersion(version: Int) {
        context.appPreferencesDataStore.edit { preferences ->
            preferences[KEY_SEED_VERSION] = version
        }
    }

    companion object {
        /** Текущая версия структуры и набора категорий по умолчанию. */
        const val CURRENT_SEED_VERSION = 4

        private val KEY_SEED_VERSION = intPreferencesKey("default_categories_seed_version")
    }
}