package com.example.financetracker.feature.profile.presentation.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.scroll.BottomEdgeFade
import com.example.financetracker.core.uikit.components.scroll.rememberBottomEdgeFadeAlpha
import com.example.financetracker.core.uikit.components.topbar.CollapsibleTopBar
import com.example.financetracker.core.uikit.components.topbar.CompactTopBarHeight
import com.example.financetracker.core.uikit.components.topbar.rememberTopBarCollapseFraction
import com.example.financetracker.core.uikit.error.toMessage
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.categories.sheet.AddCategorySheet
import com.example.financetracker.feature.profile.presentation.categories.sheet.EditCategorySheet
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel


/**
 * Корневой экран управления категориями (Stateful).
 *
 * Подключает [CategoriesViewModel], собирает [CategoriesUiState]
 * и связывает пользовательские действия со свойствами и методами ViewModel.
 *
 * @param onBack Колбэк возврата на предыдущий экран.
 * @param modifier Модификатор корневого контейнера.
 * @param viewModel Экземпляр [CategoriesViewModel], предоставляемый по умолчанию через Koin.
 */
@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CategoriesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CategoriesScreenContent(
        uiState = uiState,
        onBack = onBack,
        onSaveCategory = viewModel::updateCategory,
        onCreateCategory = viewModel::createCategory,
        onDeleteCategory = viewModel::deleteCategory,
        modifier = modifier,
        onClearError = viewModel::clearError
    )
}

/**
 * Презентационный экран управления категориями доходов и расходов и их бюджетными лимитами (Stateless).
 *
 * Отображает:
 * 1. Верхнюю панель с заголовком и кнопкой возврата;
 * 2. Переключатель вкладок «Расходы / Доходы»;
 * 3. Фильтрованный список категорий активного типа;
 * 4. Плавающую кнопку создания категории ([AddCategorySheet]);
 * 5. Шторки редактирования ([EditCategorySheet]) и диалог подтверждения удаления.
 *
 * @param uiState Состояние экрана с загруженными категориями и ошибками.
 * @param onBack Колбэк возврата на предыдущий экран.
 * @param onSaveCategory Сохранение обновлённой категории.
 * @param onCreateCategory Создание новой категории.
 * @param onDeleteCategory Удаление категории по её идентификатору.
 * @param modifier Модификатор контейнера.
 * @param onClearError Сброс текущей ошибки после показа в Snackbar.
 */
@Composable
fun CategoriesScreenContent(
    uiState: CategoriesUiState,
    onBack: () -> Unit,
    onSaveCategory: (Category) -> Unit,
    onCreateCategory: (name: String, type: CategoryType, iconRes: String, budgetLimit: Money?) -> Unit,
    onDeleteCategory: (categoryId: String) -> Unit,
    modifier: Modifier = Modifier,
    onClearError: () -> Unit = {},
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentType = if (selectedTabIndex == 0) CategoryType.EXPENSE else CategoryType.INCOME
    val listState = rememberLazyListState()
    val collapseFraction = rememberTopBarCollapseFraction(listState)
    val bottomFadeAlpha = rememberBottomEdgeFadeAlpha(listState)
    val layoutDirection = LocalLayoutDirection.current

    val filteredCategories = remember(uiState.categories, currentType) {
        uiState.categories.filter { it.type == currentType }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val resources = LocalResources.current
    val showCategoryMessage: (String) -> Unit = { message ->
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    var showAddCategorySheet by remember { mutableStateOf(false) }

    val errorText = uiState.error?.let { stringResource(it.toMessage()) }

    LaunchedEffect(uiState.error) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(
                message = errorText,
                duration = SnackbarDuration.Short
            )
            onClearError()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddCategorySheet = true },
                containerColor = MaterialTheme.appColors.brand,
                contentColor = MaterialTheme.appColors.onBrand
            ) {
                Icon(
                    painter = painterResource(AppIcons.Add),
                    contentDescription = "Новая категория"
                )
            }
        }
    ) { innerPadding ->
        val topAndSideInsets = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            start = innerPadding.calculateStartPadding(layoutDirection),
            end = innerPadding.calculateEndPadding(layoutDirection),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(topAndSideInsets)
                .consumeWindowInsets(topAndSideInsets),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = CompactTopBarHeight + 4.dp,
                    bottom = 88.dp + innerPadding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "category_tabs") {
                    PrimaryTabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.padding(bottom = 4.dp),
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
                }

                if (filteredCategories.isEmpty()) {
                    item(key = "empty_categories") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "В этом разделе пока нет категорий",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(filteredCategories, key = { it.id }) { category ->
                        CategoryListItem(
                            category = category,
                            onClick = { editingCategory = category },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }

            BottomEdgeFade(
                alpha = { bottomFadeAlpha.value },
                height = 64.dp + innerPadding.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            CollapsibleTopBar(
                title = stringResource(R.string.profile_categories_title),
                backContentDescription = "Назад",
                onBack = onBack,
                collapseFraction = { collapseFraction.value },
                modifier = Modifier.align(Alignment.TopCenter),
            )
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
            title = { Text(stringResource(R.string.category_delete_dialog_title)) },
            text = {
                Text(stringResource(R.string.category_delete_dialog_message, category.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(category.id)
                        showCategoryMessage(resources.getString(R.string.category_deleted, category.name))
                        categoryToDelete = null
                    }
                ) {
                    Text(
                        stringResource(R.string.category_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { categoryToDelete = null }
                ) {
                    Text(stringResource(R.string.category_delete_cancel))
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
                showCategoryMessage(resources.getString(R.string.category_created))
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
                painter = painterResource(AppIcons.ChevronRight),
                contentDescription = null,
                modifier = Modifier.padding(end = 4.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

private val fakeCategories = listOf(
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
)

@Preview(name = "Список категорий — Светлая", showBackground = true)
@Composable
private fun CategoriesScreenLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        CategoriesScreenContent(
            uiState = CategoriesUiState(
                isLoading = false,
                categories = fakeCategories,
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
        CategoriesScreenContent(
            uiState = CategoriesUiState(
                isLoading = false,
                categories = fakeCategories,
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
        CategoriesScreenContent(
            uiState = CategoriesUiState(
                isLoading = false,
                categories = emptyList(),
            ),
            onBack = {},
            onSaveCategory = {},
            onCreateCategory = { _, _, _, _ -> },
            onDeleteCategory = {}
        )
    }
}