package com.example.financetracker.feature.analytics.presentation.categorydetail

import androidx.compose.runtime.Immutable
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.analytics.domain.ActiveInsightScope
import com.example.financetracker.feature.analytics.domain.CategoryInsightSummary
import com.example.financetracker.feature.analytics.domain.ChartWindowData
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import com.example.financetracker.feature.analytics.presentation.BudgetLimitProgress
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import java.time.LocalDate
import java.time.YearMonth

/** Пресеты быстрого выбора периода в шторке экрана категории. */
enum class CategoryPeriodPreset {
    /** Текущий календарный месяц. */
    THIS_MONTH,

    /** Последние 15 дней, включая сегодня. */
    LAST_15_DAYS,

    /** Последние 7 дней, включая сегодня. */
    LAST_7_DAYS,

    /** Предыдущий календарный месяц. */
    PREVIOUS_MONTH,

    /** Текущий календарный год. */
    THIS_YEAR;

    /** Тип периода, соответствующий пресету. */
    internal val periodType: AnalyticsPeriodType
        get() = when (this) {
            THIS_MONTH, PREVIOUS_MONTH -> AnalyticsPeriodType.MONTH
            LAST_15_DAYS -> AnalyticsPeriodType.CUSTOM
            LAST_7_DAYS -> AnalyticsPeriodType.WEEK
            THIS_YEAR -> AnalyticsPeriodType.YEAR
        }

    /** Возвращает календарные границы пресета включительно на дату [today]. */
    internal fun rangeAt(today: LocalDate): ClosedRange<LocalDate> = when (this) {
        THIS_MONTH -> today.withDayOfMonth(1)..today
        LAST_15_DAYS -> today.minusDays(14)..today
        LAST_7_DAYS -> today.minusDays(6)..today
        PREVIOUS_MONTH -> {
            val end = today.withDayOfMonth(1).minusDays(1)
            end.withDayOfMonth(1)..end
        }
        THIS_YEAR -> today.withDayOfYear(1)..today
    }
}

/**
 * Группа операций за один конкретный день в детальном списке категории.
 *
 * @property date Дата группы операций.
 * @property dailyTotal Суммарный итог за день с учётом знака (`+` для доходов, `-` для расходов).
 * @property transactions Список операций за день, отсортированный по убыванию времени.
 */
@Immutable
data class CategoryDayGroup(
    val date: LocalDate,
    val dailyTotal: Money,
    val transactions: List<Transaction>,
)

/**
 * Полное UI-состояние детального экрана аналитики конкретной категории.
 *
 * @property category Данные категории (имя, иконка, цвет, тип, текущий лимит); `null`, пока категория загружается или если не найдена.
 * @property periodType Тип периода для существующих компонентов экрана.
 * @property periodStartDate Начальная дата отображаемого интервала (включительно).
 * @property periodEndDate Конечная дата отображаемого интервала (включительно).
 * @property basePeriodType Тип периода, выбранного при открытии экрана или в шторке периода.
 * @property basePeriodStartDate Начало базового периода, к которому возвращается экран при сбросе фокуса.
 * @property basePeriodEndDate Конец базового периода (включительно).
 * @property activeScope Активный интервал для сводки, инсайтов и списка операций. Соответствует
 *   выбранному столбцу графика или базовому периоду при снятом фокусе.
 * @property limitMonth Месяц лимита, определяемый по конечной дате [activeScope].
 * @property periodTotal Итоговая сумма операций категории за [activeScope].
 * @property sharePercent Доля категории в доходах или расходах за [activeScope] (от 0 до 100).
 * @property transactionCount Количество операций категории за [activeScope].
 * @property averageCheck Средний чек операции за [activeScope].
 * @property limitProgress Прогресс исполнения лимита для [limitMonth]. Равен `null` для
 *   доходной категории или при отсутствии лимита.
 * @property chartWindow Текущее окно графика со столбцами, буфером для прокрутки, осью Y и
 *   признаками доступности прокрутки в обе стороны.
 * @property focusedBucketKey Ключ выбранного столбца. Равен `null`, когда фокус снят.
 * @property visibleWindowTotal Сумма видимых столбцов графика для шторки «На графике».
 * @property insights Расчётная сводка за [activeScope].
 * @property canManageLimit Доступность редактирования месячного лимита для категории.

 * @property dayGroups Операции категории за [activeScope], сгруппированные по дням.
 * @property accountsById Словарь счетов для подстановки имён и иконок счетов в операциях (включая удалённые счета).
 * @property isLoading `true` до получения первых данных из репозиториев.
 * @property error Ошибка последней одиночной асинхронной операции (например, при сбое обновления лимита).
 */
@Immutable
data class CategoryAnalyticsUiState(
    val category: Category? = null,
    val periodType: AnalyticsPeriodType = AnalyticsPeriodType.MONTH,
    val periodStartDate: LocalDate,
    val periodEndDate: LocalDate,
    val basePeriodType: AnalyticsPeriodType = periodType,
    val basePeriodStartDate: LocalDate = periodStartDate,
    val basePeriodEndDate: LocalDate = periodEndDate,
    val activeScope: ActiveInsightScope = ActiveInsightScope(
        startDate = basePeriodStartDate,
        endDate = basePeriodEndDate,
        kind = when (basePeriodType) {
            AnalyticsPeriodType.WEEK -> InsightScopeKind.WEEK
            AnalyticsPeriodType.MONTH -> InsightScopeKind.MONTH
            AnalyticsPeriodType.YEAR -> InsightScopeKind.YEAR
            AnalyticsPeriodType.CUSTOM -> InsightScopeKind.CUSTOM
        },
        isFromChartFocus = false,
    ),
    val limitMonth: YearMonth = YearMonth.from(activeScope.endDate),
    val periodTotal: Money = Money.ZERO,
    val sharePercent: Int = 0,
    val transactionCount: Int = 0,
    val averageCheck: Money = Money.ZERO,
    val limitProgress: BudgetLimitProgress? = null,
    val chartWindow: ChartWindowData? = null,
    val focusedBucketKey: Long? = null,
    val visibleWindowTotal: Money = Money.ZERO,
    val insights: CategoryInsightSummary? = null,
    val canManageLimit: Boolean = false,
    val dayGroups: List<CategoryDayGroup> = emptyList(),
    val accountsById: Map<String, Account> = emptyMap(),
    val isLoading: Boolean = true,
    val error: UiError? = null,
)