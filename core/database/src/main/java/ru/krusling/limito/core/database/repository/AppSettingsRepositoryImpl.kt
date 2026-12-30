package ru.krusling.limito.core.database.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import ru.krusling.limito.core.database.preferences.appPreferencesDataStore
import ru.krusling.limito.core.model.AppSettings
import ru.krusling.limito.core.model.AppThemeMode
import ru.krusling.limito.core.model.QuickAddDefaultMode
import ru.krusling.limito.core.model.repository.AppSettingsRepository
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
                val quickAddMode = prefs[KEY_QUICK_ADD_DEFAULT_MODE]
                    ?.let { name -> QuickAddDefaultMode.entries.firstOrNull { it.name == name } }
                    ?: QuickAddDefaultMode.MANUAL
                AppSettings(
                    themeMode = mode,
                    hideBalanceOnLaunch = prefs[KEY_HIDE_BALANCE_ON_LAUNCH] ?: false,
                    quickAddDefaultMode = quickAddMode,
                    quickAddLongPressVoice = prefs[KEY_QUICK_ADD_LONG_PRESS_VOICE] ?: true,
                    userName = prefs[KEY_USER_NAME].orEmpty(),
                    userAvatarPath = prefs[KEY_USER_AVATAR_PATH]?.takeIf { it.isNotBlank() },
                    dismissedUpdateVersionCode = prefs[KEY_DISMISSED_UPDATE_VERSION_CODE] ?: 0L,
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

    override suspend fun setQuickAddDefaultMode(mode: QuickAddDefaultMode) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[KEY_QUICK_ADD_DEFAULT_MODE] = mode.name
        }
    }

    override suspend fun setQuickAddLongPressVoice(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[KEY_QUICK_ADD_LONG_PRESS_VOICE] = enabled
        }
    }

    override suspend fun updateUserProfile(name: String, avatarPath: String?) {
        context.appPreferencesDataStore.edit { prefs ->
            val normalizedName = name.trim().take(AppSettings.MAX_USER_NAME_LENGTH)

            if (normalizedName.isEmpty()) {
                prefs.remove(KEY_USER_NAME)
            } else {
                prefs[KEY_USER_NAME] = normalizedName
            }

            if (avatarPath.isNullOrBlank()) {
                prefs.remove(KEY_USER_AVATAR_PATH)
            } else {
                prefs[KEY_USER_AVATAR_PATH] = avatarPath
            }
        }
    }

    override suspend fun setDismissedUpdateVersionCode(versionCode: Long) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[KEY_DISMISSED_UPDATE_VERSION_CODE] = versionCode.coerceAtLeast(0L)
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val KEY_HIDE_BALANCE_ON_LAUNCH = booleanPreferencesKey("hide_balance_on_launch")
        val KEY_QUICK_ADD_DEFAULT_MODE = stringPreferencesKey("quick_add_default_mode")
        val KEY_QUICK_ADD_LONG_PRESS_VOICE = booleanPreferencesKey("quick_add_long_press_voice")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_AVATAR_PATH = stringPreferencesKey("user_avatar_path")
        val KEY_DISMISSED_UPDATE_VERSION_CODE = longPreferencesKey("dismissed_update_version_code")
    }
}