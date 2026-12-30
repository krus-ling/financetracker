package ru.krusling.limito.core.database.di

import ru.krusling.limito.core.database.AppDatabase
import ru.krusling.limito.core.database.preferences.SeedPreferences
import ru.krusling.limito.core.database.repository.AccountRepositoryImpl
import ru.krusling.limito.core.database.repository.AppSettingsRepositoryImpl
import ru.krusling.limito.core.database.repository.BackupRestoreRepositoryImpl
import ru.krusling.limito.core.database.repository.CategoryRepositoryImpl
import ru.krusling.limito.core.database.repository.FastInputHistoryRepositoryImpl
import ru.krusling.limito.core.database.repository.KeywordRepositoryImpl
import ru.krusling.limito.core.database.repository.TransactionRepositoryImpl
import ru.krusling.limito.core.model.repository.AccountRepository
import ru.krusling.limito.core.model.repository.AppSettingsRepository
import ru.krusling.limito.core.model.repository.BackupRestoreRepository
import ru.krusling.limito.core.model.repository.CategoryRepository
import ru.krusling.limito.core.model.repository.FastInputHistoryRepository
import ru.krusling.limito.core.model.repository.KeywordRepository
import ru.krusling.limito.core.model.repository.TransactionRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    // Единственный экземпляр бд на все приложение
    single { AppDatabase.buildDatabase(androidContext()) }

    // Хранилище настроек сидирования
    single { SeedPreferences(androidContext()) }

    // Предоставление dao через базу
    single { get<AppDatabase>().accountDao() }
    single { get<AppDatabase>().categoryDao() }
    single { get<AppDatabase>().transactionDao() }
    single { get<AppDatabase>().keywordDao() }

    // Репозитории
    single<AccountRepository> {
        AccountRepositoryImpl(
            accountDao = get(),
            transactionDao = get(),
            appDatabase = get()
        )
    }
    single<TransactionRepository> {
        TransactionRepositoryImpl(
            appDatabase = get(),
            transactionDao = get(),
            accountDao = get()
        )
    }
    single<CategoryRepository> {
        CategoryRepositoryImpl(
            appDatabase = get(),
            categoryDao = get(),
            transactionDao = get(),
            seedPreferences = get()
        )
    }
    single<KeywordRepository> {
        KeywordRepositoryImpl(
            keywordDao = get()
        )
    }
    single<FastInputHistoryRepository> {
        FastInputHistoryRepositoryImpl(
            context = androidContext()
        )
    }
    single<AppSettingsRepository> {
        AppSettingsRepositoryImpl(context = androidContext())
    }
    single<BackupRestoreRepository> {
        BackupRestoreRepositoryImpl(
            appDatabase = get(),
            accountDao = get(),
            categoryDao = get(),
            transactionDao = get(),
            appSettingsRepository = get(),
            seedPreferences = get(),
        )
    }
}