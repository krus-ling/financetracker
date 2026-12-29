package com.example.financetracker.feature.profile.presentation.categories

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.uikit.error.UiError
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CategoriesViewModel(
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    /** Состояние ошибок одиночных асинхронных операций */
    private val _errorState = MutableStateFlow<UiError?>(null)

    /** Единый перехватчик исключений корутин */
    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("CategoriesViewModel", "Unhandled error", throwable)
        _errorState.update { UiError.UnknownError }
    }

    /** Реактивное состояние экрана */
    val uiState: StateFlow<CategoriesUiState> = combine(
        categoryRepository.getAllCategories().catch {
            _errorState.update { UiError.UnknownError }
            emit(emptyList())
        },
        _errorState
    ) { categories, error ->
        CategoriesUiState(
            isLoading = false,
            categories = categories,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoriesUiState(isLoading = true)
    )

    /**
     * Создаёт новую категорию.
     */
    fun createCategory(
        name: String,
        type: CategoryType,
        iconRes: String = "more_horiz",
        budgetLimit: Money? = null
    ) {
        viewModelScope.launch(errorHandler) {
            categoryRepository.createCategory(
                name = name.trim(),
                type = type,
                iconRes = iconRes,
                budgetLimit = budgetLimit
            )
        }
    }

    /**
     * Обновляет категорию.
     */
    fun updateCategory(category: Category) {
        viewModelScope.launch(errorHandler) {
            categoryRepository.updateCategory(category)
        }
    }

    /**
     * Удаляет категорию.
     */
    fun deleteCategory(categoryId: String) {
        viewModelScope.launch(errorHandler) {
            categoryRepository.deleteCategory(categoryId)
        }
    }

    /**
     * Обновляет бюджетный лимит категории.
     */
    fun updateCategoryBudget(categoryId: String, budgetLimit: Money?) {
        viewModelScope.launch(errorHandler) {
            categoryRepository.updateBudgetLimit(categoryId, budgetLimit)
        }
    }

    /**
     * Скрывает или возвращает системную категорию (кроме базовой «Другое»).
     */
    fun setCategoryHidden(categoryId: String, isHidden: Boolean) {
        viewModelScope.launch(errorHandler) {
            categoryRepository.setCategoryHidden(categoryId, isHidden)
        }
    }

    /**
     * Сбрасывает текущую ошибку после её отображения пользователю (например, в Snackbar).
     */
    fun clearError() {
        _errorState.value = null
    }
}