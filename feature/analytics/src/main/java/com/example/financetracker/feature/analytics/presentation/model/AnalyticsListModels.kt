package com.example.financetracker.feature.analytics.presentation.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class CategoryBreakdownItemUi( //описывает строку в списке «Категории»
    val id: String,
    val name: String,
    val iconRes: String?,
    val amountText: String,
    val percent: Int,
    val fraction: Float,
    val accentColor: Color
)

enum class BudgetLimitStatus { //фиксированный набор вариантов для лимитов: OK, WARNING, EXCEEDED (лимит превышен)
    OK,
    WARNING,
    EXCEEDED
}

@Immutable
data class BudgetLimitItemUi( //описывает одну строку в списке «Лимиты бюджета»
    val categoryId: String,
    val name: String,
    val iconRes: String?,
    val spentText: String,
    val limitText: String,
    val percent: Int,
    val progress: Float,
    val status: BudgetLimitStatus,
    val statusText: String
)