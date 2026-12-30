package com.example.financetracker.feature.home.presentation.sheets.transaction

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.AccountCardItem
import com.example.financetracker.core.uikit.components.account.AccountStyleRegistry
import com.example.financetracker.core.uikit.components.account.AddAccountCardItem
import com.example.financetracker.core.uikit.components.category.CategoryIconChip
import com.example.financetracker.core.uikit.components.category.CategoryStyle
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.indicator.AppPagerIndicator
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.home.R

/** Вертикальное расстояние между рядами в сетке категорий */
private val CategoryGridSpacing = 8.dp

/** Горизонтальное расстояние между элементами в ряду сетки категорий */
private val CategoryGridHorizontalSpacing = 4.dp

/** Количество колонок на одной странице сетки категорий */
private const val CategoryGridColumns = 4

/** Количество рядов на одной странице сетки категорий */
private const val CategoryGridRows = 2

/** Количество категорий на одной странице */
private const val CategoryPageSize = CategoryGridColumns * CategoryGridRows

/** Внешние горизонтальные отступы контента шторки операции */
internal val TransactionSheetHorizontalPadding = 20.dp

/** Расстояние между карточками в карусели счетов */
internal val TransactionAccountCardSpacing = 10.dp

/**
 * Выбирает предпочтительный счёт по умолчанию: сначала [preferredAccountId] (если существует),
 * затем счёт с флагом `isDefault`, затем первый доступный.
 */
internal fun resolvePreferredAccountId(
    accounts: List<Account>,
    preferredAccountId: String?
): String? =
    preferredAccountId?.takeIf { id -> accounts.any { it.id == id } }
        ?: accounts.find { it.isDefault }?.id
        ?: accounts.firstOrNull()?.id

private sealed interface CategoryGridCell {
    data class Item(val category: Category) : CategoryGridCell
    data object AddNew : CategoryGridCell
}

/**
 * Постраничная сетка выбора категории (2 ряда по 4 элемента на странице).
 *
 * @param categories Отфильтрованный по типу операции список категорий.
 * @param selectedCategoryId Идентификатор выбранной категории или `null`.
 * @param isIncome Режим дохода (позволяет снять выбор повторным тапом).
 * @param onCategoryClick Вызывается при выборе или снятии категории.
 * @param modifier Модификатор контейнера секции.
 * @param onAddNewCategory Необязательный колбэк для показа плитки «+ Новая» в конце сетки.
 */
@Composable
internal fun CategoryGridSection(
    categories: List<Category>,
    selectedCategoryId: String?,
    isIncome: Boolean,
    onCategoryClick: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onAddNewCategory: (() -> Unit)? = null,
) {
    val addCategoryLabel = stringResource(R.string.transaction_add_category)
    val addCategoryCd = stringResource(R.string.transaction_add_category_cd)
    val accentColor = MaterialTheme.appColors.primaryAccent
    val addCategoryStyle = remember(accentColor) {
        CategoryStyle(
            iconResId = AppIcons.Add,
            backgroundColor = Color.Transparent,
            iconColor = accentColor,
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CategoryGridSpacing)
    ) {
        Text(
            text = if (isIncome) "Категория (необязательно)" else "Категория",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Заранее группируем категории (и необязательную плитку «+ Новая») на страницы (8) и ряды (по 4)
        val hasAddNewTile = onAddNewCategory != null
        val pages = remember(categories, hasAddNewTile) {
            val cells = buildList<CategoryGridCell>(categories.size + if (hasAddNewTile) 1 else 0) {
                categories.forEach { add(CategoryGridCell.Item(it)) }
                if (hasAddNewTile) add(CategoryGridCell.AddNew)
            }
            cells
                .chunked(CategoryPageSize)
                .map { page -> page.chunked(CategoryGridColumns) }
        }

        if (pages.isNotEmpty()) {
            // Автоматический скролл к странице, где находится выбранная категория
            val selectedPageIndex = remember(categories, selectedCategoryId) {
                val index = categories.indexOfFirst { it.id == selectedCategoryId }
                if (index >= 0) index / CategoryPageSize else 0
            }

            key(isIncome) {
                val pagerState = rememberPagerState(
                    initialPage = selectedPageIndex.coerceIn(pages.indices),
                    pageCount = { pages.size }
                )

                // Прокручиваем только при явной смене выбранной категории (например, из FastInput)
                LaunchedEffect(selectedCategoryId) {
                    if (selectedPageIndex in pages.indices && pagerState.currentPage != selectedPageIndex) {
                        pagerState.animateScrollToPage(selectedPageIndex)
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) { pageIndex ->
                    val pageRows = pages[pageIndex]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(CategoryGridSpacing)
                    ) {
                        pageRows.forEach { rowCells ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CategoryGridHorizontalSpacing)
                            ) {
                                rowCells.forEach { cell ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        when (cell) {
                                            is CategoryGridCell.Item -> {
                                                val category = cell.category
                                                val isSelected = category.id == selectedCategoryId
                                                CategoryIconChip(
                                                    iconRes = category.iconRes,
                                                    title = category.name,
                                                    isSelected = isSelected,
                                                    onClick = {
                                                        if (isIncome) {
                                                            onCategoryClick(if (isSelected) null else category.id)
                                                        } else {
                                                            onCategoryClick(category.id)
                                                        }
                                                    }
                                                )
                                            }

                                            CategoryGridCell.AddNew -> {
                                                CategoryIconChip(
                                                    style = addCategoryStyle,
                                                    title = addCategoryLabel,
                                                    isSelected = false,
                                                    onClick = { onAddNewCategory?.invoke() },
                                                    modifier = Modifier.semantics {
                                                        contentDescription = addCategoryCd
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(CategoryGridColumns - rowCells.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (pages.size > 1) {
                    AppPagerIndicator(
                        pageCount = pages.size,
                        currentPage = pagerState.currentPage,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Горизонтальная карусель выбора счёта с кнопкой быстрого создания нового счёта.
 *
 * @param title Заголовок секции («Счёт», «Откуда» или «Куда»).
 * @param accounts Список отображаемых счетов.
 * @param selectedAccountId Идентификатор выбранного счёта.
 * @param cardWidth Рассчитанная ширина карточки счёта.
 * @param onAccountSelected Вызывается при выборе счёта из списка.
 * @param onAddNewAccount Вызывается при нажатии на карточку создания/добавления счёта.
 * @param modifier Модификатор контейнера секции.
 * @param lazyListState Состояние прокрутки горизонтального списка.
 * @param showAddAccountButton Показывать ли карточку добавления нового счёта в конце списка.
 * @param isBalanceHidden Скрывать ли остатки на карточках счетов.
 * @param errorMessage Текст ошибки валидации под каруселью или `null`.
 */
@Composable
internal fun AccountSelectorSection(
    title: String,
    accounts: List<Account>,
    selectedAccountId: String?,
    cardWidth: Dp,
    onAccountSelected: (String) -> Unit,
    onAddNewAccount: () -> Unit,
    modifier: Modifier = Modifier,
    lazyListState: LazyListState = rememberLazyListState(),
    showAddAccountButton: Boolean = true,
    isBalanceHidden: Boolean = false,
    errorMessage: String? = null,
) {
    LaunchedEffect(selectedAccountId, accounts) {
        val selectedIndex = accounts.indexOfFirst { it.id == selectedAccountId }
        if (selectedIndex < 0) return@LaunchedEffect
        val layoutInfo = lazyListState.layoutInfo
        val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
        val isFullyVisible = visibleItem != null &&
                visibleItem.offset >= layoutInfo.viewportStartOffset &&
                visibleItem.offset + visibleItem.size <= layoutInfo.viewportEndOffset
        if (!isFullyVisible) {
            lazyListState.animateScrollToItem(selectedIndex)
        }
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (accounts.isEmpty()) {
            AddAccountCardItem(
                title = if (title == "Счёт") "Создать счёт" else "Добавить счёт",
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.width(cardWidth),
                onClick = onAddNewAccount
            )
        } else {
            LazyRow(
                state = lazyListState,
                horizontalArrangement = Arrangement.spacedBy(TransactionAccountCardSpacing)
            ) {
                items(accounts, key = { it.id }) { account ->
                    val isSelected = account.id == selectedAccountId
                    val accountStyle = remember(account.iconRes, account.type) {
                        AccountStyleRegistry.getStyle(account.iconRes, account.type)
                    }
                    AccountCardItem(
                        title = account.name,
                        balance = account.balance,
                        isBalanceHidden = isBalanceHidden,
                        accountStyle = accountStyle,
                        isSelected = isSelected,
                        isDefault = account.isDefault,
                        containerColor = if (isSelected) {
                            MaterialTheme.appColors.primaryTint
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        },
                        contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .width(cardWidth)
                            .animateItem(),
                        onClick = { onAccountSelected(account.id) }
                    )
                }
                if (showAddAccountButton) {
                    item(key = "add_account_button") {
                        AddAccountCardItem(
                            title = "Добавить счёт",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier
                                .width(cardWidth)
                                .animateItem(),
                            onClick = onAddNewAccount
                        )
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * Адаптивная секция выбора категории (для Расхода/Дохода) либо счёта списания «Откуда» (для Перевода).
 *
 * @param selectedType Текущий тип операции.
 * @param categories Отфильтрованный список категорий для активного типа.
 * @param selectedCategoryId Идентификатор выбранной категории.
 * @param accounts Список активных счетов пользователя.
 * @param selectedSourceAccountId Идентификатор выбранного счёта списания.
 * @param cardWidth Ширина карточки счёта в карусели «Откуда».
 * @param accountListState Состояние скролла списка счетов.
 * @param onCategoryClick Выбор или снятие категории.
 * @param onSourceAccountSelected Выбор счёта списания.
 * @param onAddNewAccount Переход к созданию нового счёта.
 * @param isBalanceHidden Скрывать ли остатки на карточках счетов.
 * @param modifier Модификатор контейнера секции.
 */
@Composable
internal fun TransactionCategoryOrSourceSection(
    selectedType: TransactionType,
    categories: List<Category>,
    selectedCategoryId: String?,
    accounts: List<Account>,
    selectedSourceAccountId: String?,
    cardWidth: Dp,
    accountListState: LazyListState,
    onCategoryClick: (String?) -> Unit,
    onSourceAccountSelected: (String) -> Unit,
    onAddNewAccount: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    onAddNewCategory: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(CategoryGridSpacing)
    ) {
        if (selectedType == TransactionType.TRANSFER && accounts.isNotEmpty()) {
            AccountSelectorSection(
                title = "Откуда",
                accounts = accounts,
                selectedAccountId = selectedSourceAccountId,
                cardWidth = cardWidth,
                onAccountSelected = onSourceAccountSelected,
                onAddNewAccount = onAddNewAccount,
                lazyListState = accountListState,
                showAddAccountButton = false,
                isBalanceHidden = isBalanceHidden,
            )
        } else if (selectedType != TransactionType.TRANSFER) {
            CategoryGridSection(
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                isIncome = selectedType == TransactionType.INCOME,
                onCategoryClick = onCategoryClick,
                onAddNewCategory = onAddNewCategory,
            )
        }
    }
}

/**
 * Раннее пояснение в секции «Куда», когда для перевода доступно меньше двух счетов.
 */
@Composable
internal fun TransferMissingAccountCard(
    hasOneAccount: Boolean,
    isErrorHighlighted: Boolean,
    onCreateAccount: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor = if (isErrorHighlighted) {
        colors.errorContainer
    } else {
        colors.surfaceVariant.copy(alpha = 0.55f)
    }
    val contentColor = if (isErrorHighlighted) {
        colors.onErrorContainer
    } else {
        colors.onSurface
    }
    val secondaryColor = if (isErrorHighlighted) {
        colors.onErrorContainer.copy(alpha = 0.85f)
    } else {
        colors.onSurfaceVariant
    }
    val borderColor = if (isErrorHighlighted) {
        colors.error.copy(alpha = 0.5f)
    } else {
        colors.outline.copy(alpha = 0.2f)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "Куда",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        painter = painterResource(
                            if (isErrorHighlighted) AppIcons.Info else AppIcons.Wallet
                        ),
                        contentDescription = null,
                        tint = if (isErrorHighlighted) colors.error else colors.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(
                                if (hasOneAccount) {
                                    R.string.transfer_need_second_account_title
                                } else {
                                    R.string.transfer_need_accounts_title
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                        )
                        Text(
                            text = stringResource(
                                if (hasOneAccount) {
                                    R.string.transfer_need_second_account_subtitle
                                } else {
                                    R.string.transfer_need_accounts_subtitle
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryColor,
                        )
                    }
                }

                if (onCreateAccount != null) {
                    FilledTonalButton(
                        onClick = onCreateAccount,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (hasOneAccount) {
                                    R.string.transfer_create_second_account
                                } else {
                                    R.string.transfer_create_account
                                }
                            ),
                        )
                    }
                }
            }
        }
    }
}