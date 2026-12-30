package ru.krusling.limito.update

import android.app.Activity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import kotlinx.coroutines.flow.StateFlow
import ru.krusling.limito.core.model.AppUpdateState

/**
 * Контракт проверки и установки обновлений приложения для конкретного магазина.
 */
interface AppUpdateController {
    val state: StateFlow<AppUpdateState>

    /** Подписывается на статусы магазина и проверяет наличие новой версии. */
    fun start(
        activity: Activity,
        playUpdateLauncher: ActivityResultLauncher<IntentSenderRequest>,
    )

    /** Снимает подписки жизненного цикла, чтобы не утекал контекст Activity. */
    fun stop()

    /** Обрабатывает результат системного окна обновления Google Play. */
    fun onPlayUpdateActivityResult(resultCode: Int)

    /** Запускает сценарий загрузки обновления. */
    fun requestUpdate(
        activity: Activity,
        playUpdateLauncher: ActivityResultLauncher<IntentSenderRequest>,
    )

    /** Завершает установку скачанного обновления с перезапуском приложения. */
    fun completeUpdate()

    /** Скрывает баннер для текущей доступной версии. */
    fun dismissUpdate()
}

/**
 * Чистые правила отображения и расчёта прогресса обновлений.
 */
object AppUpdatePolicy {

    /**
     * Возвращает `true`, если обновление с кодом [availableVersionCode] можно показать
     * пользователю (оно валидно и ещё не было скрыто).
     */
    fun shouldShowAvailable(
        availableVersionCode: Long,
        dismissedVersionCode: Long,
    ): Boolean = availableVersionCode > 0L && availableVersionCode > dismissedVersionCode

    /**
     * Вычисляет процент загрузки `0..100` без деления на ноль и переполнения `Long`.
     * Возвращает `null`, если общий размер загрузки ещё неизвестен.
     */
    fun computeProgressPercent(
        bytesDownloaded: Long,
        totalBytesToDownload: Long,
    ): Int? {
        if (totalBytesToDownload <= 0L || bytesDownloaded < 0L) return null
        if (bytesDownloaded >= totalBytesToDownload) return 100
        return ((bytesDownloaded.toDouble() / totalBytesToDownload.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)
    }
}
