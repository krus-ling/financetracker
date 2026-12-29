package com.example.financetracker.core.database.repository

import androidx.room.withTransaction
import com.example.financetracker.core.database.AppDatabase
import com.example.financetracker.core.database.dao.CategoryDao
import com.example.financetracker.core.database.dao.TransactionDao
import com.example.financetracker.core.database.entity.CategoryEntity
import com.example.financetracker.core.database.mapper.toDomain
import com.example.financetracker.core.database.mapper.toEntity
import com.example.financetracker.core.database.preferences.SeedPreferences
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Реализация [CategoryRepository] для управления категориями и их лимитами в Room БД.
 */
class CategoryRepositoryImpl(
    private val appDatabase: AppDatabase,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val seedPreferences: SeedPreferences,
) : CategoryRepository {

    override fun getAllCategories(): Flow<List<Category>> {
        return categoryDao.getAllCategories().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    /**
     * Обновляет системные стили и добавляет отсутствующие категории, сохраняя ID.
     */
    override suspend fun checkAndSeedDefaultCategories() {
        val seedVersion = seedPreferences.seedVersionFlow.first()
        if (seedVersion >= SeedPreferences.CURRENT_SEED_VERSION && categoryDao.getCount() > 0) {
            return
        }

        // 1. Переименовываем "Одежда" -> "Покупки" с новым стилем, сохраняя ID и транзакции
        val existingList = categoryDao.getAllCategoriesList()
        val clothingCategory = existingList.find {
            it.type == CategoryType.EXPENSE && it.isSystem && it.name == "Одежда"
        }
        if (clothingCategory != null) {
            categoryDao.updateCategory(
                clothingCategory.copy(
                    name = "Покупки",
                    iconRes = "ic_category_shopping|F6F0DC|C9A227"
                )
            )
        }

        val sportWithLegacyStyle = existingList.find {
            it.type == CategoryType.EXPENSE &&
                    it.isSystem &&
                    it.name == "Спорт" &&
                    it.iconRes == "ic_category_sport|0F5C4A|FFFFFF"
        }
        if (sportWithLegacyStyle != null) {
            categoryDao.updateCategory(
                sportWithLegacyStyle.copy(iconRes = "ic_category_sport")
            )
        }

        // 2. Полный каталог категорий по умолчанию
        val fullDefaultCategories = listOf(
            // Категории расходов (EXPENSE)
            CategoryEntity(name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries", isSystem = true),
            CategoryEntity(name = "Кафе и рестораны", type = CategoryType.EXPENSE, iconRes = "ic_category_cafe", isSystem = true),
            CategoryEntity(name = "Транспорт", type = CategoryType.EXPENSE, iconRes = "ic_category_transport", isSystem = true),
            CategoryEntity(name = "Жильё", type = CategoryType.EXPENSE, iconRes = "ic_category_housing", isSystem = true),
            CategoryEntity(name = "Связь и интернет", type = CategoryType.EXPENSE, iconRes = "ic_category_internet", isSystem = true),
            CategoryEntity(name = "Здоровье", type = CategoryType.EXPENSE, iconRes = "ic_category_health", isSystem = true),
            CategoryEntity(name = "Развлечения", type = CategoryType.EXPENSE, iconRes = "ic_category_entertainment", isSystem = true),
            CategoryEntity(name = "Покупки", type = CategoryType.EXPENSE, iconRes = "ic_category_shopping|F6F0DC|C9A227", isSystem = true),
            CategoryEntity(name = "Подписки", type = CategoryType.EXPENSE, iconRes = "ic_category_subscriptions", isSystem = true),
            CategoryEntity(name = "Услуги", type = CategoryType.EXPENSE, iconRes = "ic_category_bills", isSystem = true),
            CategoryEntity(name = "Спорт", type = CategoryType.EXPENSE, iconRes = "ic_category_sport", isSystem = true),
            CategoryEntity(name = "Красота и уход", type = CategoryType.EXPENSE, iconRes = "ic_category_beauty", isSystem = true),
            CategoryEntity(name = "Авто", type = CategoryType.EXPENSE, iconRes = "ic_category_car|FAEEE1|E0892B", isSystem = true),
            CategoryEntity(name = "Путешествия", type = CategoryType.EXPENSE, iconRes = "ic_category_travel", isSystem = true),
            CategoryEntity(name = "Подарки", type = CategoryType.EXPENSE, iconRes = "ic_category_gifts", isSystem = true),
            CategoryEntity(name = "Другое", type = CategoryType.EXPENSE, iconRes = "ic_category_other", isSystem = true),

            // Категории доходов (INCOME)
            CategoryEntity(name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary", isSystem = true),
            CategoryEntity(name = "Фриланс", type = CategoryType.INCOME, iconRes = "ic_category_freelance", isSystem = true),
            CategoryEntity(name = "Премия", type = CategoryType.INCOME, iconRes = "ic_category_bonus|FAEEE1|E0892B", isSystem = true),
            CategoryEntity(name = "Инвестиции", type = CategoryType.INCOME, iconRes = "ic_category_investments|F1EBF8|8B5CC7", isSystem = true),
            CategoryEntity(name = "Проценты", type = CategoryType.INCOME, iconRes = "ic_category_percent", isSystem = true),
            CategoryEntity(name = "Кешбэк", type = CategoryType.INCOME, iconRes = "ic_category_cashback", isSystem = true),
            CategoryEntity(name = "Подарки", type = CategoryType.INCOME, iconRes = "ic_category_gifts", isSystem = true),
            CategoryEntity(name = "Другое", type = CategoryType.INCOME, iconRes = "ic_category_other", isSystem = true)
        )

        // 3. Фильтруем и вставляем только отсутствующие категории
        val existingKeys = categoryDao.getAllCategoriesList()
            .map { it.name.lowercase() to it.type }
            .toSet()

        val missingCategories = fullDefaultCategories.filter {
            (it.name.lowercase() to it.type) !in existingKeys
        }

        if (missingCategories.isNotEmpty()) {
            categoryDao.insertAll(missingCategories)
        }

        // 4. Сохраняем новую версию сидирования в DataStore
        seedPreferences.setSeedVersion(SeedPreferences.CURRENT_SEED_VERSION)
    }

    override suspend fun getCategoryById(id: String): Category? {
        val longId = id.toLongOrNull() ?: return null
        return categoryDao.getCategoryById(longId)?.toDomain()
    }

    override suspend fun createCategory(
        name: String,
        type: CategoryType,
        iconRes: String,
        budgetLimit: Money?
    ): Long {
        return categoryDao.insertCategory(
            CategoryEntity(
                name = name,
                type = type,
                iconRes = iconRes,
                budgetLimit = budgetLimit?.minorUnits
            )
        )
    }

    override suspend fun updateCategory(category: Category) {
        val longId = category.id.toLongOrNull() ?: return
        val existing = categoryDao.getCategoryById(longId)
        val sanitized = if (existing != null && existing.isSystem) {
            val isSystemOther = existing.toDomain().isSystemOther
            category.toEntity().copy(
                id = existing.id,
                name = existing.name,
                type = existing.type,
                isSystem = true,
                isHidden = if (isSystemOther) false else category.isHidden,
            )
        } else {
            category.toEntity().copy(isHidden = false)
        }
        categoryDao.updateCategory(sanitized)
    }

    override suspend fun updateBudgetLimit(categoryId: String, budgetLimit: Money?) {
        val longId = categoryId.toLongOrNull() ?: return
        categoryDao.updateBudgetLimit(longId, budgetLimit?.minorUnits)
    }

    override suspend fun setCategoryHidden(categoryId: String, isHidden: Boolean) {
        val longId = categoryId.toLongOrNull() ?: return
        val existing = categoryDao.getCategoryById(longId) ?: return
        if (isHidden && !existing.toDomain().canBeHidden) return
        categoryDao.setCategoryHidden(longId, isHidden)
    }

    override suspend fun deleteCategory(categoryId: String) {
        val longId = categoryId.toLongOrNull() ?: return
        appDatabase.withTransaction {
            val category = categoryDao.getCategoryById(longId) ?: return@withTransaction
            if (category.isSystem) return@withTransaction
            transactionDao.saveCategorySnapshot(
                categoryId = longId,
                categoryName = category.name,
                categoryIconRes = category.iconRes,
            )
            categoryDao.deleteCategoryById(longId)
        }
    }
}