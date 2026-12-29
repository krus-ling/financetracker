package com.example.financetracker.feature.analytics.presentation.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.annotation.StringRes
import com.example.financetracker.feature.analytics.R

/**
 * Периоды для расчёта и отображения статистики в аналитике.
 * @property labelRes Строковый ресурс для отображения в UI.
 */
enum class AnalyticsPeriodType(@StringRes val labelRes: Int) {
    WEEK(R.string.analytics_period_week),
    MONTH(R.string.analytics_period_month),
    YEAR(R.string.analytics_period_year),
    CUSTOM(R.string.analytics_period_custom)
}

/** Визуальный тон разницы доходов и расходов в [AnalyticsSummaryUi]. */
enum class BalanceTone {
    POSITIVE,
    NEGATIVE,
    NEUTRAL
}

/**
 * Основные вкладки экрана аналитики.
 * @property labelRes Строковый ресурс, отображаемый на переключателе.
 */
enum class AnalyticsTab(@StringRes val labelRes: Int) {
    EXPENSE(R.string.analytics_tab_expense),
    INCOME(R.string.analytics_tab_income),
    DYNAMICS(R.string.analytics_tab_dynamics)
}

/**
 * UI-модель для карточки со сводкой доходов, расходов и разницы за выбранный период.
 * @property incomeText Форматированная сумма доходов.
 * @property expenseText Форматированная сумма расходов.
 * @property balanceText Форматированная сумма разницы (баланса).
 * @property balanceTone Цветовой акцент для отображения разницы.
 */
@Immutable
data class AnalyticsSummaryUi(
    val incomeText: String,
    val expenseText: String,
    val balanceText: String,
    val balanceTone: BalanceTone
)

/**
 * UI-модель для сегмента диаграммы-пончика.
 * @property id Идентификатор сегмента (обычно `categoryId`).
 * @property name Название сегмента (категории).
 * @property amountText Форматированная сумма по категории.
 * @property percent Процентное отношение суммы сегмента к общей сумме (от 0 до 100).
 * @property fraction Доля сегмента для отрисовки дуги (от 0.0 до 1.0).
 * @property color Цвет сегмента диаграммы.
 */
@Immutable
data class DonutSegmentUi(
    val id: String,
    val name: String,
    val amountText: String,
    val percent: Int,
    val fraction: Float,
    val color: Color
)
