package com.example.financetracker.core.model.repository

import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun getAllCategories(): Flow<List<Category>>
    suspend fun checkAndSeedDefaultCategories()
    suspend fun getCategoryById(id: String): Category?
    suspend fun createCategory(
        name: String,
        type: CategoryType,
        iconRes: String,
        budgetLimit: Money? = null
    ): Long
    suspend fun updateCategory(category: Category)
    suspend fun updateBudgetLimit(categoryId: String, budgetLimit: Money?)
    suspend fun setCategoryHidden(categoryId: String, isHidden: Boolean)
    suspend fun deleteCategory(categoryId: String)
}