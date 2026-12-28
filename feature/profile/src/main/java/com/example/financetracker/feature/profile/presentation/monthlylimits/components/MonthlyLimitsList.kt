package com.example.financetracker.feature.profile.presentation.monthlylimits.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.state.AppEmptyStateCard
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.monthlylimits.MonthlyLimitItem
import com.example.financetracker.feature.profile.presentation.monthlylimits.MonthlyLimitsUiState
import java.time.YearMonth

/**
 * Показывает сводку или приглашение установить первый лимит,
 * затем группы категорий с лимитом и без него.
 *
 * @param uiState Актуальное состояние месячных лимитов.
 * @param contentPadding Внутренние отступы содержимого списка.
 * @param onCategoryClick Вызывается при нажатии на категорию и передаёт её идентификатор.
 * @param modifier Модификатор контейнера списка.
 * @param listState Состояние прокрутки списка, используемое для синхронизации
 * с раскрывающейся верхней панелью.
 * @param isBalanceHidden При включении заменяет денежные суммы маской.
 */
@Composable
internal fun MonthlyLimitsList(
    uiState: MonthlyLimitsUiState,
    contentPadding: PaddingValues,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    isBalanceHidden: Boolean = false,
) {
    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
            end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
    ) {
        item(key = "monthly_limits_header", contentType = "header") {
            Text(
                text = stringResource(R.string.monthly_limits_title),
                modifier = Modifier
                    .padding(start = 4.dp, bottom = 12.dp)
                    .semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        item(key = "summary", contentType = "summary") {
            if (uiState.withLimit.isEmpty()) {
                AppEmptyStateCard(
                    iconRes = AppIcons.Speed,
                    title = stringResource(R.string.monthly_limits_empty),
                    description = stringResource(R.string.monthly_limits_empty_description),
                    iconSize = 64.dp,
                    showBorder = false,
                )
            } else {
                MonthlyLimitsSummaryCard(
                    month = uiState.month,
                    spent = uiState.totalSpent,
                    limit = uiState.totalLimit,
                    exceededCount = uiState.exceededCount,
                    reachedCount = uiState.reachedCount,
                    warningCount = uiState.warningCount,
                    isBalanceHidden = isBalanceHidden,
                )
            }
        }

        monthlyLimitSection(
            title = R.string.monthly_limits_with_limit,
            entries = uiState.withLimit,
            onCategoryClick = onCategoryClick,
            isBalanceHidden = isBalanceHidden,
        )

        monthlyLimitSection(
            title = R.string.monthly_limits_without_limit,
            entries = uiState.withoutLimit,
            onCategoryClick = onCategoryClick,
            isBalanceHidden = isBalanceHidden,
        )
    }
}

/** Добавляет заголовок и строки непустой группы. Ключ категории сохраняется при смене группы. */
private fun LazyListScope.monthlyLimitSection(
    @StringRes title: Int,
    entries: List<MonthlyLimitItem>,
    onCategoryClick: (String) -> Unit,
    isBalanceHidden: Boolean,
) {
    if (entries.isEmpty()) return

    item(key = "section-$title", contentType = "section_header") {
        Text(
            text = stringResource(title),
            modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    itemsIndexed(
        items = entries,
        key = { _, entry -> entry.category.id },
        contentType = { _, entry -> if (entry.limit != null) "row_with_limit" else "row_without_limit" },
    ) { index, entry ->
        val top = if (index == 0) 24.dp else 0.dp
        val bottom = if (index == entries.lastIndex) 24.dp else 0.dp

        Surface(
            onClick = { onCategoryClick(entry.category.id) },
            shape = RoundedCornerShape(top, top, bottom, bottom),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                MonthlyLimitRow(
                    entry = entry,
                    isBalanceHidden = isBalanceHidden,
                )
                if (index != entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 58.dp, end = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                }
            }
        }
    }
}

private val sampleMonthlyLimitsUiState = MonthlyLimitsUiState(
    month = YearMonth.of(2025, 3),
    isLoading = false,
    withLimit = listOf(
        MonthlyLimitItem(
            category = Category(
                id = "1",
                name = "Продукты",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_groceries",
                budgetLimit = Money.ofMajor(25_000),
                isSystem = true,
            ),
            spent = Money.ofMajor(18_500),
        ),
        MonthlyLimitItem(
            category = Category(
                id = "2",
                name = "Кафе и рестораны",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_coffee",
                budgetLimit = Money.ofMajor(10_000),
                isSystem = false,
            ),
            spent = Money.ofMajor(11_200),
        ),
    ),
    withoutLimit = listOf(
        MonthlyLimitItem(
            category = Category(
                id = "3",
                name = "Транспорт",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_transport",
                isSystem = true,
            ),
            spent = Money.ofMajor(3_400),
        ),
    ),
    totalSpent = Money.ofMajor(29_700),
    totalLimit = Money.ofMajor(35_000),
    exceededCount = 1,
)

@Preview(name = "MonthlyLimitsList — Светлая", showBackground = true)
@Composable
private fun MonthlyLimitsListLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            MonthlyLimitsList(
                uiState = sampleMonthlyLimitsUiState,
                contentPadding = PaddingValues(0.dp),
                onCategoryClick = {},
            )
        }
    }
}

@Preview(name = "MonthlyLimitsList — Тёмная", showBackground = true)
@Composable
private fun MonthlyLimitsListDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            MonthlyLimitsList(
                uiState = sampleMonthlyLimitsUiState,
                contentPadding = PaddingValues(0.dp),
                onCategoryClick = {},
            )
        }
    }
}