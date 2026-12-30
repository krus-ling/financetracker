package ru.krusling.limito

import android.app.Application
import ru.krusling.limito.core.database.di.databaseModule
import ru.krusling.limito.di.appUpdateModule
import ru.krusling.limito.di.dispatchersModule
import ru.krusling.limito.feature.analytics.di.analyticsModule
import ru.krusling.limito.feature.home.di.homeModule
import ru.krusling.limito.feature.profile.di.profileModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class FinanceApp : Application() {
    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@FinanceApp)
            modules(
                databaseModule,
                homeModule,
                dispatchersModule,
                appUpdateModule,
                profileModule,
                analyticsModule
            )
        }
    }
}