package com.example.financetracker.feature.analytics.presentation.categorydetail

import androidx.compose.runtime.Immutable
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.analytics.presentation.BudgetLimitProgress
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import java.time.LocalDate
import java.time.YearMonth

/**
 * Модель столбца 6-месячного гистограммного графика расходов/доходов категории.
 *
 * @property yearMonth Месяц и год, соответствующий столбцу графика.
 * @property amount Сумма трат или поступлений за этот месяц.
 * @property isOverLimit Признак превышения установленного лимита в этом месяце (только для расходных категорий).
 * @property deltaPercent Относительное изменение суммы к предыдущему месяцу в процентах (`null` для первого столбца или при 0 в прошлом месяце).
 */
@Immutable
data class CategoryMonthBar(
    val yearMonth: YearMonth,
    val amount: Money,
    val isOverLimit: Boolean,
    val deltaPercent: Int?,
)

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
 * @property periodType Тип отображаемого периода (передаётся с главного экрана аналитики).
 * @property periodStartDate Начальная дата анализируемого интервала (включительно).
 * @property periodEndDate Конечная дата анализируемого интервала (включительно).
 * @property limitMonth Месяц, к которому привязан текущий лимит (соответствует месяцу [periodEndDate]).
 * @property periodTotal Итоговая сумма операций категории за период.
 * @property sharePercent Доля этой категории от общего объёма доходов или расходов за период (в процентах `0..100`).
 * @property transactionCount Количество операций категории за выбранный период.
 * @property averageCheck Средний чек операции (`periodTotal / transactionCount`).
 * @property limitProgress Прогресс исполнения месячного лимита по категории (`null`, если категория доходная или лимит не задан).
 * @property canManageLimit `true`, если категория расходная и для неё доступна установка/редактирование лимита бюджета.
 * @property monthlyBars Список из 6 столбцов для гистограммы трат по месяцам (от `limitMonth.minusMonths(5)` до `limitMonth`).
 * @property selectedBarIndex Индекс текущего выбранного столбца графика (по умолчанию `5` — текущий месяц).
 * @property dayGroups Сгруппированный по дням список операций категории за выбранный период.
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
    val limitMonth: YearMonth = YearMonth.from(periodEndDate),
    val periodTotal: Money = Money.ZERO,
    val sharePercent: Int = 0,
    val transactionCount: Int = 0,
    val averageCheck: Money = Money.ZERO,
    val limitProgress: BudgetLimitProgress? = null,
    val canManageLimit: Boolean = false,
    val monthlyBars: List<CategoryMonthBar> = emptyList(),
    val selectedBarIndex: Int = 5,
    val dayGroups: List<CategoryDayGroup> = emptyList(),
    val accountsById: Map<String, Account> = emptyMap(),
    val isLoading: Boolean = true,
    val error: UiError? = null,
)