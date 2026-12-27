package com.example.financetracker.feature.home.presentation.sheets.history

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.AccountIcon
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.components.input.AmountInputField
import com.example.financetracker.core.uikit.components.selector.AppSegmentedControl
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.core.uikit.util.toMoneyOrNull
import com.example.financetracker.feature.home.R
import com.example.financetracker.feature.home.domain.history.HistoryPeriodFilter
import com.example.financetracker.feature.home.domain.history.HistorySortOrder
import com.example.financetracker.feature.home.domain.history.TransactionHistoryFilter

private val HistoryFilterSaver = listSaver<TransactionHistoryFilter, Any?>(
    save = { f ->
        listOf(
            f.query,
            f.type?.name,
            f.period.name,
            ArrayList(f.accountIds),
            ArrayList(f.categoryIds),
            f.minAmount?.minorUnits,
            f.maxAmount?.minorUnits,
            f.sortOrder.name,
        )
    },
    restore = { list ->
        @Suppress("UNCHECKED_CAST")
        TransactionHistoryFilter(
            query = list[0] as String,
            type = (list[1] as String?)?.let(TransactionType::valueOf),
            period = HistoryPeriodFilter.valueOf(list[2] as String),
            accountIds = (list[3] as List<String>).toSet(),
            categoryIds = (list[4] as List<String>).toSet(),
            minAmount = (list[5] as Long?)?.let(::Money),
            maxAmount = (list[6] as Long?)?.let(::Money),
            sortOrder = HistorySortOrder.valueOf(list[7] as String),
        )
    },
)

/**
 * Редактирует черновик фильтра истории и показывает число совпадений.
 *
 * @param initialFilter Фильтр, применённый на момент открытия шторки.
 * @param accounts Счета, доступные для выбора.
 * @param categories Категории, доступные для выбора.
 * @param onCountMatches Вычисляет число операций для черновика.
 * @param onApply Принимает подтверждённый фильтр.
 * @param onDismiss Закрывает шторку.
 */
@Composable
internal fun HistoryFilterBottomSheet(
    initialFilter: TransactionHistoryFilter,
    accounts: List<Account>,
    categories: List<Category>,
    onCountMatches: suspend (TransactionHistoryFilter) -> Int,
    onApply: (TransactionHistoryFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by rememberSaveable(stateSaver = HistoryFilterSaver) {
        mutableStateOf(
            if (initialFilter.type == TransactionType.TRANSFER) {
                initialFilter.copy(categoryIds = emptySet())
            } else {
                initialFilter
            }
        )
    }
    var minAmountText by rememberSaveable {
        mutableStateOf(initialFilter.minAmount?.let(AmountFormatter::formatForInput).orEmpty())
    }
    var maxAmountText by rememberSaveable {
        mutableStateOf(initialFilter.maxAmount?.let(AmountFormatter::formatForInput).orEmpty())
    }

    val minAmount = draft.minAmount
    val maxAmount = draft.maxAmount
    val isAmountRangeInvalid = minAmount != null && maxAmount != null && minAmount > maxAmount

    val countMatches by rememberUpdatedState(onCountMatches)
    var matchingCount by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(draft, isAmountRangeInvalid) {
        matchingCount = if (isAmountRangeInvalid) null else countMatches(draft)
    }

    HistoryFilterSheetFrame(
        hasActiveFilters = draft.hasActiveFilters,
        matchingCount = matchingCount,
        isPrimaryEnabled = !isAmountRangeInvalid,
        onClear = {
            draft = TransactionHistoryFilter(query = initialFilter.query)
            minAmountText = ""
            maxAmountText = ""
        },
        onApply = { onApply(draft) },
        onDismiss = onDismiss,
    ) { clearFocus ->
        HistoryFilterSections(
            draft = draft,
            accounts = accounts,
            categories = categories,
            minAmountText = minAmountText,
            maxAmountText = maxAmountText,
            isAmountRangeInvalid = isAmountRangeInvalid,
            onDraftChange = { draft = it },
            onMinAmountChange = { value ->
                minAmountText = value
                draft = draft.copy(minAmount = value.toMoneyOrNull()?.takeIf { it.isPositive || it.isZero })
            },
            onMaxAmountChange = { value ->
                maxAmountText = value
                draft = draft.copy(maxAmount = value.toMoneyOrNull()?.takeIf { it.isPositive || it.isZero })
            },
            onAmountDone = clearFocus,
        )
    }
}

/** Показывает заголовок, очистку и кнопку применения с текущим числом совпадений. */
@Composable
private fun HistoryFilterSheetFrame(
    hasActiveFilters: Boolean,
    matchingCount: Int?,
    onClear: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    isPrimaryEnabled: Boolean = true,
    content: @Composable ColumnScope.(clearFocus: () -> Unit) -> Unit,
) {
    AppFormBottomSheet(
        title = stringResource(R.string.history_filter_sheet_title),
        onDismiss = onDismiss,
        isPrimaryEnabled = isPrimaryEnabled,
        titleTrailingContent = {
            Row(
                modifier = Modifier.height(36.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = hasActiveFilters,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    TextButton(
                        onClick = onClear,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.history_filter_clear),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        },
        primaryButtonText = matchingCount?.let { stringResource(R.string.history_filter_apply, it) }
            ?: stringResource(R.string.history_filters_button),
        onPrimaryClick = {
            if (isPrimaryEnabled) {
                onApply()
                true
            } else {
                false
            }
        },
        content = content,
    )
}

/** Показывает условия фильтра и передаёт изменения черновика в шторку. */
@Composable
private fun HistoryFilterSections(
    draft: TransactionHistoryFilter,
    accounts: List<Account>,
    categories: List<Category>,
    minAmountText: String,
    maxAmountText: String,
    onDraftChange: (TransactionHistoryFilter) -> Unit,
    onMinAmountChange: (String) -> Unit,
    onMaxAmountChange: (String) -> Unit,
    onAmountDone: () -> Unit,
    isAmountRangeInvalid: Boolean = false,
) {
    HistoryFilterSection(title = stringResource(R.string.history_filter_type_label)) {
        val types = listOf(null, TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER)
        val labels = types.associateWith { stringResource(it.filterLabelRes()) }
        AppSegmentedControl(
            items = types,
            selectedItem = draft.type,
            onItemSelected = { type -> onDraftChange(draft.withType(type, categories)) },
            label = { type -> labels.getValue(type) },
        )
    }

    HistoryFilterOptions(title = stringResource(R.string.history_filter_period_label)) {
        HistoryPeriodFilter.entries.forEach { period ->
            HistoryFilterOption(
                label = stringResource(period.filterLabelRes()),
                selected = period == draft.period,
                onClick = { onDraftChange(draft.copy(period = period)) },
            )
        }
    }

    if (accounts.isNotEmpty()) {
        HistoryFilterOptions(title = stringResource(R.string.history_filter_accounts_label)) {
            accounts.forEach { account ->
                HistoryFilterOption(
                    label = account.name,
                    selected = account.id in draft.accountIds,
                    onClick = { onDraftChange(draft.copy(accountIds = draft.accountIds.toggle(account.id))) },
                    leadingIcon = {
                        AccountIcon(
                            iconRes = account.iconRes,
                            accountType = account.type,
                            size = 20.dp,
                        )
                    },
                )
            }
        }
    }

    val categoryType = draft.type.toCategoryType()
    if (draft.type != TransactionType.TRANSFER && categories.isNotEmpty()) {
        if (categoryType == null) {
            val expenseCategories = categories.filter { it.type == CategoryType.EXPENSE }
            val incomeCategories = categories.filter { it.type == CategoryType.INCOME }
            HistoryFilterSection(title = stringResource(R.string.history_filter_categories_label)) {
                if (expenseCategories.isNotEmpty()) {
                    HistoryCategoryGroup(
                        subtitle = stringResource(R.string.history_filter_categories_expense),
                        categories = expenseCategories,
                        selectedCategoryIds = draft.categoryIds,
                        onToggleCategory = { id ->
                            onDraftChange(draft.copy(categoryIds = draft.categoryIds.toggle(id)))
                        },
                    )
                }
                if (incomeCategories.isNotEmpty()) {
                    HistoryCategoryGroup(
                        subtitle = stringResource(R.string.history_filter_categories_income),
                        categories = incomeCategories,
                        selectedCategoryIds = draft.categoryIds,
                        onToggleCategory = { id ->
                            onDraftChange(draft.copy(categoryIds = draft.categoryIds.toggle(id)))
                        },
                    )
                }
            }
        } else {
            val visibleCategories = categories.filter { it.type == categoryType }
            if (visibleCategories.isNotEmpty()) {
                HistoryFilterOptions(title = stringResource(R.string.history_filter_categories_label)) {
                    visibleCategories.forEach { category ->
                        HistoryFilterOption(
                            label = category.name,
                            selected = category.id in draft.categoryIds,
                            onClick = { onDraftChange(draft.copy(categoryIds = draft.categoryIds.toggle(category.id))) },
                            leadingIcon = { CategoryIcon(iconRes = category.iconRes, size = 20.dp) },
                        )
                    }
                }
            }
        }
    }

    HistoryFilterSection(title = stringResource(R.string.history_filter_amount_label)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AmountInputField(
                value = minAmountText,
                onValueChange = onMinAmountChange,
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.history_filter_amount_from),
                isError = isAmountRangeInvalid,
                onDone = onAmountDone,
            )
            AmountInputField(
                value = maxAmountText,
                onValueChange = onMaxAmountChange,
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.history_filter_amount_to),
                isError = isAmountRangeInvalid,
                onDone = onAmountDone,
            )
        }
        if (isAmountRangeInvalid) {
            Text(
                text = stringResource(R.string.history_filter_amount_range_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    HistoryFilterOptions(title = stringResource(R.string.history_filter_sort_label)) {
        HistorySortOrder.entries.forEach { order ->
            HistoryFilterOption(
                label = stringResource(order.filterLabelRes()),
                selected = order == draft.sortOrder,
                onClick = { onDraftChange(draft.copy(sortOrder = order)) },
            )
        }
    }
}

/** Размещает подпись над содержимым секции. */
@Composable
private fun HistoryFilterSection(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        content()
    }
}

/** Переносит варианты фильтра на следующие строки при нехватке ширины. */
@Composable
private fun HistoryFilterOptions(title: String, content: @Composable () -> Unit) {
    HistoryFilterSection(title) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            content()
        }
    }
}

/** Подписанная подгруппа категорий («Расходы» / «Доходы») при выбранном типе «Все». */
@Composable
private fun HistoryCategoryGroup(
    subtitle: String,
    categories: List<Category>,
    selectedCategoryIds: Set<String>,
    onToggleCategory: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            categories.forEach { category ->
                HistoryFilterOption(
                    label = category.name,
                    selected = category.id in selectedCategoryIds,
                    onClick = { onToggleCategory(category.id) },
                    leadingIcon = { CategoryIcon(iconRes = category.iconRes, size = 20.dp) },
                )
            }
        }
    }
}

/** Показывает вариант фильтра и его состояние выбора. */
@Composable
private fun HistoryFilterOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = leadingIcon,
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surface,
            labelColor = colors.onSurfaceVariant,
            selectedContainerColor = appColors.primaryTint,
            selectedLabelColor = appColors.primaryAccent,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.outline.copy(alpha = 0.5f),
            selectedBorderColor = appColors.primaryAccent,
        ),
    )
}

/** Меняет тип операции и убирает категории, недоступные для выбранного типа. */
private fun TransactionHistoryFilter.withType(
    type: TransactionType?,
    categories: List<Category>,
): TransactionHistoryFilter {
    val categoryType = type.toCategoryType()
    val compatibleIds = when {
        type == TransactionType.TRANSFER -> emptySet()
        categoryType == null -> categoryIds
        else -> categories
            .filter { it.type == categoryType && it.id in categoryIds }
            .mapTo(mutableSetOf()) { it.id }
    }
    return copy(type = type, categoryIds = compatibleIds)
}

/** Возвращает тип категории для дохода или расхода. */
private fun TransactionType?.toCategoryType(): CategoryType? = when (this) {
    TransactionType.EXPENSE -> CategoryType.EXPENSE
    TransactionType.INCOME -> CategoryType.INCOME
    TransactionType.TRANSFER, null -> null
}

/** Переключает принадлежность идентификатора к набору выбранных значений. */
private fun Set<String>.toggle(id: String): Set<String> = if (id in this) this - id else this + id

/** Возвращает ресурс подписи сегмента типа операции. */
private fun TransactionType?.filterLabelRes(): Int = when (this) {
    null -> R.string.history_filter_type_all
    TransactionType.EXPENSE -> R.string.history_filter_type_expense
    TransactionType.INCOME -> R.string.history_filter_type_income
    TransactionType.TRANSFER -> R.string.history_filter_type_transfer
}

/** Возвращает ресурс подписи периода истории. */
private fun HistoryPeriodFilter.filterLabelRes(): Int = when (this) {
    HistoryPeriodFilter.ALL -> R.string.history_filter_period_all
    HistoryPeriodFilter.WEEK -> R.string.history_filter_period_week
    HistoryPeriodFilter.MONTH -> R.string.history_filter_period_month
    HistoryPeriodFilter.YEAR -> R.string.history_filter_period_year
}

/** Возвращает ресурс подписи порядка сортировки. */
private fun HistorySortOrder.filterLabelRes(): Int = when (this) {
    HistorySortOrder.NEWEST -> R.string.history_filter_sort_newest
    HistorySortOrder.OLDEST -> R.string.history_filter_sort_oldest
    HistorySortOrder.AMOUNT_DESC -> R.string.history_filter_sort_amount_desc
    HistorySortOrder.AMOUNT_ASC -> R.string.history_filter_sort_amount_asc
}

/** Показывает все разделы при открытии шторки без сохранённых условий. */
@Preview(
    name = "Фильтры — светлая тема",
    widthDp = 360,
    heightDp = 900,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_NO,
)
@Composable
private fun HistoryFilterBottomSheetLightPreview() {
    HistoryFilterBottomSheetPreviewContent(TransactionHistoryFilter(), matchingCount = 24)
}

/** Показывает выбранные условия, введённый диапазон и кнопку очистки. */
@Preview(
    name = "Фильтры — тёмная тема",
    widthDp = 360,
    heightDp = 900,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HistoryFilterBottomSheetDarkPreview() {
    HistoryFilterBottomSheetPreviewContent(
        filter = TransactionHistoryFilter(
            type = TransactionType.EXPENSE,
            period = HistoryPeriodFilter.MONTH,
            accountIds = setOf("bank"),
            categoryIds = setOf("cafe"),
            minAmount = Money.ofMajor(500),
            maxAmount = Money.ofMajor(5_000),
            sortOrder = HistorySortOrder.AMOUNT_DESC,
        ),
        matchingCount = 8,
    )
}

/** Подставляет счета, категории и количество совпадений для превью. */
@Composable
private fun HistoryFilterBottomSheetPreviewContent(
    filter: TransactionHistoryFilter,
    matchingCount: Int,
) {
    val isInvalidRange = filter.minAmount != null &&
        filter.maxAmount != null &&
        filter.minAmount > filter.maxAmount
    FinancetrackerTheme {
        HistoryFilterSheetFrame(
            hasActiveFilters = filter.hasActiveFilters,
            matchingCount = if (isInvalidRange) null else matchingCount,
            isPrimaryEnabled = !isInvalidRange,
            onClear = {},
            onApply = {},
            onDismiss = {},
        ) { clearFocus ->
            HistoryFilterSections(
                draft = filter,
                accounts = listOf(
                    Account(id = "bank", name = "Т-Банк", balance = Money.ZERO, iconRes = "ic_bank_tbank"),
                    Account(id = "cash", name = "Наличные", balance = Money.ZERO, type = AccountType.CASH),
                ),
                categories = listOf(
                    Category(id = "cafe", name = "Кафе", type = CategoryType.EXPENSE, iconRes = "ic_category_cafe"),
                    Category(id = "food", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries"),
                    Category(id = "salary", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary"),
                ),
                minAmountText = filter.minAmount?.let(AmountFormatter::formatForInput).orEmpty(),
                maxAmountText = filter.maxAmount?.let(AmountFormatter::formatForInput).orEmpty(),
                isAmountRangeInvalid = isInvalidRange,
                onDraftChange = {},
                onMinAmountChange = {},
                onMaxAmountChange = {},
                onAmountDone = clearFocus,
            )
        }
    }
}

/** Показывает ошибку при обратном диапазоне сумм и разделённые группы категорий. */
@Preview(
    name = "Фильтры — неверный диапазон",
    widthDp = 360,
    heightDp = 900,
    locale = "ru",
)
@Composable
private fun HistoryFilterBottomSheetInvalidRangePreview() {
    HistoryFilterBottomSheetPreviewContent(
        filter = TransactionHistoryFilter(
            minAmount = Money.ofMajor(5_000),
            maxAmount = Money.ofMajor(1_000),
        ),
        matchingCount = 0,
    )
}
