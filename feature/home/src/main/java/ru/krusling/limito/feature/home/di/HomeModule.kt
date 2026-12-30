package ru.krusling.limito.feature.home.di

import ru.krusling.limito.feature.home.data.ai.OnDeviceBertEmbedder
import ru.krusling.limito.feature.home.domain.parser.ai.TextEmbedder
import ru.krusling.limito.feature.home.presentation.home.HomeViewModel
import ru.krusling.limito.feature.home.presentation.accountdetail.AccountDetailViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val homeModule = module {
    // Синглтон On-Device нейросети rubert-mini-retriever-int8
    single<TextEmbedder> {
        OnDeviceBertEmbedder(
            context = androidContext(),
            ioDispatcher = get(named("io")),
        )
    }

    viewModel {
        HomeViewModel(
            accountRepository = get(),
            transactionRepository = get(),
            categoryRepository = get(),
            keywordRepository = get(),
            fastInputHistoryRepository = get(),
            textEmbedder = get(),
            savedStateHandle = get(),
            ioDispatcher = get(named("io")),
            defaultDispatcher = get(named("default")),
            appSettingsRepository = get()
        )
    }

    viewModel { (accountId: String) ->
        AccountDetailViewModel(
            accountId = accountId,
            accountRepository = get(),
            transactionRepository = get(),
            categoryRepository = get(),
            defaultDispatcher = get(named("default")),
        )
    }
}