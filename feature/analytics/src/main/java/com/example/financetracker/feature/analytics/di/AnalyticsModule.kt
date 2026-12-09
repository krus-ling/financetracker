package com.example.financetracker.feature.analytics.di

import com.example.financetracker.feature.analytics.presentation.AnalyticsViewModel
import com.example.financetracker.feature.analytics.presentation.categorydetail.CategoryAnalyticsViewModel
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

    viewModel { params ->
        CategoryAnalyticsViewModel(
            categoryId = params.get(0),
            periodType = params.get(1),
            periodStartDate = params.get(2),
            periodEndDate = params.get(3),
            transactionRepository = get(),
            categoryRepository = get(),
            accountRepository = get(),
            defaultDispatcher = get(named("default")),
        )
    }
}