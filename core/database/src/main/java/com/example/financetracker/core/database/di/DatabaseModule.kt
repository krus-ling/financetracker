package com.example.financetracker.core.database.di

import com.example.financetracker.core.database.AppDatabase
import com.example.financetracker.core.database.repository.AccountRepositoryImpl
import com.example.financetracker.core.database.repository.CategoryRepositoryImpl
import com.example.financetracker.core.database.repository.KeywordRepositoryImpl
import com.example.financetracker.core.database.repository.TransactionRepositoryImpl
import com.example.financetracker.core.database.repository.UserPreferencesRepositoryImpl
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.KeywordRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.repository.UserPreferencesRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    // Единственный экземпляр бд на все приложение
    single { AppDatabase.buildDatabase(androidContext()) }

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
            categoryDao = get()
        )
    }
    single<KeywordRepository> {
        KeywordRepositoryImpl(
            keywordDao = get()
        )
    }
    single<UserPreferencesRepository> {
        UserPreferencesRepositoryImpl(
            context = androidContext()
        )
    }
}