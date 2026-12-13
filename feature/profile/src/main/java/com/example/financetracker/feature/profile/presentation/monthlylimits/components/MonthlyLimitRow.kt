package com.example.financetracker.feature.profile.presentation.monthlylimits.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.monthlylimits.MonthlyLimitItem

/**
 * Показывает расходы категории за месяц. Для положительного лимита дополнительно
 * отображает прогресс и оставшуюся сумму либо перерасход.
 *
 * @param entry Модель данных категории и её расходов/лимита.
 * @param modifier Модификатор контейнера строки.
 * @param isBalanceHidden При включении заменяет денежные суммы маской.
 */
@Composable
internal fun MonthlyLimitRow(
    entry: MonthlyLimitItem,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
) {
    val limit = entry.limit

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(iconRes = entry.category.iconRes, size = 36.dp)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {

            if (limit == null) {
                Text(
                    text = entry.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.monthly_limits_spent,
                        formatLimitAmount(entry.spent, isBalanceHidden),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                MonthlyLimitProgress(
                    spent = entry.spent,
                    limit = limit,
                    showRemaining = true,
                    isBalanceHidden = isBalanceHidden,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.category.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        if (limit == null) {
            Text(
                text = stringResource(R.string.monthly_limits_set),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Preview(name = "MonthlyLimitRow — Светлая", showBackground = true)
@Composable
private fun MonthlyLimitRowLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            MonthlyLimitRow(
                entry = MonthlyLimitItem(
                    category = Category(
                        id = "1",
                        name = "Продукты",
                        type = CategoryType.EXPENSE,
                        iconRes = "ic_category_groceries",
                        budgetLimit = Money.ofMajor(25_000),
                    ),
                    spent = Money.ofMajor(18_500),
                ),
            )
            MonthlyLimitRow(
                entry = MonthlyLimitItem(
                    category = Category(
                        id = "2",
                        name = "Кафе и рестораны",
                        type = CategoryType.EXPENSE,
                        iconRes = "ic_category_coffee",
                        budgetLimit = Money.ofMajor(10_000),
                    ),
                    spent = Money.ofMajor(11_200),
                ),
            )
            MonthlyLimitRow(
                entry = MonthlyLimitItem(
                    category = Category(
                        id = "3",
                        name = "Транспорт",
                        type = CategoryType.EXPENSE,
                        iconRes = "ic_category_transport",
                    ),
                    spent = Money.ofMajor(3_400),
                ),
            )
        }
    }
}

@Preview(name = "MonthlyLimitRow — Тёмная", showBackground = true)
@Composable
private fun MonthlyLimitRowDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            MonthlyLimitRow(
                entry = MonthlyLimitItem(
                    category = Category(
                        id = "1",
                        name = "Продукты",
                        type = CategoryType.EXPENSE,
                        iconRes = "ic_category_groceries",
                        budgetLimit = Money.ofMajor(25_000),
                    ),
                    spent = Money.ofMajor(18_500),
                ),
            )
            MonthlyLimitRow(
                entry = MonthlyLimitItem(
                    category = Category(
                        id = "2",
                        name = "Кафе и рестораны",
                        type = CategoryType.EXPENSE,
                        iconRes = "ic_category_coffee",
                        budgetLimit = Money.ofMajor(10_000),
                    ),
                    spent = Money.ofMajor(11_200),
                ),
            )
            MonthlyLimitRow(
                entry = MonthlyLimitItem(
                    category = Category(
                        id = "3",
                        name = "Транспорт",
                        type = CategoryType.EXPENSE,
                        iconRes = "ic_category_transport",
                    ),
                    spent = Money.ofMajor(3_400),
                ),
            )
        }
    }
}
