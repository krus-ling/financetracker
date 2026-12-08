package com.example.financetracker.feature.analytics.di

import com.example.financetracker.feature.analytics.presentation.AnalyticsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val analyticsModule = module {
    viewModel {
        AnalyticsViewModel(
            transactionRepository = get(),
            categoryRepository = get(),
            defaultDispatcher = get(named("default")),
        )
    }
}