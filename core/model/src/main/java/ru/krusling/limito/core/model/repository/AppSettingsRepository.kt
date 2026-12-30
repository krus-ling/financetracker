package ru.krusling.limito.core.model.repository

import ru.krusling.limito.core.model.AppSettings
import ru.krusling.limito.core.model.AppThemeMode
import ru.krusling.limito.core.model.QuickAddDefaultMode
import kotlinx.coroutines.flow.Flow

interface AppSettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setHideBalanceOnLaunch(hide: Boolean)

    /** Задаёт режим ввода операции при коротком нажатии на «+». */
    suspend fun setQuickAddDefaultMode(mode: QuickAddDefaultMode)

    /** Включает или отключает голосовой ввод при удержании «+». */
    suspend fun setQuickAddLongPressVoice(enabled: Boolean)

    /** Атомарно обновляет локальное имя пользователя и путь к файлу аватара. */
    suspend fun updateUserProfile(name: String, avatarPath: String?)

    /** Сохраняет код версии обновления, для которого пользователь закрыл баннер. */
    suspend fun setDismissedUpdateVersionCode(versionCode: Long)
}