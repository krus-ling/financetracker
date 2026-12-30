package com.example.financetracker.feature.home.presentation.home.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.state.AppEmptyStateCard
import com.example.financetracker.core.uikit.components.text.AmountText
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.feature.home.R
import com.example.financetracker.feature.home.domain.history.FilteredHistorySummary
import com.example.financetracker.feature.home.domain.history.HistoryPeriodFilter
import com.example.financetracker.feature.home.domain.history.HistorySortOrder
import com.example.financetracker.feature.home.domain.history.TransactionHistoryFilter

private val HistoryPanelShape = RoundedCornerShape(14.dp)

/**
 * Заголовок истории с кнопками поиска и фильтров.
 * Подсвечивает поиск при открытом поле или заданном запросе и показывает число активных фильтров.
 */
@Composable
internal fun HomeHistoryHeader(
    isSearchVisible: Boolean,
    hasSearchQuery: Boolean,
    activeFilterCount: Int,
    onToggleSearch: () -> Unit,
    onOpenFilters: () -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val searchActive = isSearchVisible || hasSearchQuery
    val filtersActive = activeFilterCount > 0
    val inactiveBorder = colors.outline.copy(alpha = 0.5f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.history_section_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (searchActive) appColors.primaryTint else colors.surface)
                    .border(1.dp, if (searchActive) appColors.primaryAccent else inactiveBorder, CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleSearch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(AppIcons.Search),
                    contentDescription = stringResource(R.string.history_search_cd),
                    tint = if (searchActive) appColors.primaryAccent else colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(if (filtersActive) appColors.primaryTint else colors.surface)
                    .border(1.dp, if (filtersActive) appColors.primaryAccent else inactiveBorder, CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenFilters)
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.history_filters_button),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (filtersActive) appColors.primaryAccent else colors.onSurfaceVariant,
                )
                if (filtersActive) {
                    Box(
                        modifier = Modifier.size(18.dp).background(appColors.primaryAccent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = activeFilterCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Раскрываемое поле поиска с внешним состоянием [query] и кнопкой очистки.
 * [focusRequester] позволяет перевести фокус в поле после раскрытия.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeHistorySearchBar(
    visible: Boolean,
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
    shouldRequestFocus: Boolean = false,
    onFocusRequested: () -> Unit = {},
    onFocusGained: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val searchLabel = stringResource(R.string.history_search_cd)
    val textStyle = MaterialTheme.typography.bodyMedium

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        LaunchedEffect(shouldRequestFocus) {
            if (shouldRequestFocus) {
                focusRequester.requestFocus()
                onFocusRequested()
            }
        }

        val isImeVisible = WindowInsets.isImeVisible
        var wasImeVisible by remember { mutableStateOf(false) }
        LaunchedEffect(isImeVisible) {
            if (wasImeVisible && !isImeVisible) {
                focusManager.clearFocus(force = true)
            }
            wasImeVisible = isImeVisible
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 4.dp)
                .height(44.dp)
                .clip(HistoryPanelShape)
                .background(colors.surface)
                .border(1.dp, colors.outline.copy(alpha = 0.6f), HistoryPanelShape)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(AppIcons.Search),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f)
                    .focusRequester(focusRequester)
                    .onFocusChanged { if (it.isFocused) onFocusGained() }
                    .semantics { contentDescription = searchLabel },
                textStyle = textStyle.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.history_search_placeholder),
                                color = colors.onSurfaceVariant,
                                style = textStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClearQuery),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(AppIcons.Close),
                        contentDescription = stringResource(R.string.history_search_clear_cd),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/**
 * Горизонтальная лента активных условий. Клик по чипу открывает фильтры,
 * а кнопка закрытия убирает только условие, которое представляет этот чип.
 */
@Composable
internal fun HomeHistoryActiveChipsRow(
    filter: TransactionHistoryFilter,
    accountsMap: Map<String, Account>,
    categoriesMap: Map<String, Category>,
    onOpenFilters: () -> Unit,
    onUpdateFilter: (TransactionHistoryFilter) -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    if (!filter.hasActiveFilters) return

    val chips = historyFilterChips(filter, accountsMap, categoriesMap)
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(chips, key = { it.id }) { chip ->
            HistoryFilterChip(
                label = chip.label,
                onClick = onOpenFilters,
                onRemove = { onUpdateFilter(chip.filterOnRemoval) },
            )
        }
    }
}

/** Подпись, стабильный ключ и состояние фильтра после удаления одного условия. */
private data class HistoryFilterChipData(
    val id: String,
    val label: String,
    val filterOnRemoval: TransactionHistoryFilter,
)

/** Собирает чипы для активных условий и вычисляет фильтр после удаления каждого чипа. */
@Composable
private fun historyFilterChips(
    filter: TransactionHistoryFilter,
    accountsMap: Map<String, Account>,
    categoriesMap: Map<String, Category>,
): List<HistoryFilterChipData> = buildList {
    filter.type?.let { type ->
        val label = when (type) {
            TransactionType.EXPENSE -> R.string.history_filter_type_expense
            TransactionType.INCOME -> R.string.history_filter_type_income
            TransactionType.TRANSFER -> R.string.history_filter_type_transfer
        }
        add(HistoryFilterChipData("type", stringResource(label), filter.copy(type = null)))
    }
    val periodLabel = when (filter.period) {
        HistoryPeriodFilter.ALL -> null
        HistoryPeriodFilter.WEEK -> R.string.history_filter_period_week
        HistoryPeriodFilter.MONTH -> R.string.history_filter_period_month
        HistoryPeriodFilter.YEAR -> R.string.history_filter_period_year
    }
    if (periodLabel != null) {
        add(HistoryFilterChipData("period", stringResource(periodLabel), filter.copy(period = HistoryPeriodFilter.ALL)))
    }
    filter.accountIds.forEach { id ->
        val label = accountsMap[id]?.name ?: stringResource(R.string.history_filter_unknown_account)
        add(HistoryFilterChipData("account:$id", label, filter.copy(accountIds = filter.accountIds - id)))
    }
    filter.categoryIds.forEach { id ->
        val label = categoriesMap[id]?.name ?: stringResource(R.string.history_filter_unknown_category)
        add(HistoryFilterChipData("category:$id", label, filter.copy(categoryIds = filter.categoryIds - id)))
    }
    historyAmountLabel(filter.minAmount, filter.maxAmount)?.let { label ->
        add(HistoryFilterChipData("amount", label, filter.copy(minAmount = null, maxAmount = null)))
    }
    val sortLabel = when (filter.sortOrder) {
        HistorySortOrder.NEWEST -> null
        HistorySortOrder.OLDEST -> R.string.history_filter_sort_oldest
        HistorySortOrder.AMOUNT_DESC -> R.string.history_filter_sort_amount_desc
        HistorySortOrder.AMOUNT_ASC -> R.string.history_filter_sort_amount_asc
    }
    if (sortLabel != null) {
        add(HistoryFilterChipData("sort", stringResource(sortLabel), filter.copy(sortOrder = HistorySortOrder.NEWEST)))
    }
}

/** Быстрый чип-переключатель точного совпадения суммы при числовом поисковом запросе. */
@Composable
internal fun HomeHistoryExactAmountQuickChip(
    queryAmount: Money,
    isExactActive: Boolean,
    onToggle: () -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val label = stringResource(
        R.string.history_filter_amount_exact_chip,
        AmountFormatter.format(queryAmount),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .clip(CircleShape)
                .background(if (isExactActive) appColors.primaryTint else colors.surface)
                .border(
                    width = 1.dp,
                    color = if (isExactActive) appColors.primaryAccent else colors.outline.copy(alpha = 0.5f),
                    shape = CircleShape,
                )
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isExactActive) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isExactActive) appColors.primaryAccent else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Формирует подпись диапазона, точной суммы или одной заданной границы суммы. */
@Composable
private fun historyAmountLabel(min: Money?, max: Money?): String? = when {
    min != null && max != null && min == max -> stringResource(
        R.string.history_filter_amount_exact_chip,
        AmountFormatter.format(min),
    )
    min != null && max != null -> stringResource(
        R.string.history_filter_amount_chip,
        AmountFormatter.format(min),
        AmountFormatter.format(max),
    )
    min != null -> stringResource(R.string.history_filter_amount_min_chip, AmountFormatter.format(min))
    max != null -> stringResource(R.string.history_filter_amount_max_chip, AmountFormatter.format(max))
    else -> null
}

/** Рисует чип с отдельными действиями открытия фильтров и удаления условия. */
@Composable
private fun HistoryFilterChip(
    label: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val appColors = MaterialTheme.appColors
    Row(
        modifier = Modifier.height(32.dp)
            .clip(CircleShape)
            .background(appColors.primaryTint)
            .border(1.dp, appColors.primaryAccent, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 10.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.widthIn(max = 160.dp),
            style = MaterialTheme.typography.labelMedium,
            color = appColors.primaryAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier.size(28.dp).clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(AppIcons.Close),
                contentDescription = stringResource(R.string.history_filter_remove_chip_cd),
                tint = appColors.primaryAccent,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/**
 * Сводка результатов поиска с количеством операций и суммами доходов и расходов.
 * При [isBalanceHidden] суммы маскируются. Кнопка [onResetAll] сбрасывает поиск и фильтры.
 */
@Composable
internal fun HomeHistoryResultsSummary(
    summary: FilteredHistorySummary,
    isBalanceHidden: Boolean,
    onResetAll: () -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 4.dp)
            .clip(HistoryPanelShape)
            .background(colors.surfaceVariant.copy(alpha = 0.6f))
            .border(1.dp, colors.outline.copy(alpha = 0.4f), HistoryPanelShape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = formatFoundOperations(summary.totalCount),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            HistorySummaryAmounts(summary = summary, isBalanceHidden = isBalanceHidden)
        }
        Text(
            text = stringResource(R.string.history_reset_button),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.appColors.primaryAccent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clip(CircleShape)
                .clickable(role = Role.Button, onClick = onResetAll)
                .padding(horizontal = 6.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun formatFoundOperations(count: Int): String {
    val absCount = kotlin.math.abs(count)
    val mod10 = absCount % 10
    val mod100 = absCount % 100
    val resId = when {
        mod10 == 1 && mod100 != 11 -> R.string.history_found_operations_one
        mod10 in 2..4 && mod100 !in 12..14 -> R.string.history_found_operations_few
        else -> R.string.history_found_operations_many
    }
    return stringResource(resId, count)
}

/** Рисует суммы доходов и расходов, их маски или подпись для результата из переводов. */
@Composable
private fun HistorySummaryAmounts(summary: FilteredHistorySummary, isBalanceHidden: Boolean) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.labelMedium
    val hasExpense = summary.totalExpense.isPositive
    val hasIncome = summary.totalIncome.isPositive

    if (summary.totalCount > 0 && summary.totalExpense.isZero && summary.totalIncome.isZero) {
        Text(
            text = stringResource(R.string.history_summary_transfers_only),
            style = style,
            color = colors.onSurfaceVariant,
        )
    } else if (hasExpense || hasIncome) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (hasExpense) {
                Box(
                    modifier = Modifier
                        .background(
                            color = colors.error.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    AmountText(
                        amount = summary.totalExpense,
                        type = TransactionType.EXPENSE,
                        style = style,
                        color = colors.error,
                        isHidden = isBalanceHidden,
                    )
                }
            }
            if (hasIncome) {
                Box(
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.appColors.income.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    AmountText(
                        amount = summary.totalIncome,
                        type = TransactionType.INCOME,
                        style = style,
                        color = MaterialTheme.appColors.income,
                        isHidden = isBalanceHidden,
                    )
                }
            }
        }
    }
}

/** Показывает пустой результат поиска и действие для сброса активных условий. */
@Composable
internal fun HomeHistoryEmptySearchCard(
    onResetAll: () -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    AppEmptyStateCard(
        iconRes = AppIcons.Search,
        title = stringResource(R.string.history_empty_search_title),
        description = stringResource(R.string.history_empty_search_subtitle),
        modifier = modifier.padding(horizontal = horizontalPadding),
        actionLabel = stringResource(R.string.history_reset_filters_button),
        onActionClick = onResetAll,
    )
}

/** Светлое превью панели истории с активным поиском и результатами. */
@Preview(name = "Результаты — светлая тема", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun HomeHistoryControlsLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        HomeHistoryControlsPreview(showResults = true)
    }
}

/** Тёмное превью панели истории с фильтром по сумме и пустым результатом. */
@Preview(name = "Пустой результат — тёмная тема", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeHistoryControlsDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        HomeHistoryControlsPreview(showResults = false)
    }
}

/** Собирает компоненты истории в одном превью для проверки отступов и выравнивания. */
@Composable
private fun HomeHistoryControlsPreview(showResults: Boolean) {
    val filter = if (showResults) {
        TransactionHistoryFilter(
            query = "Кофе",
            period = HistoryPeriodFilter.MONTH,
            accountIds = setOf("main"),
            categoryIds = setOf("cafe"),
        )
    } else {
        TransactionHistoryFilter(minAmount = Money.ofMajor(5_000))
    }
    val focusRequester = remember { FocusRequester() }
    val horizontalPadding = 16.dp
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HomeHistoryHeader(
                isSearchVisible = true,
                hasSearchQuery = filter.query.isNotBlank(),
                activeFilterCount = filter.activeFilterCount,
                onToggleSearch = {},
                onOpenFilters = {},
                horizontalPadding = horizontalPadding,
            )
            HomeHistorySearchBar(
                visible = true,
                query = filter.query,
                focusRequester = focusRequester,
                onQueryChange = {},
                onClearQuery = {},
                horizontalPadding = horizontalPadding,
            )
            HomeHistoryActiveChipsRow(
                filter = filter,
                accountsMap = previewHistoryAccounts,
                categoriesMap = previewHistoryCategories,
                onOpenFilters = {},
                onUpdateFilter = {},
                horizontalPadding = horizontalPadding,
            )
            if (showResults) {
                HomeHistoryResultsSummary(
                    summary = previewHistorySummary,
                    isBalanceHidden = false,
                    onResetAll = {},
                    horizontalPadding = horizontalPadding,
                )
            } else {
                HomeHistoryEmptySearchCard(onResetAll = {}, horizontalPadding = horizontalPadding)
            }
        }
    }
}

private val previewHistoryAccounts = mapOf("main" to Account("main", "Основная карта", Money.ZERO))
private val previewHistoryCategories = mapOf(
    "cafe" to Category("cafe", "Кафе", CategoryType.EXPENSE, "ic_category_cafe"),
)
private val previewHistorySummary = FilteredHistorySummary(
    totalCount = 3,
    totalExpense = Money.ofMajor(1_450),
    totalIncome = Money.ofMajor(500),
)
private val PreviewHorizontalPadding = 16.dp

/** Сравнивает заголовок без условий и с поисковым запросом и активными фильтрами. */
@Preview(name = "Заголовок", widthDp = 360, locale = "ru")
@Composable
private fun HomeHistoryHeaderPreview() {
    HistoryComponentPreviewSurface {
        listOf(0, 3).forEach { count ->
            HomeHistoryHeader(
                isSearchVisible = false,
                hasSearchQuery = count > 0,
                activeFilterCount = count,
                onToggleSearch = {},
                onOpenFilters = {},
                horizontalPadding = PreviewHorizontalPadding,
            )
        }
    }
}

/** Показывает плейсхолдер и кнопку очистки в поле с введённым запросом. */
@Preview(name = "Поиск", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeHistorySearchBarPreview() {
    HistoryComponentPreviewSurface {
        listOf("", "Кофе").forEach { query ->
            HomeHistorySearchBar(
                visible = true,
                query = query,
                focusRequester = remember { FocusRequester() },
                onQueryChange = {},
                onClearQuery = {},
                horizontalPadding = PreviewHorizontalPadding,
            )
        }
    }
}

/** Показывает ленту активных фильтров по типу, периоду, счёту и категории. */
@Preview(name = "Активные фильтры", widthDp = 360, locale = "ru")
@Composable
private fun HomeHistoryActiveChipsRowPreview() {
    HistoryComponentPreviewSurface {
        HomeHistoryActiveChipsRow(
            filter = TransactionHistoryFilter(
                type = TransactionType.EXPENSE,
                period = HistoryPeriodFilter.MONTH,
                accountIds = setOf("main"),
                categoryIds = setOf("cafe"),
            ),
            accountsMap = previewHistoryAccounts,
            categoriesMap = previewHistoryCategories,
            onOpenFilters = {},
            onUpdateFilter = {},
            horizontalPadding = PreviewHorizontalPadding,
        )
    }
}

/** Показывает подписи чипов, сформированные для счёта, суммы и сортировки. */
@Preview(name = "Подписи фильтров", widthDp = 360, locale = "ru")
@Composable
private fun HistoryFilterChipsPreview() {
    HistoryComponentPreviewSurface {
        val chips = historyFilterChips(
            filter = TransactionHistoryFilter(
                accountIds = setOf("main"),
                maxAmount = Money.ofMajor(5_000),
                sortOrder = HistorySortOrder.OLDEST,
            ),
            accountsMap = previewHistoryAccounts,
            categoriesMap = previewHistoryCategories,
        )
        FlowRow(
            modifier = Modifier.padding(horizontal = PreviewHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chips.forEach { chip ->
                HistoryFilterChip(label = chip.label, onClick = {}, onRemove = {})
            }
        }
    }
}

/** Показывает подписи диапазона суммы, нижней границы и верхней границы. */
@Preview(name = "Границы суммы", widthDp = 360, locale = "ru")
@Composable
private fun HistoryAmountLabelPreview() {
    val min = Money.ofMajor(500)
    val max = Money.ofMajor(5_000)
    HistoryComponentPreviewSurface(horizontalPadding = PreviewHorizontalPadding) {
        listOf(min to max, min to null, null to max).forEach { (lower, upper) ->
            historyAmountLabel(lower, upper)?.let { label ->
                HistoryFilterChip(label = label, onClick = {}, onRemove = {})
            }
        }
    }
}

/** Показывает отдельный чип периода с кнопкой удаления. */
@Preview(name = "Чип фильтра", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HistoryFilterChipPreview() {
    HistoryComponentPreviewSurface(horizontalPadding = PreviewHorizontalPadding) {
        HistoryFilterChip(
            label = stringResource(R.string.history_filter_period_month),
            onClick = {},
            onRemove = {},
        )
    }
}

/** Показывает карточку количества найденных операций, сумм и кнопки сброса. */
@Preview(name = "Сводка результатов", widthDp = 360, locale = "ru")
@Composable
private fun HomeHistoryResultsSummaryPreview() {
    HistoryComponentPreviewSurface {
        HomeHistoryResultsSummary(
            summary = previewHistorySummary,
            isBalanceHidden = false,
            onResetAll = {},
            horizontalPadding = PreviewHorizontalPadding,
        )
    }
}

/** Показывает обычные суммы, маскировку баланса и состояние с одними переводами. */
@Preview(name = "Суммы и маскировка", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HistorySummaryAmountsPreview() {
    HistoryComponentPreviewSurface(horizontalPadding = PreviewHorizontalPadding) {
        HistorySummaryAmounts(summary = previewHistorySummary, isBalanceHidden = false)
        HistorySummaryAmounts(summary = previewHistorySummary, isBalanceHidden = true)
        HistorySummaryAmounts(summary = FilteredHistorySummary(totalCount = 2), isBalanceHidden = false)
    }
}

/** Показывает карточку пустого результата с действием сброса. */
@Preview(name = "Пустой результат", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeHistoryEmptySearchCardPreview() {
    HistoryComponentPreviewSurface {
        HomeHistoryEmptySearchCard(onResetAll = {}, horizontalPadding = PreviewHorizontalPadding)
    }
}

/** Оборачивает отдельный компонент в тему и фон, заданные конфигурацией превью. */
@Composable
private fun HistoryComponentPreviewSurface(
    horizontalPadding: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    FinancetrackerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content()
            }
        }
    }
}
