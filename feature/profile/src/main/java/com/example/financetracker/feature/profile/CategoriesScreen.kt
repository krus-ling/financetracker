package com.example.financetracker.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.feature.profile.components.sheet.AddCategorySheet
import com.example.financetracker.feature.profile.components.sheet.EditCategorySheet

/**
 * Экран управления категориями доходов и расходов и их месячными бюджетными лимитами.
 *
 * Отображает вкладки «Расходы / Доходы», список категорий и открывает модальные шторки
 * создания ([AddCategorySheet]), редактирования ([EditCategorySheet]) и диалог удаления.
 *
 * @param categories Полный список категорий (расходов и доходов).
 * @param onBack Колбэк возврата на предыдущий экран.
 * @param onSaveCategory Колбэк сохранения обновлённой категории.
 * @param onCreateCategory Колбэк создания новой категории.
 * @param onDeleteCategory Колбэк удаления категории по её идентификатору.
 * @param modifier Внешний модификатор корневого контейнера.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    categories: List<Category>,
    onBack: () -> Unit,
    onSaveCategory: (Category) -> Unit,
    onCreateCategory: (name: String, type: CategoryType, iconRes: String, budgetLimit: Money?) -> Unit,
    onDeleteCategory: (categoryId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentType = if (selectedTabIndex == 0) CategoryType.EXPENSE else CategoryType.INCOME

    val filteredCategories = remember(categories, currentType) {
        categories.filter { it.type == currentType }
    }

    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    var showAddCategorySheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Категории и бюджеты",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddCategorySheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Новая категория"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Расходы") }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Доходы") }
                )
            }

            if (filteredCategories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "В этом разделе пока нет категорий",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 12.dp,
                        end = 16.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredCategories, key = { it.id }) { category ->
                        CategoryListItem(
                            category = category,
                            onClick = { editingCategory = category }
                        )
                    }
                }
            }
        }
    }

    editingCategory?.let { category ->
        EditCategorySheet(
            category = category,
            onDismiss = { editingCategory = null },
            onSaveCategory = { updatedCategory ->
                onSaveCategory(updatedCategory)
                editingCategory = null
            },
            onDeleteCategory = if (category.isSystem) null else {
                {
                    editingCategory = null
                    categoryToDelete = category
                }
            }
        )
    }

    // Диалог подтверждения удаления категории
    categoryToDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Удалить категорию?") },
            text = {
                Text("Вы уверены, что хотите удалить категорию «${category.name}»? Это действие нельзя отменить.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(category.id)
                        categoryToDelete = null
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { categoryToDelete = null }
                ) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showAddCategorySheet) {
        AddCategorySheet(
            initialType = currentType,
            onDismiss = { showAddCategorySheet = false },
            onAddCategory = { name, type, iconRes, budgetLimit ->
                onCreateCategory(name, type, iconRes, budgetLimit)
                showAddCategorySheet = false
            }
        )
    }
}

/**
 * Карточка категории в списке: иконка, название и подпись с текущим лимитом или типом.
 *
 * @param category Отображаемая модель категории.
 * @param onClick Колбэк открытия шторки редактирования категории.
 * @param modifier Внешний модификатор карточки.
 */
@Composable
private fun CategoryListItem(
    category: Category,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CategoryIcon(
                iconRes = category.iconRes,
                size = 42.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (category.type == CategoryType.EXPENSE) {
                    val limit = category.budgetLimit
                    if (limit != null && limit.isPositive) {
                        Text(
                            text = "Лимит: ${AmountFormatter.format(limit)} ₽ / мес",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = "Без лимита",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                } else {
                    Text(
                        text = "Категория дохода",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                modifier = Modifier.padding(end = 4.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@Preview(name = "Список категорий — Светлая", showBackground = true)
@Composable
private fun CategoriesScreenLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        CategoriesScreen(
            categories = listOf(
                Category(
                    id = "1",
                    name = "Продукты",
                    type = CategoryType.EXPENSE,
                    iconRes = "ic_category_groceries",
                    budgetLimit = Money(25_000_00L),
                    isSystem = true
                ),
                Category(
                    id = "2",
                    name = "Спорт и фитнес",
                    type = CategoryType.EXPENSE,
                    iconRes = "ic_category_sport|0F5C4A|FFFFFF",
                    budgetLimit = Money(5_000_00L),
                    isSystem = false
                ),
                Category(
                    id = "3",
                    name = "Кофе",
                    type = CategoryType.EXPENSE,
                    iconRes = "ic_category_coffee",
                    isSystem = false
                )
            ),
            onBack = {},
            onSaveCategory = {},
            onCreateCategory = { _, _, _, _ -> },
            onDeleteCategory = {}
        )
    }
}

@Preview(name = "Список категорий — Тёмная", showBackground = true)
@Composable
private fun CategoriesScreenDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        CategoriesScreen(
            categories = listOf(
                Category(
                    id = "1",
                    name = "Спорт и фитнес",
                    type = CategoryType.EXPENSE,
                    iconRes = "ic_category_sport|D3E7E0|0F5C4A",
                    budgetLimit = Money(5_000_00L),
                ),
                Category(
                    id = "2",
                    name = "Авто",
                    type = CategoryType.EXPENSE,
                    iconRes = "ic_category_car|E7EEFA|3A74D6"
                )
            ),
            onBack = {},
            onSaveCategory = {},
            onCreateCategory = { _, _, _, _ -> },
            onDeleteCategory = {}
        )
    }
}

@Preview(name = "Пустой список — Светлая", showBackground = true)
@Composable
private fun CategoriesScreenEmptyPreview() {
    FinancetrackerTheme(darkTheme = false) {
        CategoriesScreen(
            categories = emptyList(),
            onBack = {},
            onSaveCategory = {},
            onCreateCategory = { _, _, _, _ -> },
            onDeleteCategory = {}
        )
    }
}