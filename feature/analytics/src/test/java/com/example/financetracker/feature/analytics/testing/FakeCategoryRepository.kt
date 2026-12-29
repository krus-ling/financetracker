package com.example.financetracker.feature.analytics.testing

import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory реализация [CategoryRepository] на базе [MutableStateFlow] для JVM-тестов аналитики.
 */
class FakeCategoryRepository : CategoryRepository {
    private val categoriesFlow = MutableStateFlow<List<Category>>(emptyList())

    /** Исключение, выбрасываемое при следующем вызове мутирующего метода в тестах. */
    var exceptionToThrow: Throwable? = null

    /** Обновляет список категорий в реактивном потоке [getAllCategories]. */
    fun setCategories(list: List<Category>) {
        categoriesFlow.value = list
    }

    override fun getAllCategories(): Flow<List<Category>> = categoriesFlow

    override suspend fun checkAndSeedDefaultCategories() = Unit

    override suspend fun getCategoryById(id: String): Category? =
        categoriesFlow.value.find { it.id == id }

    override suspend fun createCategory(
        name: String,
        type: CategoryType,
        iconRes: String,
        budgetLimit: Money?,
    ): Long {
        val newId = (categoriesFlow.value.size + 1).toLong()
        val created = Category(
            id = newId.toString(),
            name = name,
            type = type,
            iconRes = iconRes,
            budgetLimit = budgetLimit,
        )
        categoriesFlow.value += created
        return newId
    }

    override suspend fun updateCategory(category: Category) {
        categoriesFlow.value = categoriesFlow.value.map {
            if (it.id == category.id) category else it
        }
    }

    override suspend fun updateBudgetLimit(categoryId: String, budgetLimit: Money?) {
        exceptionToThrow?.let { throw it }
        categoriesFlow.value = categoriesFlow.value.map {
            if (it.id == categoryId) it.copy(budgetLimit = budgetLimit) else it
        }
    }

    override suspend fun setCategoryHidden(categoryId: String, isHidden: Boolean) {
        exceptionToThrow?.let { throw it }
        categoriesFlow.value = categoriesFlow.value.map { category ->
            if (category.id == categoryId && (!isHidden || category.canBeHidden)) {
                category.copy(isHidden = isHidden)
            } else {
                category
            }
        }
    }

    override suspend fun deleteCategory(categoryId: String) {
        categoriesFlow.value = categoriesFlow.value.filterNot { it.id == categoryId }
    }
}
