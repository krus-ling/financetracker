package ru.krusling.limito.update

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import ru.krusling.limito.core.model.repository.AppSettingsRepository

internal fun createStoreAppUpdateController(
    context: Context,
    appSettingsRepository: AppSettingsRepository,
    ioDispatcher: CoroutineDispatcher,
): AppUpdateController = GooglePlayAppUpdateController(
    context = context,
    appSettingsRepository = appSettingsRepository,
    ioDispatcher = ioDispatcher,
)
