package com.example.financetracker.feature.home.testing

import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.model.repository.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Хранит настройки приложения в памяти для тестов ViewModel. */
class FakeAppSettingsRepository : AppSettingsRepository {

    private val settings = MutableStateFlow(AppSettings())

    override fun observeSettings(): Flow<AppSettings> =
        settings.asStateFlow()

    override suspend fun setThemeMode(mode: AppThemeMode) {
        settings.update { it.copy(themeMode = mode) }
    }

    override suspend fun setHideBalanceOnLaunch(hide: Boolean) {
        settings.update { it.copy(hideBalanceOnLaunch = hide) }
    }

    override suspend fun setQuickAddDefaultMode(mode: QuickAddDefaultMode) {
        settings.update { it.copy(quickAddDefaultMode = mode) }
    }

    override suspend fun setQuickAddLongPressVoice(enabled: Boolean) {
        settings.update { it.copy(quickAddLongPressVoice = enabled) }
    }

    override suspend fun updateUserProfile(name: String, avatarPath: String?) {
        settings.update {
            it.copy(
                userName = name.trim().take(AppSettings.MAX_USER_NAME_LENGTH),
                userAvatarPath = avatarPath?.takeIf { path -> path.isNotBlank() },
            )
        }
    }
}