package com.example.financetracker.feature.analytics.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsSummaryUi
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitItemUi
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import com.example.financetracker.feature.analytics.presentation.model.CategoryBreakdownItemUi
import com.example.financetracker.feature.analytics.presentation.model.DonutSegmentUi
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RuLocale: Locale = Locale.forLanguageTag("ru")

private val MonthYearFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", RuLocale)
private val DayMonthShortFormatter = DateTimeFormatter.ofPattern("d MMM", RuLocale)
private val DayMonthYearShortFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", RuLocale)
private val DayMonthYearFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", RuLocale)
private val DayMonthDotFormatter = DateTimeFormatter.ofPattern("dd.MM", RuLocale)

/**
 * Форматирует отображаемый заголовок интервала в зависимости от типа периода.
 *
 * @param type Тип периода (Неделя, Месяц, Год, Произвольный).
 * @param startDate Начальная дата интервала.
 * @param endDate Конечная дата интервала.
 * @param yearText Локализованная строка года (например, «2026 год»).
 * @param currentYear Текущий календарный год (для добавления года к неделям прошлых лет).
 * @return Локализованная строка периода (например, «Май 2026», «2026 год», «12 – 18 мая», «12.05 — 24.05.2026»).
 */
fun formatPeriodTitle(
    type: AnalyticsPeriodType,
    startDate: LocalDate,
    endDate: LocalDate,
    yearText: String,
    currentYear: Int = LocalDate.now().year,
): String {
    return when (type) {
        AnalyticsPeriodType.MONTH ->
            startDate.format(MonthYearFormatter).replaceFirstChar { it.titlecase(RuLocale) }

        AnalyticsPeriodType.YEAR -> yearText

        AnalyticsPeriodType.WEEK -> {
            val endFormatter = if (endDate.year != currentYear) {
                DayMonthYearShortFormatter
            } else {
                DayMonthShortFormatter
            }
            if (startDate.month == endDate.month && startDate.year == endDate.year) {
                "${startDate.dayOfMonth} – ${endDate.format(endFormatter)}"
            } else {
                "${startDate.format(DayMonthShortFormatter)} – ${endDate.format(endFormatter)}"
            }
        }

        AnalyticsPeriodType.CUSTOM -> {
            if (startDate == endDate) {
                startDate.format(DayMonthYearFormatter)
            } else {
                "${startDate.format(DayMonthDotFormatter)} — ${endDate.format(DayMonthYearFormatter)}"
            }
        }
    }
}

/**
 * Форматирует сумму для отображения с учётом режима скрытия баланса.
 *
 * @param amount Денежная сумма.
 * @param isHidden Признак скрытия сумм (при `true` возвращается [hiddenPlaceholder]).
 * @param hiddenPlaceholder Заглушка скрытой суммы (по умолчанию "•••• ₽").
 * @param withPlusSign При `true` и положительной сумме добавляет префикс "+".
 * @return Отформатированная строка суммы.
 */
fun formatMoneyText(
    amount: Money,
    isHidden: Boolean,
    hiddenPlaceholder: String,
    withPlusSign: Boolean = false
): String {
    if (isHidden) return hiddenPlaceholder
    val prefix = if (withPlusSign && amount.isPositive) "+" else ""
    return "$prefix${AmountFormatter.format(amount)} ₽"
}

/**
 * Определяет цвет сегмента диаграммы или индикатора по ключу иконки категории.
 *
 * Слишком светлый цвет значка (`luminance() > 0.85f`) при непрозрачном фоне заменяется
 * на фоновый цвет стиля (`backgroundColor`), чтобы элемент не сливался со светлым фоном карточки.
 *
 * @param iconRes Ключ иконки категории.
 * @return Цвет для отображения в графиках и индикаторах.
 */
fun resolveCategoryChartColor(iconRes: String?): Color {
    val style = CategoryStyleRegistry.getStyle(iconRes)
    return if (style.iconColor.luminance() > 0.85f && style.backgroundColor.alpha > 0f) {
        style.backgroundColor
    } else {
        style.iconColor
    }
}

/**
 * Преобразует состояние аналитики в модель сводной карточки [AnalyticsSummaryUi].
 *
 * @param isBalanceHidden Признак скрытия сумм.
 * @return Модель [AnalyticsSummaryUi] с отформатированными строками доходов, расходов и разницы.
 */
@Composable
fun AnalyticsUiState.toSummaryUi(isBalanceHidden: Boolean): AnalyticsSummaryUi {
    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    return remember(incomeTotal, expenseTotal, balanceTotal, balanceTone, isBalanceHidden, hiddenPlaceholder) {
        AnalyticsSummaryUi(
            incomeText = formatMoneyText(incomeTotal, isBalanceHidden, hiddenPlaceholder),
            expenseText = formatMoneyText(expenseTotal, isBalanceHidden, hiddenPlaceholder),
            balanceText = formatMoneyText(balanceTotal, isBalanceHidden, hiddenPlaceholder, withPlusSign = true),
            balanceTone = balanceTone
        )
    }
}

/** Преобразует [AnalyticsUiState.categorySlices] в сегменты кольцевой диаграммы [DonutSegmentUi].
 *
 * @param isBalanceHidden Признак скрытия сумм.
 * @return Список моделей [DonutSegmentUi] для отображения диаграммы-пончика.
 */
@Composable
fun AnalyticsUiState.toDonutSegments(isBalanceHidden: Boolean): List<DonutSegmentUi> {
    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    val uncategorizedName = stringResource(R.string.analytics_category_uncategorized)
    return remember(categorySlices, isBalanceHidden, hiddenPlaceholder, uncategorizedName) {
        categorySlices.map { slice ->
            DonutSegmentUi(
                id = slice.categoryId,
                name = slice.name ?: uncategorizedName,
                amountText = formatMoneyText(slice.amount, isBalanceHidden, hiddenPlaceholder),
                percent = slice.percent,
                fraction = slice.fraction,
                color = resolveCategoryChartColor(slice.iconRes),
            )
        }
    }
}

/** Преобразует [AnalyticsUiState.categorySlices] в строки списка [CategoryBreakdownItemUi].
 *
 * @param isBalanceHidden Признак скрытия сумм.
 * @return Список моделей [CategoryBreakdownItemUi] для списка категорий.
 */
@Composable
fun AnalyticsUiState.toCategoryBreakdownItems(isBalanceHidden: Boolean): List<CategoryBreakdownItemUi> {
    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    val uncategorizedName = stringResource(R.string.analytics_category_uncategorized)
    return remember(categorySlices, isBalanceHidden, hiddenPlaceholder, uncategorizedName) {
        categorySlices.map { slice ->
            CategoryBreakdownItemUi(
                id = slice.categoryId,
                name = slice.name ?: uncategorizedName,
                iconRes = slice.iconRes,
                amountText = formatMoneyText(slice.amount, isBalanceHidden, hiddenPlaceholder),
                percent = slice.percent,
                fraction = slice.fraction,
                accentColor = resolveCategoryChartColor(slice.iconRes),
            )
        }
    }
}

/**
 * Преобразует [BudgetLimitProgress] в UI-модель элемента лимита бюджета [BudgetLimitItemUi].
 *
 * @param isBalanceHidden Признак скрытия сумм.
 * @return Модель [BudgetLimitItemUi] с подставленными строковыми ресурсами статусов.
 */
@Composable
fun BudgetLimitProgress.toBudgetLimitItemUi(isBalanceHidden: Boolean): BudgetLimitItemUi {
    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    val statusText = if (remaining.isNegative) {
        stringResource(
            R.string.analytics_limits_exceeded_by,
            formatMoneyText(remaining.abs(), isBalanceHidden, hiddenPlaceholder),
        )
    } else {
        stringResource(
            R.string.analytics_limits_remaining,
            formatMoneyText(remaining, isBalanceHidden, hiddenPlaceholder),
        )
    }
    return BudgetLimitItemUi(
        categoryId = categoryId,
        name = name,
        iconRes = iconRes,
        spentText = formatMoneyText(spent, isBalanceHidden, hiddenPlaceholder),
        limitText = formatMoneyText(limit, isBalanceHidden, hiddenPlaceholder),
        percent = percent,
        progress = progress,
        status = status,
        statusText = statusText,
    )
}

/** Преобразует [AnalyticsUiState.budgetLimits] в строки секции лимитов [BudgetLimitItemUi].
 *
 * @param isBalanceHidden Признак скрытия сумм.
 * @return Список моделей [BudgetLimitItemUi] с подставленными строковыми ресурсами статусов.
 */
@Composable
fun AnalyticsUiState.toBudgetLimitItems(isBalanceHidden: Boolean): List<BudgetLimitItemUi> {
    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    val exceededTemplate = stringResource(R.string.analytics_limits_exceeded_by)
    val remainingTemplate = stringResource(R.string.analytics_limits_remaining)
    return remember(budgetLimits, isBalanceHidden, hiddenPlaceholder, exceededTemplate, remainingTemplate) {
        budgetLimits.map { item ->
            val statusText = if (item.remaining.isNegative) {
                String.format(
                    exceededTemplate,
                    formatMoneyText(item.remaining.abs(), isBalanceHidden, hiddenPlaceholder),
                )
            } else {
                String.format(
                    remainingTemplate,
                    formatMoneyText(item.remaining, isBalanceHidden, hiddenPlaceholder),
                )
            }
            BudgetLimitItemUi(
                categoryId = item.categoryId,
                name = item.name,
                iconRes = item.iconRes,
                spentText = formatMoneyText(item.spent, isBalanceHidden, hiddenPlaceholder),
                limitText = formatMoneyText(item.limit, isBalanceHidden, hiddenPlaceholder),
                percent = item.percent,
                progress = item.progress,
                status = item.status,
                statusText = statusText,
            )
        }
    }
}

/** Формирует текст alert-баннера при превышении одного или нескольких лимитов бюджета, либо `null`.
 *
 * @param isBalanceHidden Признак скрытия сумм.
 * @return Текст предупреждения или `null`, если превышенных лимитов нет.
 */
@Composable
fun AnalyticsUiState.toExceededAlertText(isBalanceHidden: Boolean): String? {
    val exceeded = budgetLimits.filter { it.status == BudgetLimitStatus.EXCEEDED }
    if (exceeded.isEmpty()) return null

    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    val first = exceeded.first()
    val overText = formatMoneyText(first.remaining.abs(), isBalanceHidden, hiddenPlaceholder)
    return if (exceeded.size == 1) {
        stringResource(R.string.analytics_limits_alert_single, first.name, overText)
    } else {
        stringResource(R.string.analytics_limits_alert_multiple, first.name, overText, exceeded.size - 1)
    }
}