package com.example.financetracker.feature.analytics.presentation.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Описывает одну строку в списке «Категории» экрана аналитики.
 * 
 * @property id Идентификатор категории.
 * @property name Название категории.
 * @property iconRes Строковый идентификатор векторной иконки категории.
 * @property amountText Отформатированная сумма потраченного/полученного по категории.
 * @property percent Процентное отношение этой категории к общей сумме (от 0 до 100).
 * @property fraction Доля суммы этой категории (от 0.0 до 1.0) для визуализации индикатора.
 * @property accentColor Акцентный цвет категории, используемый в графиках и иконках.
 */
@Immutable
data class CategoryBreakdownItemUi(
    val id: String,
    val name: String,
    val iconRes: String?,
    val amountText: String,
    val percent: Int,
    val fraction: Float,
    val accentColor: Color
)

/**
 * Статус исполнения бюджета.
 *
 * `OK` — Лимит в безопасной зоне.
 * `WARNING` — Лимит близок к исчерпанию (обычно > 80-90%).
 * `EXCEEDED` — Лимит исчерпан или превышен.
 */
enum class BudgetLimitStatus {
    OK,
    WARNING,
    EXCEEDED
}

/**
 * Описывает одну строку в списке «Лимиты бюджета» экрана аналитики.
 *
 * @property categoryId Идентификатор категории, для которой установлен лимит.
 * @property name Название категории.
 * @property iconRes Строковый идентификатор векторной иконки категории.
 * @property spentText Отформатированная сумма уже потраченных средств.
 * @property limitText Отформатированная сумма установленного лимита.
 * @property percent Процент израсходованного лимита. Может быть больше 100, если лимит превышен.
 * @property progress Доля израсходованного лимита (от 0.0 до 1.0 и выше). Может быть больше 1.0 при перерасходе.
 * @property status Текущее состояние исполнения бюджета.
 * @property statusText Текстовое описание статуса (например, «Осталось 500 ₽» или «Превышен на 200 ₽»).
 */
@Immutable
data class BudgetLimitItemUi(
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