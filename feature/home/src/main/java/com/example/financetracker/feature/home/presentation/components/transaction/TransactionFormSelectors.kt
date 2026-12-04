package com.example.financetracker.feature.home.presentation.components.transaction

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.AccountCardItem
import com.example.financetracker.core.uikit.components.account.AddAccountCardItem
import com.example.financetracker.core.uikit.components.account.getIconRes
import com.example.financetracker.core.uikit.components.category.CategoryIconChip
import com.example.financetracker.core.uikit.components.indicator.AppPagerIndicator
import com.example.financetracker.core.uikit.theme.InkPrimary
import com.example.financetracker.core.uikit.theme.PrimaryTint
import kotlin.collections.chunked
import kotlin.collections.forEach
import kotlin.collections.getOrNull
import kotlin.collections.isNotEmpty
import kotlin.collections.orEmpty

/** Расстояние между элементами в сетке категорий */
private val CategoryGridSpacing = 8.dp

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

/**
 * Постраничная сетка выбора категории (2 ряда по 4 элемента на странице).
 *
 * @param categories Отфильтрованный по типу операции список категорий.
 * @param selectedCategoryId Идентификатор выбранной категории или `null`.
 * @param isIncome Режим дохода (позволяет снять выбор повторным тапом).
 * @param onCategoryClick Вызывается при выборе или снятии категории.
 * @param modifier Модификатор контейнера секции.
 */
@Composable
internal fun CategoryGridSection(
    categories: List<Category>,
    selectedCategoryId: String?,
    isIncome: Boolean,
    onCategoryClick: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CategoryGridSpacing)
    ) {
        Text(
            text = if (isIncome) "Категория (необязательно)" else "Категория",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Заранее группируем категории на страницы (8) и ряды (по 4)
        val pages = remember(categories) {
            categories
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
                    modifier = Modifier.fillMaxWidth()
                ) { pageIndex ->
                    val pageRows = pages[pageIndex]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(CategoryGridSpacing)
                    ) {
                        repeat(CategoryGridRows) { rowIndex ->
                            val rowCategories = pageRows.getOrNull(rowIndex).orEmpty()
                            if (rowCategories.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(CategoryGridSpacing)
                                ) {
                                    rowCategories.forEach { category ->
                                        val isSelected = category.id == selectedCategoryId
                                        Box(modifier = Modifier.weight(1f)) {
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
                                    }
                                    repeat(CategoryGridColumns - rowCategories.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            } else {
                                // Сохраняем фиксированную высоту второго ряда без кликов и TalkBack-фокуса
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(CategoryGridSpacing)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .alpha(0f)
                                            .clearAndSetSemantics {}
                                    ) {
                                        CategoryIconChip(
                                            iconRes = null,
                                            title = " ",
                                            isSelected = false,
                                            enabled = false,
                                            onClick = {}
                                        )
                                    }
                                    repeat(CategoryGridColumns - 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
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
    errorMessage: String? = null,
) {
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
                    AccountCardItem(
                        title = account.name,
                        balance = account.balance,
                        accountIcon = account.type.getIconRes(),
                        isSelected = isSelected,
                        isDefault = account.isDefault,
                        containerColor = if (isSelected) {
                            PrimaryTint
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        },
                        contentColor = if (isSelected) {
                            InkPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.width(cardWidth),
                        onClick = { onAccountSelected(account.id) }
                    )
                }
                if (showAddAccountButton) {
                    item(key = "add_account_button") {
                        AddAccountCardItem(
                            title = "Добавить счёт",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.width(cardWidth),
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
    modifier: Modifier = Modifier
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
                showAddAccountButton = false
            )
        } else if (selectedType != TransactionType.TRANSFER) {
            CategoryGridSection(
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                isIncome = selectedType == TransactionType.INCOME,
                onCategoryClick = onCategoryClick
            )
        }
    }
}