package ru.krusling.limito.core.model

enum class AppThemeMode { SYSTEM, LIGHT, DARK }

/** Режим ввода операции при коротком нажатии на кнопку «+». */
enum class QuickAddDefaultMode { MANUAL, FAST_TEXT, VOICE }

/**
 * Настройки приложения.
 *
 * @property quickAddDefaultMode Режим ввода при коротком нажатии на «+».
 * @property quickAddLongPressVoice Разрешает запуск голосового ввода при удержании «+».
 * @property dismissedUpdateVersionCode Код версии обновления, для которого пользователь скрыл баннер.
 */
data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val hideBalanceOnLaunch: Boolean = false,
    val quickAddDefaultMode: QuickAddDefaultMode = QuickAddDefaultMode.MANUAL,
    val quickAddLongPressVoice: Boolean = true,
    val userName: String = "",
    val userAvatarPath: String? = null,
    val dismissedUpdateVersionCode: Long = 0L,
) {
    companion object {
        const val MAX_USER_NAME_LENGTH = 32
    }
}