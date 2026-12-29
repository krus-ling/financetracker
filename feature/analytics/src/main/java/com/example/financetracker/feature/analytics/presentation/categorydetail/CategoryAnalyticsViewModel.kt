package com.example.financetracker.feature.analytics.presentation.categorydetail

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.analytics.domain.ActiveInsightScope
import com.example.financetracker.feature.analytics.domain.CategoryChartEngine
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.domain.InsightPeakMetric
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import com.example.financetracker.feature.analytics.domain.ZoomReturnAnchor
import com.example.financetracker.feature.analytics.presentation.BudgetLimitProgress
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Управляет периодом, окном графика и фокусом на детальном экране категории.
 *
 * Сумма категории, доля, средний чек, инсайты и список операций соответствуют активному
 * интервалу. Прогресс лимита относится ко всему месяцу окончания этого интервала.
 *
 * @param categoryId Идентификатор категории.
 * @param periodType Тип первоначального периода из навигации.
 * @param periodStartDate Начало первоначального периода включительно.
 * @param periodEndDate Конец первоначального периода включительно.
 * @param transactionRepository Источник истории категории и общих сумм за активный интервал.
 * @param categoryRepository Источник категорий и данных месячных лимитов.
 * @param accountRepository Источник действующих и удалённых счетов.
 * @param defaultDispatcher Диспетчер расчётов по истории операций.
 * @param zoneId Часовой пояс дат операций и границ запросов.
 * @param todayProvider Источник текущей локальной даты.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CategoryAnalyticsViewModel(
    private val categoryId: String,
    periodType: AnalyticsPeriodType,
    periodStartDate: LocalDate,
    periodEndDate: LocalDate,
    transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    accountRepository: AccountRepository,
    defaultDispatcher: CoroutineDispatcher,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val todayProvider: () -> LocalDate = { LocalDate.now(zoneId) },
) : ViewModel() {

    /** Выбранный пользователем период, к которому возвращается экран после снятия фокуса. */
    private data class BasePeriodState(
        val type: AnalyticsPeriodType,
        val startDate: LocalDate,
        val endDate: LocalDate,
    ) {
        /** Тип интервала для расчёта инсайтов без фокуса на столбце. */
        val scopeKind: InsightScopeKind
            get() = when (type) {
                AnalyticsPeriodType.WEEK -> InsightScopeKind.WEEK
                AnalyticsPeriodType.MONTH -> InsightScopeKind.MONTH
                AnalyticsPeriodType.YEAR -> InsightScopeKind.YEAR
                AnalyticsPeriodType.CUSTOM -> {
                    if (startDate == endDate) InsightScopeKind.DAY else InsightScopeKind.CUSTOM
                }
            }

        /** Последний день, доступный на графике и в активном интервале. */
        fun effectiveEnd(today: LocalDate): LocalDate = minOf(endDate, today).coerceAtLeast(startDate)
    }

    /** Состояние графика перед переходом к пику для точного возврата по крестику или «Назад». */
    private data class PeakReturnState(
        val scale: CategoryChartScale,
        val requestedEndKey: Long,
        val focusedBucketKey: Long?,
    )

    /** Позиция окна графика, выбранный столбец и сохранённая позиция перед щипком или пиком. */
    private data class ChartNavState(
        val scale: CategoryChartScale,
        val requestedEndKey: Long,
        val focusedBucketKey: Long? = null,
        val returnAnchor: ZoomReturnAnchor? = null,
        val peakReturn: PeakReturnState? = null,
    )

    /** Снимок для атомарного изменения базового периода и навигации графика. */
    private data class NavigationState(val period: BasePeriodState, val chart: ChartNavState)

    /** История действующих операций категории и дата первой операции. */
    private data class CategoryHistory(val transactions: List<Transaction>, val oldestDate: LocalDate?)

    /** Навигация с актуальными границами истории, окна и выбранного интервала. */
    private data class ResolvedNavigation(
        val navigation: NavigationState,
        val history: CategoryHistory,
        val today: LocalDate,
        val earliestDate: LocalDate,
        val periodEnd: LocalDate,
        val scope: ActiveInsightScope,
    )

    /** Итоги всех категорий с диапазоном запроса для проверки актуальности. */
    private data class ScopedSummary(val range: ClosedRange<LocalDate>, val summary: MonthlySummary)

    /** Согласованные данные для построения состояния экрана. */
    private data class RawCategoryData(
        val resolved: ResolvedNavigation,
        val summary: MonthlySummary,
        val category: Category?,
        val accountsById: Map<String, Account>,
    )

    private val _errorState = MutableStateFlow<UiError?>(null)
    private val navigationState = MutableStateFlow(
        initialNavigation(BasePeriodState(periodType, periodStartDate, periodEndDate)),
    )
    private val initialUiState = CategoryAnalyticsUiState(
        periodStartDate = periodStartDate,
        periodEndDate = periodEndDate,
        periodType = periodType,
    )

    private val accountsFlow = combine(
        accountRepository.getAllAccounts(),
        accountRepository.getDeletedAccounts(),
    ) { active, deleted -> (active + deleted).associateBy { it.id } }

    private val allCategoryTransactionsFlow = transactionRepository
        .observeTransactionsByCategoryIdByRange(categoryId, 0L, Long.MAX_VALUE)
        .map { transactions ->
            val active = transactions.filter { !it.isDeleted && it.type != TransactionType.TRANSFER }
            CategoryHistory(active, active.minOfOrNull { it.dateTime }?.let(::transactionDate))
        }

    private val resolvedNavigationFlow = combine(
        navigationState,
        allCategoryTransactionsFlow,
        ::resolveNavigation,
    )
        .flowOn(defaultDispatcher)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    private val activeRangeFlow = resolvedNavigationFlow
        .map { it.scope.startDate..it.scope.endDate }
        .distinctUntilChanged()
        .flatMapLatest { range ->
            transactionRepository.getMonthlySummary(
                range.start.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                range.endInclusive.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli(),
            ).map { ScopedSummary(range, it) }
        }

    private val rawDataFlow = combine(
        resolvedNavigationFlow,
        activeRangeFlow,
        categoryRepository.getAllCategories(),
        accountsFlow,
    ) { resolved, summary, categories, accounts ->
        val scope = resolved.scope
        if (summary.range == scope.startDate..scope.endDate) {
            RawCategoryData(resolved, summary.summary, categories.find { it.id == categoryId }, accounts)
        } else {
            null
        }
    }.filterNotNull()

    /** Реактивное состояние сводки, графика и списка операций категории. */
    val uiState: StateFlow<CategoryAnalyticsUiState> = combine(
        rawDataFlow,
        _errorState,
        ::buildUiState,
    )
        .flowOn(defaultDispatcher)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            initialUiState
        )

    /** Выбирает диапазон пресета и возвращает график к концу нового периода. */
    fun selectPeriodPreset(preset: CategoryPeriodPreset) {
        val today = todayProvider()
        val range = preset.rangeAt(today)
        val period = BasePeriodState(preset.periodType, range.start, range.endInclusive)
        navigationState.value = initialNavigation(period, today)
    }

    /** Выбирает диапазон дат включительно и возвращает график к его концу. */
    fun selectCustomPeriod(startDate: LocalDate, endDate: LocalDate) {
        val today = todayProvider()
        val start = minOf(startDate, endDate, today)
        val end = minOf(maxOf(startDate, endDate), today)
        navigationState.value = initialNavigation(BasePeriodState(AnalyticsPeriodType.CUSTOM, start, end), today)
    }

    /** Меняет масштаб по нажатию на вкладку. */
    fun selectChartScale(targetScale: CategoryChartScale) {
        changeChartScale(targetScale, anchorFraction = null)
    }

    /** Меняет масштаб вокруг [anchorFraction] и запоминает положение для обратного щипка. */
    fun zoomChart(targetScale: CategoryChartScale, anchorFraction: Float) {
        changeChartScale(targetScale, anchorFraction)
    }

    /** Сдвигает окно на [stepDelta] столбцов и снимает фокус. */
    fun panChart(stepDelta: Int) = updateChart { resolved, chart ->
        chart.copy(
            requestedEndKey = CategoryChartEngine.clampWindowEndKey(
                chart.requestedEndKey + stepDelta, chart.scale, resolved.earliestDate, resolved.periodEnd,
            ),
            focusedBucketKey = null,
            returnAnchor = null,
            peakReturn = null,
        )
    }

    /** Возвращает окно в конец выбранного периода и снимает фокус. */
    fun jumpToPeriodEnd() = updateChart { resolved, chart ->
        chart.copy(
            requestedEndKey = CategoryChartEngine.bucketKey(resolved.periodEnd, chart.scale),
            focusedBucketKey = null,
            returnAnchor = null,
            peakReturn = null,
        )
    }

    /** Выбирает видимый столбец или снимает фокус при повторном нажатии (с возвратом с пика). */
    fun toggleBarFocus(bucketKey: Long) = updateChart { _, chart ->
        val firstVisible = chart.requestedEndKey - chart.scale.visibleCount + 1
        if (bucketKey !in firstVisible..chart.requestedEndKey) return@updateChart chart
        if (bucketKey == chart.focusedBucketKey) {
            restoreOrClearFocus(chart)
        } else {
            chart.copy(
                focusedBucketKey = bucketKey,
                returnAnchor = null,
                peakReturn = null,
            )
        }
    }

    /** Снимает фокус со столбца или возвращает к состоянию до перехода к пику. */
    fun clearBarFocus() = updateChart { _, chart -> restoreOrClearFocus(chart) }

    /** Переключает масштаб и располагает окно вокруг даты или месяца пика активного интервала. */
    fun jumpToPeak() {
        val (date, scale) = when (val peak = uiState.value.insights?.peakMetric) {
            is InsightPeakMetric.PeakDay -> peak.date to CategoryChartScale.DAYS
            is InsightPeakMetric.LargestTransaction -> peak.date to CategoryChartScale.DAYS
            is InsightPeakMetric.PeakMonth -> peak.yearMonth.atDay(1) to CategoryChartScale.MONTHS
            null -> return
        }
        updateChart { resolved, chart ->
            val focusKey = CategoryChartEngine.bucketKey(date, scale)
            val requestedEndKey = focusKey + (scale.visibleCount - 1) / 2
            val shouldSaveReturn = chart.scale != scale || chart.focusedBucketKey != focusKey
            ChartNavState(
                scale = scale,
                requestedEndKey = CategoryChartEngine.clampWindowEndKey(
                    requestedEndKey, scale, resolved.earliestDate, resolved.periodEnd,
                ),
                focusedBucketKey = focusKey,
                peakReturn = if (shouldSaveReturn) {
                    PeakReturnState(chart.scale, chart.requestedEndKey, chart.focusedBucketKey)
                } else {
                    chart.peakReturn
                },
            )
        }
    }

    /** Возвращает масштаб и фокус к состоянию до перехода к пику, иначе просто снимает фокус. */
    private fun restoreOrClearFocus(chart: ChartNavState): ChartNavState =
        chart.peakReturn?.let { ret ->
            ChartNavState(
                scale = ret.scale,
                requestedEndKey = ret.requestedEndKey,
                focusedBucketKey = ret.focusedBucketKey,
            )
        } ?: chart.copy(focusedBucketKey = null, returnAnchor = null, peakReturn = null)

    /** Создаёт окно в конце периода с исходным масштабом и без фокуса. */
    private fun initialNavigation(period: BasePeriodState, today: LocalDate = todayProvider()): NavigationState {
        val end = period.effectiveEnd(today)
        val scale = CategoryChartEngine.defaultScaleForPeriod(period.type, period.startDate, end)
        return NavigationState(period, ChartNavState(scale, CategoryChartEngine.bucketKey(end, scale)))
    }

    /** Применяет зум к текущему окну с учётом границ истории и предыдущего щипка. */
    private fun changeChartScale(targetScale: CategoryChartScale, anchorFraction: Float?) =
        updateChart { resolved, chart ->
            if (chart.scale == targetScale) return@updateChart chart
            val result = CategoryChartEngine.zoomAnchored(
                currentScale = chart.scale,
                targetScale = targetScale,
                currentEndKey = chart.requestedEndKey,
                earliestDate = resolved.earliestDate,
                periodEnd = resolved.periodEnd,
                focusedBucketKey = chart.focusedBucketKey,
                anchorFraction = anchorFraction,
                previousAnchor = chart.returnAnchor,
            )
            ChartNavState(result.scale, result.endKey, result.focusKey, result.returnAnchor)
        }

    /** Применяет действие к актуальному окну, даже если итог за новый интервал ещё загружается. */
    private fun updateChart(transform: (ResolvedNavigation, ChartNavState) -> ChartNavState) {
        navigationState.update { current ->
            val history = resolvedNavigationFlow.replayCache.lastOrNull()?.history
                ?: CategoryHistory(emptyList(), null)
            val resolved = resolveNavigation(current, history)
            current.copy(chart = transform(resolved, resolved.navigation.chart))
        }
    }

    /** Ограничивает окно историей и определяет единый активный интервал для графика и сводки. */
    private fun resolveNavigation(current: NavigationState, history: CategoryHistory): ResolvedNavigation {
        val today = todayProvider()
        val period = current.period
        val end = period.effectiveEnd(today)
        val earliest = minOf(history.oldestDate ?: period.startDate, period.startDate)
        val chart = current.chart
        val clampedEndKey = CategoryChartEngine.clampWindowEndKey(chart.requestedEndKey, chart.scale, earliest, end)
        val firstVisible = clampedEndKey - chart.scale.visibleCount + 1
        val scope = CategoryChartEngine.resolveInsightScope(
            period.startDate, end, period.scopeKind, earliest, chart.scale,
            chart.focusedBucketKey?.takeIf { it in firstVisible..clampedEndKey },
        )
        val resolvedChart = chart.copy(
            requestedEndKey = clampedEndKey,
            focusedBucketKey = chart.focusedBucketKey.takeIf { scope.isFromChartFocus },
            peakReturn = chart.peakReturn.takeIf { scope.isFromChartFocus },
        )
        return ResolvedNavigation(current.copy(chart = resolvedChart), history, today, earliest, end, scope)
    }

    /** Определяет календарный день операции в часовом поясе экрана. */
    private fun transactionDate(dateTime: Long): LocalDate =
        Instant.ofEpochMilli(dateTime).atZone(zoneId).toLocalDate()

    /**
     * Обновляет или удаляет месячный лимит бюджета для данной категории.
     *
     * @param newLimit Новая сумма лимита (при `null` или отрицательном значении лимит сбрасывается).
     */
    fun updateBudgetLimit(newLimit: Money?) {
        viewModelScope.launch {
            try {
                categoryRepository
                    .updateBudgetLimit(categoryId, newLimit?.takeIf { it.isPositive })
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e("CategoryAnalyticsViewModel", "Failed to update budget limit", e)
                _errorState.value = UiError.UnknownError
            }
        }
    }

    /** Сбрасывает текущую ошибку операции. */
    fun clearError() {
        _errorState.value = null
    }

    /** Собирает состояние графика, сводки, месячного лимита и списка операций. */
    private fun buildUiState(
        data: RawCategoryData,
        error: UiError?,
    ): CategoryAnalyticsUiState {
        val resolved = data.resolved
        val (period, chart) = resolved.navigation
        val scope = resolved.scope
        val category = data.category
        val isIncome = category?.type == CategoryType.INCOME
        val canManageLimit = category?.type == CategoryType.EXPENSE
        val positiveLimit = category?.budgetLimit?.takeIf { canManageLimit && it.isPositive }
        val type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE
        val history = resolved.history.transactions
        val insights = CategoryChartEngine.buildInsights(
            categoryTransactions = history,
            period = period.startDate..resolved.periodEnd,
            periodKind = period.scopeKind,
            earliestDate = resolved.earliestDate,
            scale = chart.scale,
            today = resolved.today,
            zoneId = zoneId,
            isIncome = isIncome,
            focusedBucketKey = chart.focusedBucketKey,
            limit = positiveLimit,
        )
        val window = CategoryChartEngine.buildChartWindow(
            categoryTransactions = history,
            scale = chart.scale,
            requestedEndKey = chart.requestedEndKey,
            earliestDate = resolved.earliestDate,
            periodEnd = resolved.periodEnd,
            zoneId = zoneId,
            isIncome = isIncome,
            limit = positiveLimit,
        )
        val dateRange = scope.startDate..scope.endDate
        val activeTransactions = history.filter { it.type == type && transactionDate(it.dateTime) in dateRange }
        val periodTotal = insights.total
        val count = insights.transactionCount
        val overallTotal = if (isIncome) data.summary.income else data.summary.expense
        val sharePercent = if (overallTotal.isPositive) {
            (100.0 * periodTotal.minorUnits / overallTotal.minorUnits).coerceIn(0.0, 100.0).roundToInt()
        } else {
            0
        }

        val limitMonth = YearMonth.from(scope.endDate)
        val monthSpent = history
            .filter { it.type == TransactionType.EXPENSE && YearMonth.from(transactionDate(it.dateTime)) == limitMonth }
            .sumOfMoney { it.amount }

        return CategoryAnalyticsUiState(
            category = category,
            periodType = period.type,
            periodStartDate = scope.startDate,
            periodEndDate = scope.endDate,
            basePeriodType = period.type,
            basePeriodStartDate = period.startDate,
            basePeriodEndDate = period.endDate,
            activeScope = scope,
            limitMonth = limitMonth,
            periodTotal = periodTotal,
            sharePercent = sharePercent,
            transactionCount = count,
            averageCheck = if (count > 0) Money(periodTotal.minorUnits / count) else Money.ZERO,
            limitProgress = buildLimitProgress(positiveLimit, monthSpent, category),
            chartWindow = window,
            focusedBucketKey = chart.focusedBucketKey,
            visibleWindowTotal = window.buckets.filter { it.isInVisibleWindow }.sumOfMoney { it.amount },
            insights = insights,
            canManageLimit = canManageLimit,
            dayGroups = buildDayGroups(activeTransactions),
            accountsById = data.accountsById,
            isLoading = false,
            error = error,
        )
    }

    /**
     * Расчёт прогресса месячного лимита бюджета для расходной категории.
     */
    private fun buildLimitProgress(
        positiveLimit: Money?,
        currentMonthSpent: Money,
        category: Category?,
    ): BudgetLimitProgress? {
        if (category?.type != CategoryType.EXPENSE || positiveLimit == null) return null

        val progress = currentMonthSpent.minorUnits.toFloat() / positiveLimit.minorUnits.toFloat()
        val status = when {
            currentMonthSpent > positiveLimit -> BudgetLimitStatus.EXCEEDED
            progress >= WARNING_THRESHOLD -> BudgetLimitStatus.WARNING
            else -> BudgetLimitStatus.OK
        }

        return BudgetLimitProgress(
            categoryId = categoryId,
            name = category.name,
            iconRes = category.iconRes,
            spent = currentMonthSpent,
            limit = positiveLimit,
            remaining = positiveLimit - currentMonthSpent,
            percent = (progress * 100f).roundToInt(),
            progress = progress,
            status = status
        )
    }

    /**
     * Группировка транзакций по дням с хронологической сортировкой по убыванию.
     */
    private fun buildDayGroups(periodTransactions: List<Transaction>): List<CategoryDayGroup> {
        return periodTransactions
            .groupBy { transactionDate(it.dateTime) }
            .entries
            .sortedByDescending { it.key }
            .map { (date, txs) ->
                val sortedTxs = txs.sortedByDescending { it.dateTime }
                val dailyTotal = Money(
                    sortedTxs.sumOf { tx ->
                        if (tx.type == TransactionType.INCOME) {
                            tx.amount.minorUnits
                        } else -tx.amount.minorUnits
                    }
                )
                CategoryDayGroup(
                    date = date,
                    dailyTotal = dailyTotal,
                    transactions = sortedTxs
                )
            }
    }

    companion object {
        /** Порог предупреждения об исчерпании лимита бюджета (80%). */
        private const val WARNING_THRESHOLD = 0.8f
    }
}
