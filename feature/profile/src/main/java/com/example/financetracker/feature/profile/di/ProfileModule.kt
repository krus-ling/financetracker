package com.example.financetracker.feature.profile.di

import com.example.financetracker.feature.profile.data.export.AndroidExportFileReader
import com.example.financetracker.feature.profile.data.export.AndroidExportFileWriter
import com.example.financetracker.feature.profile.data.profile.AndroidUserAvatarStorage
import com.example.financetracker.feature.profile.domain.export.CsvTransactionExporter
import com.example.financetracker.feature.profile.domain.export.ExportFileReader
import com.example.financetracker.feature.profile.domain.export.ExportFileWriter
import com.example.financetracker.feature.profile.domain.export.JsonBackupExporter
import com.example.financetracker.feature.profile.domain.export.JsonBackupImporter
import com.example.financetracker.feature.profile.domain.profile.UserAvatarStorage
import com.example.financetracker.feature.profile.presentation.accounts.AccountsViewModel
import com.example.financetracker.feature.profile.presentation.categories.CategoriesViewModel
import com.example.financetracker.feature.profile.presentation.export.DataExportViewModel
import com.example.financetracker.feature.profile.presentation.monthlylimits.MonthlyLimitsViewModel
import com.example.financetracker.feature.profile.presentation.profile.ProfileViewModel
import com.example.financetracker.feature.profile.presentation.trash.TrashViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val profileModule = module {
    viewModel {
        CategoriesViewModel(
            categoryRepository = get(),
        )
    }

    viewModel {
        TrashViewModel(
            accountRepository = get(),
            transactionRepository = get(),
            categoryRepository = get(),
        )
    }

    viewModel {
        MonthlyLimitsViewModel(
            categoryRepository = get(),
            transactionRepository = get(),
            defaultDispatcher = get(named("default")),
        )
    }

    viewModel {
        ProfileViewModel(
            accountRepository = get(),
            transactionRepository = get(),
            categoryRepository = get(),
            appSettingsRepository = get(),
            userAvatarStorage = get(),
        )
    }

    viewModel {
        AccountsViewModel(
            accountRepository = get()
        )
    }

    single<ExportFileWriter> {
        AndroidExportFileWriter(
            context = androidContext(),
            ioDispatcher = get(named("io")),
        )
    }

    single<ExportFileReader> {
        AndroidExportFileReader(
            context = androidContext(),
            ioDispatcher = get(named("io")),
        )
    }

    factory { CsvTransactionExporter() }
    factory { JsonBackupExporter() }
    factory { JsonBackupImporter() }

    viewModel {
        DataExportViewModel(
            accountRepository = get(),
            categoryRepository = get(),
            transactionRepository = get(),
            appSettingsRepository = get(),
            backupRestoreRepository = get(),
            fileWriter = get(),
            fileReader = get(),
            csvExporter = get(),
            jsonExporter = get(),
            jsonImporter = get(),
            defaultDispatcher = get(named("default")),
        )
    }

    single<UserAvatarStorage> {
        AndroidUserAvatarStorage(
            context = androidContext(),
            ioDispatcher = get(named("io")),
        )
    }

}