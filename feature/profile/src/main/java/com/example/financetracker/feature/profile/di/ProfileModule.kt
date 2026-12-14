package com.example.financetracker.feature.profile.di

import com.example.financetracker.feature.profile.presentation.categories.CategoriesViewModel
import com.example.financetracker.feature.profile.presentation.monthlylimits.MonthlyLimitsViewModel
import com.example.financetracker.feature.profile.presentation.trash.TrashViewModel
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
}