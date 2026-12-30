package ru.krusling.limito.feature.profile.presentation.categories

import ru.krusling.limito.core.model.Category
import ru.krusling.limito.core.uikit.error.UiError

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val categories: List<Category> = emptyList(),
    val error: UiError? = null
)