package com.example.financetracker.feature.analytics.presentation

import androidx.compose.runtime.Immutable
import com.example.financetracker.core.model.Money
import com.example.financetracker.feature.analytics.domain.CategoryMover
import com.example.financetracker.feature.analytics.domain.DynamicsChartMode
import com.example.financetracker.feature.analytics.domain.DynamicsChartWindow
import com.example.financetracker.feature.analytics.domain.DynamicsComparisonInsight
import com.example.financetracker.feature.analytics.domain.DynamicsSummaryInsight
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsTab
import com.example.financetracker.feature.analytics.presentation.model.BalanceTone
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import java.time.LocalDate

/**
 * Агрегированная доля одной категории за выбранный период.
 *
 * @property categoryId Идентификатор категории (или [AnalyticsViewModel.UNCATEGORIZED_ID] для операций без категории).
 * @property name Название категории; `null`, если категория не найдена или не задана (UI подставляет «Без категории»).
 * @property iconRes Ключ иконки категории для `CategoryIcon`.
 * @property amount Суммарный объём операций по категории за период.
 * @property percent Округлённый процент от общей суммы активной вкладки (`0..100`).
 * @property fraction Точная доля от общей суммы (`0f..1f`) для кольца и полосы прогресса.
 */
@Immutable
data class CategoryAnalyticsSlice(
    val categoryId: String,
    val name: String?,
    val iconRes: String?,
    val amount: Money,
    val percent: Int,
    val fraction: Float
)

/**
 * Прогресс исполнения месячного лимита бюджета по одной расходной категории.
 *
 * @property categoryId Идентификатор категории.
 * @property name Название категории.
 * @property iconRes Ключ иконки категории для `CategoryIcon`.
 * @property spent Потрачено за выбранный месяц.
 * @property limit Установленный месячный лимит (всегда `> 0`).
 * @property remaining Разница `limit - spent`; отрицательное значение означает перерасход на `remaining.abs()`.
 * @property percent Процент использования лимита (может быть `> 100` при превышении).
 * @property progress Отношение `spent / limit` (может быть `> 1f`).
 * @property status Статус светофора ([BudgetLimitStatus.OK], [BudgetLimitStatus.WARNING], [BudgetLimitStatus.EXCEEDED]).
 */
@Immutable
data class BudgetLimitProgress(
    val categoryId: String,
    val name: String,
    val iconRes: String?,
    val spent: Money,
    val limit: Money,
    val remaining: Money,
    val percent: Int,
    val progress: Float,
    val status: BudgetLimitStatus
)

/**
 * Полное состояние вкладки «Динамика» на экране аналитики.
 *
 * @property window Окно графика вместе с буфером прокрутки и осями Y.
 * @property chartMode Активный режим графика (`PAIRED` или `NET`).
 * @property highlightedBucketKey Ключ подсвеченного столбца: в «родном» масштабе соответствует активному периоду, в «неродном» — временному фокусу.
 * @property hasTemporaryFocus `true`, когда выбран столбец в «неродном» масштабе (или в произвольном периоде), временно переопределяющий карточку периода и сводку.
 * @property activeScopeStart Начало активного интервала для блоков «Итоги», «Сравнение» и «Главные изменения».
 * @property activeScopeEnd Конец активного интервала включительно.
 * @property activeScopeKind Календарный тип активного интервала.
 * @property summary Сводка блока «Итоги».
 * @property comparison Сравнение активного интервала с предыдущим сопоставимым периодом.
 * @property topMovers Топ расходных категорий по абсолютному изменению суммы.
 * @property today Текущая локальная дата (используется для относительных формулировок и ограничения будущего).
 */
@Immutable
data class AnalyticsDynamicsUiState(
    val window: DynamicsChartWindow,
    val chartMode: DynamicsChartMode,
    val highlightedBucketKey: Long?,
    val hasTemporaryFocus: Boolean,
    val activeScopeStart: LocalDate,
    val activeScopeEnd: LocalDate,
    val activeScopeKind: InsightScopeKind,
    val summary: DynamicsSummaryInsight,
    val comparison: DynamicsComparisonInsight,
    val topMovers: List<CategoryMover>,
    val today: LocalDate,
)

/**
 * Полное состояние экрана аналитики (без привязки к Android-ресурсам и `Context`).
 *
 * @property periodType Выбранный тип периода (Неделя, Месяц, Год, Произвольный).
 * @property periodStartDate Первый день периода (включительно).
 * @property periodEndDate Последний день периода (включительно).
 * @property selectedTab Активная вкладка (`Расходы` / `Доходы` / `Динамика`).
 * @property selectedSegmentId Выделенный сектор кольца (`categoryId`) или `null`, если ничего не выделено.
 * @property incomeTotal Сумма доходов за период (или за временный фокус на вкладке «Динамика»). Переводы исключены.
 * @property expenseTotal Сумма расходов за период (или за временный фокус на вкладке «Динамика»). Переводы исключены.
 * @property balanceTotal Разница `incomeTotal - expenseTotal`.
 * @property balanceTone Визуальный тон разницы (положительный, отрицательный или нейтральный ноль).
 * @property activeTabTotal Общая сумма по активной вкладке (`Расходы` или `Доходы`).
 * @property categorySlices Разбивка активной вкладки по категориям, отсортированная по убыванию суммы.
 * @property budgetLimits Прогресс по месячным лимитам расходов, отсортированный по убыванию [BudgetLimitProgress.progress].
 * @property showBudgetLimitsSection `true`, если текущие фильтры допускают показ секции лимитов (`Расходы` + `Месяц`).
 * @property dynamics Состояние вкладки «Динамика» (`null`, когда активна другая вкладка).
 * @property isLoading `true` до первого прихода данных из репозиториев.
 * @property canNavigateForward `true`, если разрешён сдвиг периода вперёд (период заканчивается строго до сегодня).
 */
@Immutable
data class AnalyticsUiState(
    val periodType: AnalyticsPeriodType = AnalyticsPeriodType.MONTH,
    val periodStartDate: LocalDate,
    val periodEndDate: LocalDate,
    val selectedTab: AnalyticsTab = AnalyticsTab.EXPENSE,
    val selectedSegmentId: String? = null,
    val incomeTotal: Money = Money.ZERO,
    val expenseTotal: Money = Money.ZERO,
    val balanceTotal: Money = Money.ZERO,
    val balanceTone: BalanceTone = BalanceTone.NEUTRAL,
    val activeTabTotal: Money = Money.ZERO,
    val categorySlices: List<CategoryAnalyticsSlice> = emptyList(),
    val budgetLimits: List<BudgetLimitProgress> = emptyList(),
    val showBudgetLimitsSection: Boolean = true,
    val dynamics: AnalyticsDynamicsUiState? = null,
    val isLoading: Boolean = true,
    val canNavigateForward: Boolean = false
)
