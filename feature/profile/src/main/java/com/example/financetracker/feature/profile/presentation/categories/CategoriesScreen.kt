package com.example.financetracker.feature.profile.presentation.categories

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.financetracker.core.uikit.components.selector.AppSegmentedControl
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
import com.example.financetracker.feature.profile.presentation.components.ProfileSectionCountHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * Корневой экран управления категориями (Stateful).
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
        onSetCategoryHidden = viewModel::setCategoryHidden,
        modifier = modifier,
        onClearError = viewModel::clearError,
    )
}

/**
 * Презентационный экран категорий со свайп-вкладками «Расходы / Доходы»,
 * группами «Пользовательские», «Системные» и сворачиваемой группой «Скрытые».
 */
@Composable
fun CategoriesScreenContent(
    uiState: CategoriesUiState,
    onBack: () -> Unit,
    onSaveCategory: (Category) -> Unit,
    onCreateCategory: (name: String, type: CategoryType, iconRes: String, budgetLimit: Money?) -> Unit,
    onDeleteCategory: (categoryId: String) -> Unit,
    modifier: Modifier = Modifier,
    onSetCategoryHidden: (categoryId: String, isHidden: Boolean) -> Unit = { _, _ -> },
    onClearError: () -> Unit = {},
    initialHiddenExpanded: Boolean = false,
) {
    val tabs = remember { listOf(CategoryType.EXPENSE, CategoryType.INCOME) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    val expenseListState = rememberLazyListState()
    val incomeListState = rememberLazyListState()
    val activeListState = if (pagerState.currentPage == 0) expenseListState else incomeListState
    val collapseFraction = rememberTopBarCollapseFraction(activeListState)
    val bottomFadeAlpha = rememberBottomEdgeFadeAlpha(activeListState)
    val layoutDirection = LocalLayoutDirection.current
    val currentType = tabs[pagerState.currentPage]

    var isHiddenExpanded by rememberSaveable { mutableStateOf(initialHiddenExpanded) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    var showAddCategorySheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val resources = LocalResources.current

    val showCategoryMessage: (String, String?, (() -> Unit)?) -> Unit = { message, actionLabel, onAction ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }

    val errorText = uiState.error?.let { stringResource(it.toMessage()) }
    LaunchedEffect(uiState.error) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(
                message = errorText,
                duration = SnackbarDuration.Short,
            )
            onClearError()
        }
    }

    val expenseLabel = stringResource(R.string.categories_tab_expense)
    val incomeLabel = stringResource(R.string.categories_tab_income)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddCategorySheet = true },
                containerColor = MaterialTheme.appColors.brand,
                contentColor = MaterialTheme.appColors.onBrand,
            ) {
                Icon(
                    painter = painterResource(AppIcons.Add),
                    contentDescription = stringResource(R.string.categories_new_cd),
                )
            }
        },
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = CompactTopBarHeight + 4.dp),
            ) {
                AppSegmentedControl(
                    items = tabs,
                    selectedItem = currentType,
                    onItemSelected = { selected ->
                        val targetPage = tabs.indexOf(selected).coerceAtLeast(0)
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(targetPage)
                        }
                    },
                    label = { type -> if (type == CategoryType.EXPENSE) expenseLabel else incomeLabel },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { page ->
                    val pageType = tabs[page]
                    val pageListState = if (page == 0) expenseListState else incomeListState
                    val pageCategories = remember(uiState.categories, pageType) {
                        uiState.categories.filter { it.type == pageType }
                    }

                    CategoryTabPage(
                        categories = pageCategories,
                        listState = pageListState,
                        bottomPadding = 88.dp + innerPadding.calculateBottomPadding(),
                        isHiddenExpanded = isHiddenExpanded,
                        onToggleHiddenExpanded = { isHiddenExpanded = !isHiddenExpanded },
                        onCategoryClick = { editingCategory = it },
                        onRestoreCategory = { category ->
                            onSetCategoryHidden(category.id, false)
                            showCategoryMessage(
                                resources.getString(R.string.category_restored, category.name),
                                null,
                                null,
                            )
                        },
                    )
                }
            }

            BottomEdgeFade(
                alpha = { bottomFadeAlpha.value },
                height = 64.dp + innerPadding.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            CollapsibleTopBar(
                title = stringResource(R.string.profile_categories_title),
                backContentDescription = stringResource(R.string.categories_back_cd),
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
            },
            onHideCategory = if (category.canBeHidden) {
                {
                    editingCategory = null
                    onSetCategoryHidden(category.id, true)
                    showCategoryMessage(
                        resources.getString(R.string.category_hidden, category.name),
                        resources.getString(R.string.category_undo),
                    ) {
                        onSetCategoryHidden(category.id, false)
                    }
                }
            } else {
                null
            },
        )
    }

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
                        showCategoryMessage(
                            resources.getString(R.string.category_deleted, category.name),
                            null,
                            null,
                        )
                        categoryToDelete = null
                    },
                ) {
                    Text(
                        stringResource(R.string.category_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text(stringResource(R.string.category_delete_cancel))
                }
            },
        )
    }

    if (showAddCategorySheet) {
        AddCategorySheet(
            initialType = currentType,
            onDismiss = { showAddCategorySheet = false },
            onAddCategory = { name, type, iconRes, budgetLimit ->
                onCreateCategory(name, type, iconRes, budgetLimit)
                showCategoryMessage(
                    resources.getString(R.string.category_created),
                    null,
                    null,
                )
                showAddCategorySheet = false
            },
        )
    }
}

@Composable
private fun CategoryTabPage(
    categories: List<Category>,
    listState: LazyListState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    isHiddenExpanded: Boolean,
    onToggleHiddenExpanded: () -> Unit,
    onCategoryClick: (Category) -> Unit,
    onRestoreCategory: (Category) -> Unit,
) {
    val customCategories = remember(categories) {
        categories.filter { !it.isSystem && !it.isHidden }
    }
    val systemCategories = remember(categories) {
        categories
            .filter { it.isSystem && !it.isHidden }
            .sortedBy { it.isSystemOther }
    }
    val hiddenCategories = remember(categories) {
        categories
            .filter { it.isHidden }
            .sortedBy { it.isSystemOther }
    }
    var expandScrollTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(expandScrollTrigger) {
        if (expandScrollTrigger == 0) return@LaunchedEffect
        for (waitMs in listOf(120L, 220L)) {
            delay(waitMs)
            val layout = listState.layoutInfo
            val viewportTop = layout.viewportStartOffset + layout.beforeContentPadding
            val viewportBottom = layout.viewportEndOffset - layout.afterContentPadding
            val headerItem = layout.visibleItemsInfo.firstOrNull { it.key == "header_hidden" }
            val cardItem = layout.visibleItemsInfo.firstOrNull { it.key == "card_hidden" }
            if (cardItem == null) {
                listState.animateScrollToItem((layout.totalItemsCount - 1).coerceAtLeast(0))
            } else {
                val neededScroll = (cardItem.offset + cardItem.size - viewportBottom).coerceAtLeast(0)
                val maxScrollKeepingHeader = headerItem
                    ?.let { (it.offset - viewportTop).coerceAtLeast(0) }
                    ?: neededScroll
                val delta = minOf(neededScroll, maxScrollKeepingHeader)
                if (delta > 0) {
                    listState.animateScrollBy(
                        delta.toFloat(),
                        tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    )
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (categories.isEmpty()) {
            item(key = "empty_categories") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.categories_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@LazyColumn
        }

        if (customCategories.isNotEmpty()) {
            item(key = "header_custom", contentType = "section_header") {
                ProfileSectionCountHeader(
                    title = stringResource(R.string.categories_section_custom),
                    countLabel = pluralStringResource(
                        R.plurals.profile_categories_plural,
                        customCategories.size,
                        customCategories.size,
                    ),
                )
            }
            item(key = "card_custom", contentType = "section_card") {
                CategoryGroupCard(
                    categories = customCategories,
                    onCategoryClick = onCategoryClick,
                )
            }
        }

        if (systemCategories.isNotEmpty()) {
            item(key = "header_system", contentType = "section_header") {
                ProfileSectionCountHeader(
                    title = stringResource(R.string.categories_section_system),
                    countLabel = pluralStringResource(
                        R.plurals.profile_categories_plural,
                        systemCategories.size,
                        systemCategories.size,
                    ),
                    modifier = Modifier.padding(top = if (customCategories.isNotEmpty()) 12.dp else 0.dp),
                )
            }
            item(key = "card_system", contentType = "section_card") {
                CategoryGroupCard(
                    categories = systemCategories,
                    onCategoryClick = onCategoryClick,
                )
            }
        }

        if (hiddenCategories.isNotEmpty()) {
            item(key = "header_hidden", contentType = "section_header") {
                ProfileSectionCountHeader(
                    title = stringResource(R.string.categories_section_hidden),
                    countLabel = pluralStringResource(
                        R.plurals.profile_categories_plural,
                        hiddenCategories.size,
                        hiddenCategories.size,
                    ),
                    muted = true,
                    trailingIconRes = if (isHiddenExpanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                    onClick = {
                        val willExpand = !isHiddenExpanded
                        onToggleHiddenExpanded()
                        if (willExpand) expandScrollTrigger++
                    },
                    modifier = Modifier.padding(
                        top = if (customCategories.isNotEmpty() || systemCategories.isNotEmpty()) 12.dp else 0.dp,
                    ),
                )
            }
            item(key = "card_hidden", contentType = "hidden_card") {
                AnimatedVisibility(
                    visible = isHiddenExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    HiddenCategoryGroupCard(
                        categories = hiddenCategories,
                        onRestoreCategory = onRestoreCategory,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryGroupCard(
    categories: List<Category>,
    onCategoryClick: (Category) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column {
            categories.forEachIndexed { index, category ->
                key(category.id) {
                    CategoryGroupRow(
                        category = category,
                        onClick = { onCategoryClick(category) },
                    )
                    if (index < categories.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp, end = 14.dp),
                            color = colors.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryGroupRow(
    category: Category,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CategoryIcon(
            iconRes = category.iconRes,
            size = 40.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitleText: String
            val subtitleColor: androidx.compose.ui.graphics.Color
            val subtitleWeight: FontWeight
            val limit = category.budgetLimit
            when {
                category.type == CategoryType.EXPENSE && limit != null && limit.isPositive -> {
                    subtitleText = stringResource(R.string.categories_limit_value, AmountFormatter.format(limit))
                    subtitleColor = appColors.primaryAccent
                    subtitleWeight = FontWeight.Medium
                }
                category.type == CategoryType.EXPENSE -> {
                    subtitleText = stringResource(R.string.categories_limit_none)
                    subtitleColor = colors.onSurfaceVariant
                    subtitleWeight = FontWeight.Normal
                }
                else -> {
                    subtitleText = stringResource(R.string.categories_income_subtitle)
                    subtitleColor = colors.onSurfaceVariant
                    subtitleWeight = FontWeight.Normal
                }
            }
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
                fontWeight = subtitleWeight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(AppIcons.ChevronRight),
            contentDescription = null,
            tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun HiddenCategoryGroupCard(
    categories: List<Category>,
    onRestoreCategory: (Category) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column {
            categories.forEachIndexed { index, category ->
                key(category.id) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(modifier = Modifier.alpha(0.76f)) {
                            CategoryIcon(
                                iconRes = category.iconRes,
                                size = 40.dp,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .alpha(0.76f),
                        ) {
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val limit = category.budgetLimit
                            val subtitle = if (limit != null && limit.isPositive) {
                                stringResource(
                                    R.string.categories_hidden_with_limit,
                                    AmountFormatter.format(limit),
                                )
                            } else {
                                stringResource(R.string.categories_hidden_subtitle)
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            onClick = { onRestoreCategory(category) },
                            shape = CircleShape,
                            color = appColors.primaryTint,
                            border = BorderStroke(1.dp, appColors.primaryAccent),
                        ) {
                            Text(
                                text = stringResource(R.string.categories_restore_button),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = appColors.primaryAccent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                    if (index < categories.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp, end = 14.dp),
                            color = colors.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }
    }
}

private val fakeCategories = listOf(
    Category(
        id = "1",
        name = "Спорт и фитнес",
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_sport|0F5C4A|FFFFFF",
        budgetLimit = Money(5_000_00L),
        isSystem = false,
    ),
    Category(
        id = "2",
        name = "Кофе с собой",
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_coffee",
        isSystem = false,
    ),
    Category(
        id = "3",
        name = "Продукты",
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_groceries",
        budgetLimit = Money(25_000_00L),
        isSystem = true,
    ),
    Category(
        id = "4",
        name = "Авто",
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_car|FAEEE1|E0892B",
        budgetLimit = Money(8_000_00L),
        isSystem = true,
        isHidden = true,
    ),
    Category(
        id = "5",
        name = "Путешествия",
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_travel",
        isSystem = true,
        isHidden = true,
    ),
    Category(
        id = "6",
        name = Category.OTHER_CATEGORY_NAME,
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_other",
        isSystem = true,
    ),
    Category(
        id = "7",
        name = "Зарплата",
        type = CategoryType.INCOME,
        iconRes = "ic_category_salary",
        isSystem = true,
    ),
)

@Preview(name = "Список категорий — Светлая", widthDp = 360, locale = "ru", showBackground = true)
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
            onDeleteCategory = {},
            initialHiddenExpanded = true,
        )
    }
}

@Preview(name = "Список категорий — Тёмная", widthDp = 360, locale = "ru", showBackground = true)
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
            onDeleteCategory = {},
            initialHiddenExpanded = true,
        )
    }
}

@Preview(name = "Список категорий — Крупный шрифт", widthDp = 360, fontScale = 1.3f, locale = "ru", showBackground = true)
@Composable
private fun CategoriesScreenLargeFontPreview() {
    FinancetrackerTheme(darkTheme = false) {
        CategoriesScreenContent(
            uiState = CategoriesUiState(
                isLoading = false,
                categories = fakeCategories,
            ),
            onBack = {},
            onSaveCategory = {},
            onCreateCategory = { _, _, _, _ -> },
            onDeleteCategory = {},
            initialHiddenExpanded = true,
        )
    }
}

@Preview(name = "Пустой список — Светлая", widthDp = 360, locale = "ru", showBackground = true)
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
            onDeleteCategory = {},
        )
    }
}
