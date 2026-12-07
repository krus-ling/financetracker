package com.example.financetracker.feature.profile.di

import com.example.financetracker.feature.profile.presentation.categories.CategoriesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val profileModule = module {
    viewModel {
        CategoriesViewModel(
            categoryRepository = get(),
        )
    }
}