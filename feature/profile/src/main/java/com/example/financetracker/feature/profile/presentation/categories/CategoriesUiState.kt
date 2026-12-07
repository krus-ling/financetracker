package com.example.financetracker.feature.profile.presentation.categories

import androidx.compose.runtime.Immutable
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.uikit.error.UiError

@Immutable
data class CategoriesUiState(
    val isLoading: Boolean = true,
    val categories: List<Category> = emptyList(),
    val error: UiError? = null
)