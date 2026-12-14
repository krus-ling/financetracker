package com.example.financetracker.feature.profile.presentation.monthlylimits.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.profile.R
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RuLocale: Locale = Locale.forLanguageTag("ru")
private val MonthYearFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", RuLocale)

/**
 * Сводка за [month] по категориям расходов, для которых установлен лимит.
 *
 * Показывает общую сумму расходов, суммарный лимит, прогресс его использования
 * и количество категорий, требующих внимания.
 *
 * @param month Месяц и год расчетного периода.
 * @param spent Сумма расходов по категориям с лимитом.
 * @param limit Сумма положительных месячных лимитов.
 * @param exceededCount Количество категорий с превышенным лимитом.
 * @param reachedCount Количество категорий с полностью израсходованным лимитом.
 * @param warningCount Количество категорий, близких к исчерпанию лимита.
 * @param modifier Модификатор контейнера карточки.
 * @param isBalanceHidden При включении заменяет денежные суммы маской.
 */
@Composable
internal fun MonthlyLimitsSummaryCard(
    month: YearMonth,
    spent: Money,
    limit: Money,
    exceededCount: Int,
    reachedCount: Int,
    warningCount: Int,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
) {
    val monthText = remember(month) {
        month.format(MonthYearFormatter)
            .replaceFirstChar { it.titlecase(RuLocale) }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = stringResource(R.string.monthly_limits_summary),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    text = monthText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MonthlyLimitProgress(
                spent = spent,
                limit = limit,
                isBalanceHidden = isBalanceHidden,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.monthly_limits_summary_spent,
                            formatLimitAmount(spent, isBalanceHidden),
                        ),
                        modifier = Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Text(
                        text = stringResource(
                            R.string.monthly_limits_summary_limit,
                            formatLimitAmount(limit, isBalanceHidden),
                        ),
                        modifier = Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val statuses = listOfNotNull(
                if (exceededCount > 0) {
                    stringResource(R.string.monthly_limits_summary_exceeded, exceededCount)
                } else null,
                if (reachedCount > 0) {
                    stringResource(R.string.monthly_limits_summary_reached, reachedCount)
                } else null,
                if (warningCount > 0) {
                    stringResource(R.string.monthly_limits_summary_warning, warningCount)
                } else null,
            )

            if (statuses.isNotEmpty()) {
                Text(
                    text = statuses.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(name = "Сводка лимитов — Светлая тема", showBackground = true)
@Composable
private fun MonthlyLimitsSummaryCardLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        MonthlyLimitsSummaryCard(
            month = YearMonth.of(2025, 3),
            spent = Money.ofMajor(35_000),
            limit = Money.ofMajor(50_000),
            exceededCount = 1,
            reachedCount = 1,
            warningCount = 2,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Сводка лимитов — Тёмная тема", showBackground = true)
@Composable
private fun MonthlyLimitsSummaryCardDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        MonthlyLimitsSummaryCard(
            month = YearMonth.of(2025, 3),
            spent = Money.ofMajor(35_000),
            limit = Money.ofMajor(50_000),
            exceededCount = 1,
            reachedCount = 1,
            warningCount = 2,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(
    name = "Сводка лимитов — компактный экран",
    showBackground = true,
    widthDp = 360,
)
@Composable
private fun MonthlyLimitsSummaryCardNarrowDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        MonthlyLimitsSummaryCard(
            month = YearMonth.of(2025, 3),
            spent = Money.ofMajor(35_000),
            limit = Money.ofMajor(50_000),
            exceededCount = 1,
            reachedCount = 1,
            warningCount = 2,
            modifier = Modifier.padding(16.dp),
        )
    }
}