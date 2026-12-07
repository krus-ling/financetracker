package com.example.financetracker.feature.analytics.presentation.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class AnalyticsPeriodType(val label: String) {
    WEEK("Неделя"),
    MONTH("Месяц"),
    YEAR("Год"),
    CUSTOM("Период")
}

enum class AnalyticsTab(val label: String) {
    EXPENSE("Расходы"),
    INCOME("Доходы"),
    DYNAMICS("Динамика")
}

@Immutable
data class AnalyticsSummaryUi(
    val incomeText: String,
    val expenseText: String,
    val balanceText: String,
    val isBalancePositive: Boolean
)

@Immutable
data class DonutSegmentUi(
    val id: String,
    val name: String,
    val amountText: String,
    val percent: Int,
    val fraction: Float,
    val color: Color
)
