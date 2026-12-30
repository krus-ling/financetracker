package ru.krusling.limito.core.model

/**
 * Состояние проверки и загрузки обновления приложения из магазина.
 */
sealed interface AppUpdateState {

    /** Баннер обновления скрыт. */
    data object Hidden : AppUpdateState

    /** Доступна новая версия с кодом [availableVersionCode]. */
    data class Available(val availableVersionCode: Long) : AppUpdateState

    /** Выполняется фоновая загрузка; `null` означает подготовку без известного процента. */
    data class Downloading(val progressPercent: Int?) : AppUpdateState

    /** Обновление скачано и готово к установке с перезапуском. */
    data object ReadyToInstall : AppUpdateState
}
