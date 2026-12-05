package com.example.financetracker.core.database.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.financetracker.core.model.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences"
)

class UserPreferencesRepositoryImpl(
    private val context: Context
) : UserPreferencesRepository {

    private val dataStore: DataStore<Preferences>
        get() = context.userPreferencesDataStore

    override val isBalanceHidden: Flow<Boolean> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs[KEY_BALANCE_HIDDEN] ?: false }

    override suspend fun setBalanceHidden(hidden: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BALANCE_HIDDEN] = hidden
        }
    }

    private companion object {
        val KEY_BALANCE_HIDDEN = booleanPreferencesKey("is_balance_hidden")
    }

}