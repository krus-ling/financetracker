package com.example.financetracker.feature.home.testing

import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeCategoryRepository : CategoryRepository {
    private val categoriesFlow = MutableStateFlow<List<Category>>(emptyList())

    val createdCategories = mutableListOf<Category>()
    val updatedCategories = mutableListOf<Category>()
    val deletedCategoryIds = mutableListOf<String>()

    fun setCategories(list: List<Category>) {
        categoriesFlow.value = list
    }

    override fun getAllCategories(): Flow<List<Category>> = categoriesFlow

    override suspend fun checkAndSeedDefaultCategories() {
        if (categoriesFlow.value.isEmpty()) {
            val defaults = listOf(
                Category(id = "1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries"),
                Category(id = "2", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary")
            )
            categoriesFlow.value = defaults
        }
    }

    override suspend fun getCategoryById(id: String): Category? =
        categoriesFlow.value.find { it.id == id }

    override suspend fun createCategory(
        name: String,
        type: CategoryType,
        iconRes: String,
        budgetLimit: Money?
    ): Long {
        val newId = (categoriesFlow.value.size + 1).toLong()
        val newCat = Category(
            id = newId.toString(),
            name = name,
            type = type,
            iconRes = iconRes,
            budgetLimit = budgetLimit
        )
        createdCategories += newCat
        categoriesFlow.value += newCat
        return newId
    }

    override suspend fun updateCategory(category: Category) {
        updatedCategories += category
        categoriesFlow.value = categoriesFlow.value.map { if (it.id == category.id) category else it }
    }

    override suspend fun updateBudgetLimit(categoryId: String, budgetLimit: Money?) {
        categoriesFlow.value = categoriesFlow.value.map {
            if (it.id == categoryId) it.copy(budgetLimit = budgetLimit) else it
        }
    }

    override suspend fun setCategoryHidden(categoryId: String, isHidden: Boolean) {
        categoriesFlow.value = categoriesFlow.value.map { category ->
            if (category.id == categoryId && (!isHidden || category.canBeHidden)) {
                category.copy(isHidden = isHidden)
            } else {
                category
            }
        }
    }

    override suspend fun deleteCategory(categoryId: String) {
        deletedCategoryIds += categoryId
        categoriesFlow.value = categoriesFlow.value.filter { it.id != categoryId }
    }
}
