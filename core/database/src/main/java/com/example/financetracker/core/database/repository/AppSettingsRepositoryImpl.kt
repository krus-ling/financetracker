package com.example.financetracker.core.database.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.financetracker.core.database.preferences.appPreferencesDataStore
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.repository.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Хранит пользовательские настройки приложения в DataStore Preferences
 */
class AppSettingsRepositoryImpl(
    private val context: Context
) : AppSettingsRepository {

    override fun observeSettings(): Flow<AppSettings> =
        context.appPreferencesDataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .map { prefs ->
                val mode = prefs[KEY_THEME_MODE]
                    ?.let { name -> AppThemeMode.entries.firstOrNull { it.name == name } }
                    ?: AppThemeMode.SYSTEM
                AppSettings(
                    themeMode = mode,
                    hideBalanceOnLaunch = prefs[KEY_HIDE_BALANCE_ON_LAUNCH] ?: false
                )
            }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    override suspend fun setHideBalanceOnLaunch(hide: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[KEY_HIDE_BALANCE_ON_LAUNCH] = hide
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val KEY_HIDE_BALANCE_ON_LAUNCH = booleanPreferencesKey("hide_balance_on_launch")
    }
}