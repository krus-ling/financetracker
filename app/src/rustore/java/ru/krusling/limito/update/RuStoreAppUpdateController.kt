package ru.krusling.limito.update

import android.app.Activity
import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.krusling.limito.core.model.AppUpdateState
import ru.krusling.limito.core.model.repository.AppSettingsRepository
import ru.rustore.sdk.appupdate.listener.InstallStateUpdateListener
import ru.rustore.sdk.appupdate.manager.RuStoreAppUpdateManager
import ru.rustore.sdk.appupdate.manager.factory.RuStoreAppUpdateManagerFactory
import ru.rustore.sdk.appupdate.model.AppUpdateInfo
import ru.rustore.sdk.appupdate.model.AppUpdateOptions
import ru.rustore.sdk.appupdate.model.AppUpdateType
import ru.rustore.sdk.appupdate.model.InstallStatus
import ru.rustore.sdk.appupdate.model.UpdateAvailability

/**
 * Реализация гибких обновлений через RuStore App Update SDK (IPC с приложением RuStore).
 */
class RuStoreAppUpdateController(
    context: Context,
    private val appSettingsRepository: AppSettingsRepository,
    ioDispatcher: CoroutineDispatcher,
) : AppUpdateController {

    private val appUpdateManager: RuStoreAppUpdateManager =
        RuStoreAppUpdateManagerFactory.create(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Hidden)
    override val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    @Volatile
    private var dismissedVersionCode: Long = 0L

    @Volatile
    private var cachedUpdateInfo: AppUpdateInfo? = null

    private var settingsJob: Job? = null
    private var isListenerRegistered = false

    private val installStateListener = InstallStateUpdateListener { installState ->
        when (installState.installStatus) {
            InstallStatus.PENDING -> {
                _state.value = AppUpdateState.Downloading(progressPercent = null)
            }
            InstallStatus.DOWNLOADING -> {
                val percent = AppUpdatePolicy.computeProgressPercent(
                    bytesDownloaded = installState.bytesDownloaded,
                    totalBytesToDownload = installState.totalBytesToDownload,
                )
                _state.value = AppUpdateState.Downloading(progressPercent = percent)
            }
            InstallStatus.DOWNLOADED -> {
                _state.value = AppUpdateState.ReadyToInstall
            }
            InstallStatus.FAILED -> {
                _state.value = AppUpdateState.Hidden
                checkForUpdates()
            }
            else -> Unit
        }
    }

    override fun start(
        activity: Activity,
        playUpdateLauncher: ActivityResultLauncher<IntentSenderRequest>,
    ) {
        if (settingsJob == null) {
            settingsJob = scope.launch {
                appSettingsRepository.observeSettings()
                    .map { it.dismissedUpdateVersionCode }
                    .distinctUntilChanged()
                    .catch { emit(0L) }
                    .collect { dismissed ->
                        dismissedVersionCode = dismissed
                        val current = _state.value
                        if (current is AppUpdateState.Available &&
                            !AppUpdatePolicy.shouldShowAvailable(current.availableVersionCode, dismissed)
                        ) {
                            _state.value = AppUpdateState.Hidden
                        }
                    }
            }
        }
        if (!isListenerRegistered) {
            runCatching {
                appUpdateManager.registerListener(installStateListener)
                isListenerRegistered = true
            }
        }
        checkForUpdates()
    }

    override fun stop() {
        if (isListenerRegistered) {
            runCatching { appUpdateManager.unregisterListener(installStateListener) }
            isListenerRegistered = false
        }
        settingsJob?.cancel()
        settingsJob = null
    }

    override fun onPlayUpdateActivityResult(resultCode: Int) = Unit

    override fun requestUpdate(
        activity: Activity,
        playUpdateLauncher: ActivityResultLauncher<IntentSenderRequest>,
    ) {
        val info = cachedUpdateInfo
        if (info == null) {
            checkForUpdates()
            return
        }
        // В RuStore SDK объект AppUpdateInfo одноразовый — очищаем сразу перед запуском flow.
        cachedUpdateInfo = null
        val options = AppUpdateOptions.Builder()
            .appUpdateType(AppUpdateType.FLEXIBLE)
            .build()
        runCatching {
            appUpdateManager.startUpdateFlow(info, options)
                .addOnSuccessListener { resultCode ->
                    if (resultCode != Activity.RESULT_OK) {
                        checkForUpdates()
                    }
                }
                .addOnFailureListener {
                    checkForUpdates()
                }
        }.onFailure {
            checkForUpdates()
        }
    }

    override fun completeUpdate() {
        val options = AppUpdateOptions.Builder()
            .appUpdateType(AppUpdateType.FLEXIBLE)
            .build()
        runCatching {
            appUpdateManager.completeUpdate(options)
                .addOnFailureListener {
                    _state.value = AppUpdateState.Hidden
                }
        }.onFailure {
            _state.value = AppUpdateState.Hidden
        }
    }

    override fun dismissUpdate() {
        val current = _state.value
        val versionCode = (current as? AppUpdateState.Available)?.availableVersionCode ?: return
        dismissedVersionCode = versionCode
        _state.value = AppUpdateState.Hidden
        scope.launch {
            try {
                appSettingsRepository.setDismissedUpdateVersionCode(versionCode)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Баннер уже скрыт в текущей сессии; не роняем приложение из-за ошибки записи.
            }
        }
    }

    private fun checkForUpdates() {
        runCatching {
            appUpdateManager.getAppUpdateInfo()
                .addOnSuccessListener { info ->
                    handleUpdateInfo(info)
                }
                .addOnFailureListener {
                    if (_state.value !is AppUpdateState.Downloading &&
                        _state.value !is AppUpdateState.ReadyToInstall
                    ) {
                        _state.value = AppUpdateState.Hidden
                    }
                }
        }.onFailure {
            if (_state.value !is AppUpdateState.Downloading &&
                _state.value !is AppUpdateState.ReadyToInstall
            ) {
                _state.value = AppUpdateState.Hidden
            }
        }
    }

    private fun handleUpdateInfo(info: AppUpdateInfo) {
        if (info.installStatus == InstallStatus.DOWNLOADED) {
            cachedUpdateInfo = null
            _state.value = AppUpdateState.ReadyToInstall
            return
        }
        if (info.installStatus == InstallStatus.DOWNLOADING ||
            info.installStatus == InstallStatus.PENDING
        ) {
            return
        }
        val availableVersion = info.availableVersionCode
        val canUpdate = info.updateAvailability == UpdateAvailability.UPDATE_AVAILABLE &&
            AppUpdatePolicy.shouldShowAvailable(availableVersion, dismissedVersionCode)
        if (canUpdate) {
            cachedUpdateInfo = info
            _state.value = AppUpdateState.Available(availableVersionCode = availableVersion)
        } else {
            cachedUpdateInfo = null
            _state.value = AppUpdateState.Hidden
        }
    }
}
