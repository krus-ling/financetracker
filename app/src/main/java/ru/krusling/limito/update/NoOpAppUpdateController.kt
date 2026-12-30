package ru.krusling.limito.update

import android.app.Activity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.krusling.limito.core.model.AppUpdateState

/**
 * Заглушка для сборок без SDK магазина (`standalone`, `galaxyStore`).
 */
class NoOpAppUpdateController : AppUpdateController {
    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Hidden)
    override val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    override fun start(
        activity: Activity,
        playUpdateLauncher: ActivityResultLauncher<IntentSenderRequest>,
    ) = Unit

    override fun stop() = Unit

    override fun onPlayUpdateActivityResult(resultCode: Int) = Unit

    override fun requestUpdate(
        activity: Activity,
        playUpdateLauncher: ActivityResultLauncher<IntentSenderRequest>,
    ) = Unit

    override fun completeUpdate() = Unit

    override fun dismissUpdate() = Unit
}
