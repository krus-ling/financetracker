package ru.krusling.limito.feature.profile.di

import ru.krusling.limito.feature.profile.data.export.AndroidExportFileReader
import ru.krusling.limito.feature.profile.data.export.AndroidExportFileWriter
import ru.krusling.limito.feature.profile.data.profile.AndroidUserAvatarStorage
import ru.krusling.limito.feature.profile.domain.export.CsvTransactionExporter
import ru.krusling.limito.feature.profile.domain.export.ExportFileReader
import ru.krusling.limito.feature.profile.domain.export.ExportFileWriter
import ru.krusling.limito.feature.profile.domain.export.JsonBackupExporter
import ru.krusling.limito.feature.profile.domain.export.JsonBackupImporter
import ru.krusling.limito.feature.profile.domain.profile.UserAvatarStorage
import ru.krusling.limito.feature.profile.presentation.accounts.AccountsViewModel
import ru.krusling.limito.feature.profile.presentation.categories.CategoriesViewModel
import ru.krusling.limito.feature.profile.presentation.export.DataExportViewModel
import ru.krusling.limito.feature.profile.presentation.monthlylimits.MonthlyLimitsViewModel
import ru.krusling.limito.feature.profile.presentation.profile.ProfileViewModel
import ru.krusling.limito.feature.profile.presentation.trash.TrashViewModel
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