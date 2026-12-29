package com.example.financetracker.feature.analytics.presentation.dynamics

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.domain.DynamicsComparisonInsight
import com.example.financetracker.feature.analytics.domain.DynamicsSummaryInsight
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryDetailInfoSheet
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.SheetGroupCard
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.SheetMetricRow
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.SheetRowDivider
import com.example.financetracker.feature.analytics.presentation.formatMoneyText
import java.time.LocalDate

/**
 * Детальная шторка «Итоги · <период>» (без `DragHandle`, переиспользует оболочку [CategoryDetailInfoSheet]).
 */
@Composable
fun DynamicsSummarySheet(
    summary: DynamicsSummaryInsight,
    isBalanceHidden: Boolean,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val hiddenAmount = stringResource(R.string.analytics_hidden_amount)
    val shortLabel = formatShortScopeLabel(summary.scopeStart, summary.scopeEnd, summary.scopeKind)
    val isSurplus = !summary.net.isNegative
    val netColor = when {
        summary.net.isPositive -> appColors.income
        summary.net.isNegative -> colors.error
        else -> colors.onSurface
    }
    val rate = summary.savingsPercent ?: 0

    CategoryDetailInfoSheet(
        title = stringResource(R.string.analytics_dynamics_sheet_summary_title, shortLabel),
        onDismiss = onDismiss,
    ) {
        SheetGroupCard {
            SheetMetricRow(
                title = stringResource(R.string.analytics_summary_income),
                value = formatMoneyText(summary.income, isBalanceHidden, hiddenAmount),
                valueColor = appColors.income,
            )
            SheetRowDivider()
            SheetMetricRow(
                title = stringResource(R.string.analytics_summary_expense),
                value = formatMoneyText(summary.expense, isBalanceHidden, hiddenAmount),
                valueColor = colors.error,
            )
            SheetRowDivider()
            SheetMetricRow(
                title = stringResource(
                    if (isSurplus) R.string.analytics_dynamics_sheet_saved
                    else R.string.analytics_dynamics_sheet_deficit,
                ),
                value = formatDynamicsSignedMoney(summary.net, isBalanceHidden, hiddenAmount),
                valueColor = netColor,
                emphasizeValue = true,
            )
        }
        SheetGroupCard {
            SheetMetricRow(
                title = stringResource(R.string.analytics_dynamics_sheet_savings_share),
                value = "$rate%",
                valueColor = if (isSurplus) appColors.income else colors.error,
                emphasizeValue = true,
            )
        }
        Text(
            text = stringResource(R.string.analytics_dynamics_sheet_summary_note),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/**
 * Детальная шторка «Сравнение <дательный падеж>» (без `DragHandle`, переиспользует оболочку [CategoryDetailInfoSheet]).
 */
@Composable
fun DynamicsComparisonSheet(
    comparison: DynamicsComparisonInsight,
    today: LocalDate,
    isBalanceHidden: Boolean,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val hiddenAmount = stringResource(R.string.analytics_hidden_amount)
    val dativeLabel = formatDativeComparisonLabel(comparison, today)
    val curShort = formatShortScopeLabel(comparison.currentStart, comparison.currentEnd, comparison.scopeKind)
    val prevShort = formatShortScopeLabel(comparison.prevStart, comparison.prevEnd, comparison.scopeKind)

    val netDiffColor = when {
        comparison.netDiff.isPositive -> appColors.income
        comparison.netDiff.isNegative -> colors.error
        else -> colors.onSurfaceVariant
    }
    val incDiffColor = when {
        comparison.incomeDiff.isPositive -> appColors.income
        comparison.incomeDiff.isNegative -> colors.error
        else -> colors.onSurfaceVariant
    }
    val expDiffColor = when {
        comparison.expenseDiff.isNegative -> appColors.income
        comparison.expenseDiff.isPositive -> colors.error
        else -> colors.onSurfaceVariant
    }

    CategoryDetailInfoSheet(
        title = stringResource(R.string.analytics_dynamics_sheet_comparison_title, dativeLabel),
        onDismiss = onDismiss,
    ) {
        SheetGroupCard {
            SheetMetricRow(
                title = stringResource(R.string.analytics_dynamics_sheet_balance_label, curShort),
                value = formatDynamicsSignedMoney(comparison.currentNet, isBalanceHidden, hiddenAmount),
            )
            SheetRowDivider()
            SheetMetricRow(
                title = stringResource(R.string.analytics_dynamics_sheet_balance_label, prevShort),
                value = formatDynamicsSignedMoney(comparison.previousNet, isBalanceHidden, hiddenAmount),
            )
            SheetRowDivider()
            SheetMetricRow(
                title = stringResource(R.string.analytics_detail_comparison_difference),
                value = formatDynamicsSignedMoney(comparison.netDiff, isBalanceHidden, hiddenAmount),
                valueColor = netDiffColor,
                emphasizeValue = true,
            )
        }
        SheetGroupCard {
            SheetMetricRow(
                title = stringResource(R.string.analytics_summary_income),
                value = formatDynamicsSignedMoney(comparison.incomeDiff, isBalanceHidden, hiddenAmount),
                valueColor = incDiffColor,
                emphasizeValue = true,
            )
            SheetRowDivider()
            SheetMetricRow(
                title = stringResource(R.string.analytics_summary_expense),
                value = formatDynamicsSignedMoney(comparison.expenseDiff, isBalanceHidden, hiddenAmount),
                valueColor = expDiffColor,
                emphasizeValue = true,
            )
        }
    }
}

@Preview(name = "Шторка Итоги — светлая", widthDp = 360, heightDp = 520, locale = "ru")
@Composable
private fun DynamicsSummarySheetPreview() {
    FinancetrackerTheme(darkTheme = false) {
        DynamicsSummarySheet(
            summary = DynamicsSummaryInsight(
                scopeStart = LocalDate.of(2026, 12, 1),
                scopeEnd = LocalDate.of(2026, 12, 25),
                scopeKind = InsightScopeKind.MONTH,
                income = Money.ofMajor(249_262),
                expense = Money.ofMajor(86_997),
                net = Money.ofMajor(162_265),
                savingsPercent = 65,
                spentPercent = 35,
                daysCount = 25,
                averageDailyExpense = Money.ofMajor(3_480),
                peakExpense = null,
            ),
            isBalanceHidden = false,
            onDismiss = {},
        )
    }
}

@Preview(name = "Шторка Сравнение — тёмная", widthDp = 360, heightDp = 520, locale = "ru")
@Composable
private fun DynamicsComparisonSheetPreview() {
    val today = LocalDate.of(2026, 12, 25)
    FinancetrackerTheme(darkTheme = true) {
        DynamicsComparisonSheet(
            comparison = DynamicsComparisonInsight(
                currentStart = LocalDate.of(2026, 12, 1),
                currentEnd = today,
                prevStart = LocalDate.of(2026, 11, 1),
                prevEnd = LocalDate.of(2026, 11, 30),
                scopeKind = InsightScopeKind.MONTH,
                currentIncome = Money.ofMajor(249_262),
                previousIncome = Money.ofMajor(202_000),
                incomeDiff = Money.ofMajor(47_262),
                incomeDiffPercent = 23,
                currentExpense = Money.ofMajor(86_997),
                previousExpense = Money.ofMajor(112_400),
                expenseDiff = Money.ofMajor(-25_403),
                expenseDiffPercent = -23,
                currentNet = Money.ofMajor(162_265),
                previousNet = Money.ofMajor(89_600),
                netDiff = Money.ofMajor(72_665),
            ),
            today = today,
            isBalanceHidden = false,
            onDismiss = {},
        )
    }
}
