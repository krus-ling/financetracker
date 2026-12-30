package com.example.financetracker.core.database.di

import com.example.financetracker.core.database.AppDatabase
import com.example.financetracker.core.database.preferences.SeedPreferences
import com.example.financetracker.core.database.repository.AccountRepositoryImpl
import com.example.financetracker.core.database.repository.AppSettingsRepositoryImpl
import com.example.financetracker.core.database.repository.BackupRestoreRepositoryImpl
import com.example.financetracker.core.database.repository.CategoryRepositoryImpl
import com.example.financetracker.core.database.repository.FastInputHistoryRepositoryImpl
import com.example.financetracker.core.database.repository.KeywordRepositoryImpl
import com.example.financetracker.core.database.repository.TransactionRepositoryImpl
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.AppSettingsRepository
import com.example.financetracker.core.model.repository.BackupRestoreRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.FastInputHistoryRepository
import com.example.financetracker.core.model.repository.KeywordRepository
import com.example.financetracker.core.model.repository.TransactionRepository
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