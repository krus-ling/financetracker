package ru.krusling.limito.di

import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.module
import ru.krusling.limito.update.AppUpdateController
import ru.krusling.limito.update.createStoreAppUpdateController

val appUpdateModule = module {
    single<AppUpdateController> {
        createStoreAppUpdateController(
            context = androidContext(),
            appSettingsRepository = get(),
            ioDispatcher = get(named("io")),
        )
    }
}
