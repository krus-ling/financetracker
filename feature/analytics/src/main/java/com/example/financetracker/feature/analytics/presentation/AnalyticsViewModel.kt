package com.example.financetracker.feature.analytics.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.feature.analytics.domain.AnalyticsDynamicsEngine
import com.example.financetracker.feature.analytics.domain.AnalyticsPeriodCalculator
import com.example.financetracker.feature.analytics.domain.CategoryChartEngine
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.domain.DynamicsChartMode
import com.example.financetracker.feature.analytics.domain.DynamicsPeakMetric
import com.example.financetracker.feature.analytics.domain.ZoomReturnAnchor
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsTab
import com.example.financetracker.feature.analytics.presentation.model.BalanceTone
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * ViewModel экрана аналитики.
 *
 * Реактивно объединяет выбранный пользователем период/вкладку ([filterState]),
 * единый поток истории операций ([TransactionRepository.observeTransactionsInRange])
 * и список категорий ([CategoryRepository.getAllCategories]), вычисляя сводку доходов/расходов,
 * разбивку по категориям, прогресс месячных лимитов бюджета и вкладку «Динамика».
 *
 * Все вычисления выполняются на [defaultDispatcher] без привязки к Android `Context` —
 * форматирование строк, плюралы и скрытие сумм происходят на уровне UI.
 *
 * @param transactionRepository Источник операций за всю доступную историю.
 * @param categoryRepository Источник категорий и их месячных лимитов.
 * @param defaultDispatcher Диспетчер для фоновой агрегации данных.
 * @param todayProvider Поставщик текущей даты (подменяется в unit-тестах).
 * @param zoneId Часовой пояс для перевода [LocalDate] в миллисекунды полуинтервала `[start, end)`.
 */
class AnalyticsViewModel(
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    defaultDispatcher: CoroutineDispatcher,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    /** Сохранённая позиция графика динамики перед переходом к пику для точного возврата. */
    private data class DynamicsPeakReturn(
        val scale: CategoryChartScale,
        val windowEndKey: Long,
        val tempFocusBucketKey: Long?,
    )

    /** Внутреннее состояние навигации графика вкладки «Динамика». */
    private data class DynamicsNavState(
        val mode: DynamicsChartMode = DynamicsChartMode.PAIRED,
        val scale: CategoryChartScale = CategoryChartScale.MONTHS,
        val windowEndKey: Long,
        val tempFocusBucketKey: Long? = null,
        val returnAnchor: ZoomReturnAnchor? = null,
        val peakReturn: DynamicsPeakReturn? = null,
    )

    /** Внутреннее состояние фильтров навигации и отображения. */
    private data class FilterState(
        val periodType: AnalyticsPeriodType = AnalyticsPeriodType.MONTH,
        val startDate: LocalDate,
        val endDate: LocalDate,
        val selectedTab: AnalyticsTab = AnalyticsTab.EXPENSE,
        val selectedSegmentId: String? = null,
        val dynamics: DynamicsNavState,
    )

    /** Начальный диапазон дат (текущий месяц) для инициализации состояния при старте [AnalyticsViewModel]. */
    private val initialToday = todayProvider()
    private val initialRange = AnalyticsPeriodCalculator.rangeFor(
        type = AnalyticsPeriodType.MONTH,
        anchorDate = initialToday,
        zoneId = zoneId,
    )
    private val initialDynamicsScale = AnalyticsDynamicsEngine.nativeScaleFor(
        periodType = AnalyticsPeriodType.MONTH,
        startDate = initialRange.startDate,
        endDate = initialRange.endDate,
    )

    /** Реактивный поток внутренних фильтров пользователя (период, даты, вкладка, сектор, динамика). */
    private val filterState = MutableStateFlow(
        FilterState(
            startDate = initialRange.startDate,
            endDate = initialRange.endDate,
            dynamics = DynamicsNavState(
                scale = initialDynamicsScale,
                windowEndKey = CategoryChartEngine.bucketKey(initialToday, initialDynamicsScale),
            ),
        ),
    )

    /** Начальное UI-состояние для моментальной отрисовки экрана до выполнения первой подписки. */
    private val initialUiState = AnalyticsUiState(
        periodStartDate = initialRange.startDate,
        periodEndDate = initialRange.endDate,
    )

    /**
     * Единый поток операций за всю доступную историю.
     * Одна подписка исключает повторные SQL-запросы при переключении вкладок, периодов и свайпах графика.
     */
    private val allTransactionsFlow = transactionRepository.observeTransactionsInRange(
        startTime = Long.MIN_VALUE,
        endTime = Long.MAX_VALUE,
    )

    /** Основной реактивный поток состояния экрана для подписки через `collectAsStateWithLifecycle()`. */
    val uiState: StateFlow<AnalyticsUiState> = combine(
        filterState,
        allTransactionsFlow,
        categoryRepository.getAllCategories(),
        ::buildUiState,
    )
        .flowOn(defaultDispatcher)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            initialUiState,
        )

    /**
     * Переключает тип периода (Неделя, Месяц, Год, Произвольный).
     *
     * Для стандартных типов пересчитывает интервал относительно текущей даты.
     * Для [AnalyticsPeriodType.CUSTOM] сохраняет текущий интервал, чтобы затем
     * пользователь мог уточнить его через календарь. Всегда сбрасывает выбранный сектор
     * и временный фокус на вкладке «Динамика», возвращая её к «родному» масштабу.
     */
    fun selectPeriodType(type: AnalyticsPeriodType) {
        val today = todayProvider()
        filterState.update { current ->
            val (newStart, newEnd) = if (type == AnalyticsPeriodType.CUSTOM) {
                current.startDate to current.endDate
            } else {
                val range = AnalyticsPeriodCalculator.rangeFor(
                    type = type,
                    anchorDate = today,
                    zoneId = zoneId,
                )
                range.startDate to range.endDate
            }
            val nativeScale = AnalyticsDynamicsEngine.nativeScaleFor(type, newStart, newEnd)
            val anchorEnd = minOf(newEnd, today).coerceAtLeast(newStart)
            current.copy(
                periodType = type,
                startDate = newStart,
                endDate = newEnd,
                selectedSegmentId = null,
                dynamics = current.dynamics.copy(
                    scale = nativeScale,
                    windowEndKey = CategoryChartEngine.bucketKey(anchorEnd, nativeScale),
                    tempFocusBucketKey = null,
                    returnAnchor = null,
                    peakReturn = null,
                ),
            )
        }
    }

    /** Сдвигает текущий период на один шаг назад и сбрасывает выбранный сектор. */
    fun navigatePreviousPeriod() = shiftPeriod(direction = -1)

    /** Сдвигает текущий период на один шаг вперёд (если не достигнута текущая дата) и сбрасывает сектор. */
    fun navigateNextPeriod() = shiftPeriod(direction = 1)

    /**
     * Устанавливает произвольный диапазон дат (режим [AnalyticsPeriodType.CUSTOM]).
     * Если [startDate] позже [endDate], даты автоматически нормализуются по возрастанию.
     */
    fun selectCustomRange(startDate: LocalDate, endDate: LocalDate) {
        val today = todayProvider()
        val range = AnalyticsPeriodCalculator.rangeFor(
            type = AnalyticsPeriodType.CUSTOM,
            anchorDate = today,
            customStart = startDate,
            customEnd = endDate,
            zoneId = zoneId,
        )
        val nativeScale = AnalyticsDynamicsEngine.nativeScaleFor(
            AnalyticsPeriodType.CUSTOM,
            range.startDate,
            range.endDate,
        )
        val anchorEnd = minOf(range.endDate, today).coerceAtLeast(range.startDate)
        filterState.update { current ->
            current.copy(
                periodType = AnalyticsPeriodType.CUSTOM,
                startDate = range.startDate,
                endDate = range.endDate,
                selectedSegmentId = null,
                dynamics = current.dynamics.copy(
                    scale = nativeScale,
                    windowEndKey = CategoryChartEngine.bucketKey(anchorEnd, nativeScale),
                    tempFocusBucketKey = null,
                    returnAnchor = null,
                    peakReturn = null,
                ),
            )
        }
    }

    /** Переключает активную вкладку (`Расходы` / `Доходы` / `Динамика`) и сбрасывает выбранный сектор. */
    fun selectTab(tab: AnalyticsTab) {
        filterState.update { current ->
            current.copy(
                selectedTab = tab,
                selectedSegmentId = null,
            )
        }
    }

    /**
     * Устанавливает или снимает выделение сектора кольцевой диаграммы.
     *
     * @param segmentId Идентификатор категории (`categoryId`) или `null` для сброса выделения.
     */
    fun selectSegment(segmentId: String?) {
        filterState.update { current ->
            current.copy(selectedSegmentId = segmentId)
        }
    }

    /** Переключает режим графика вкладки «Динамика» (`Доходы / Расходы` ↔ `Разница`). */
    fun selectDynamicsChartMode(mode: DynamicsChartMode) {
        filterState.update { current ->
            if (current.dynamics.mode == mode) current
            else current.copy(dynamics = current.dynamics.copy(mode = mode))
        }
    }

    /** Меняет масштаб графика динамики через выпадающее меню, якорясь на конце активного периода. */
    fun selectDynamicsScale(targetScale: CategoryChartScale) {
        val today = todayProvider()
        val earliest = earliestDateOr(today)
        filterState.update { current ->
            val nav = current.dynamics
            if (nav.scale == targetScale && nav.tempFocusBucketKey == null) return@update current
            val focusAnchor = nav.tempFocusBucketKey
                ?.takeIf { !AnalyticsDynamicsEngine.isNativeSelectablePeriod(current.periodType, targetScale) }
            val result = CategoryChartEngine.zoomAnchored(
                currentScale = nav.scale,
                targetScale = targetScale,
                currentEndKey = nav.windowEndKey,
                earliestDate = earliest,
                periodEnd = today,
                focusedBucketKey = focusAnchor,
                anchorFraction = null,
                previousAnchor = null,
            )
            current.copy(
                dynamics = nav.copy(
                    scale = result.scale,
                    windowEndKey = result.endKey,
                    tempFocusBucketKey = null,
                    returnAnchor = null,
                    peakReturn = null,
                ),
            )
        }
    }

    /** Меняет масштаб графика динамики щипком (pinch) относительно [anchorFraction]. */
    fun zoomDynamicsChart(targetScale: CategoryChartScale, anchorFraction: Float) {
        val today = todayProvider()
        val earliest = earliestDateOr(today)
        filterState.update { current ->
            val nav = current.dynamics
            if (nav.scale == targetScale) return@update current
            val isTargetNative = AnalyticsDynamicsEngine.isNativeSelectablePeriod(current.periodType, targetScale)
            val result = CategoryChartEngine.zoomAnchored(
                currentScale = nav.scale,
                targetScale = targetScale,
                currentEndKey = nav.windowEndKey,
                earliestDate = earliest,
                periodEnd = today,
                focusedBucketKey = nav.tempFocusBucketKey,
                anchorFraction = anchorFraction,
                previousAnchor = nav.returnAnchor,
            )
            val nextFocus = if (isTargetNative) null else result.focusKey
            current.copy(
                dynamics = nav.copy(
                    scale = result.scale,
                    windowEndKey = result.endKey,
                    tempFocusBucketKey = nextFocus,
                    returnAnchor = result.returnAnchor,
                    peakReturn = if (nextFocus == null) null else nav.peakReturn,
                ),
            )
        }
    }

    /** Сдвигает видимое окно графика динамики на [stepDelta] столбцов. */
    fun panDynamicsChart(stepDelta: Int) {
        if (stepDelta == 0) return
        val bounds = uiState.value.dynamics?.window
        filterState.update { current ->
            val nav = current.dynamics
            val requested = nav.windowEndKey + stepDelta
            val clamped = if (bounds != null && bounds.scale == nav.scale) {
                requested.coerceIn(bounds.oldestEndKey, bounds.newestEndKey)
            } else {
                val maxKey = CategoryChartEngine.bucketKey(todayProvider(), nav.scale)
                minOf(requested, maxKey)
            }
            val startKey = clamped - nav.scale.visibleCount + 1
            val keepFocus = nav.tempFocusBucketKey?.takeIf { it in startKey..clamped }
            current.copy(
                dynamics = nav.copy(
                    windowEndKey = clamped,
                    tempFocusBucketKey = keepFocus,
                    returnAnchor = if (clamped != nav.windowEndKey) null else nav.returnAnchor,
                    peakReturn = if (keepFocus == null) null else nav.peakReturn,
                ),
            )
        }
    }

    /**
     * Обрабатывает нажатие на столбец графика динамики (Вариант A).
     *
     * В «родном» масштабе (`WEEK/WEEKS`, `MONTH/MONTHS`, `YEAR/YEARS`) напрямую переключает
     * базовый период в `AnalyticsPeriodCard` без сдвига окна графика.
     * В «неродном» масштабе (или в `CUSTOM`) переключает временный фокус на столбце.
     */
    fun toggleDynamicsBucket(bucketKey: Long) {
        val today = todayProvider()
        filterState.update { current ->
            val nav = current.dynamics
            val bucketStart = CategoryChartEngine.bucketStart(bucketKey, nav.scale)
            if (bucketStart.isAfter(today)) return@update current

            if (AnalyticsDynamicsEngine.isNativeSelectablePeriod(current.periodType, nav.scale)) {
                val range = AnalyticsPeriodCalculator.rangeFor(
                    type = current.periodType,
                    anchorDate = bucketStart,
                    zoneId = zoneId,
                )
                current.copy(
                    startDate = range.startDate,
                    endDate = range.endDate,
                    selectedSegmentId = null,
                    dynamics = nav.copy(
                        tempFocusBucketKey = null,
                        peakReturn = null,
                    ),
                )
            } else {
                if (nav.tempFocusBucketKey == bucketKey) {
                    restoreFromPeakOrClear(current)
                } else {
                    current.copy(
                        dynamics = nav.copy(
                            tempFocusBucketKey = bucketKey,
                            peakReturn = null,
                        ),
                    )
                }
            }
        }
    }

    /** Сбрасывает временный фокус на графике динамики (или возвращает позицию перед переходом к пику). */
    fun clearDynamicsFocus() {
        filterState.update(::restoreFromPeakOrClear)
    }

    /** Переводит график динамики к пиковому дню или месяцу расходов и подсвечивает его временным фокусом. */
    fun jumpToDynamicsPeak() {
        val peak = uiState.value.dynamics?.summary?.peakExpense ?: return
        val (targetScale, targetDate) = when (peak) {
            is DynamicsPeakMetric.PeakDay -> CategoryChartScale.DAYS to peak.date
            is DynamicsPeakMetric.PeakMonth -> CategoryChartScale.MONTHS to peak.yearMonth.atDay(1)
            is DynamicsPeakMetric.LargestExpense -> return
        }
        val today = todayProvider()
        val earliest = earliestDateOr(today)
        val targetKey = CategoryChartEngine.bucketKey(targetDate, targetScale)
        val centeredEndKey = CategoryChartEngine.clampWindowEndKey(
            requestedEndKey = targetKey + targetScale.visibleCount / 2,
            scale = targetScale,
            earliestDate = earliest,
            periodEnd = today,
        )

        filterState.update { current ->
            val nav = current.dynamics
            val savedReturn = nav.peakReturn ?: DynamicsPeakReturn(
                scale = nav.scale,
                windowEndKey = nav.windowEndKey,
                tempFocusBucketKey = nav.tempFocusBucketKey,
            )
            current.copy(
                dynamics = nav.copy(
                    scale = targetScale,
                    windowEndKey = centeredEndKey,
                    tempFocusBucketKey = targetKey,
                    returnAnchor = null,
                    peakReturn = savedReturn,
                ),
            )
        }
    }

    private fun restoreFromPeakOrClear(current: FilterState): FilterState {
        val nav = current.dynamics
        val peakReturn = nav.peakReturn
        return if (peakReturn != null) {
            current.copy(
                dynamics = nav.copy(
                    scale = peakReturn.scale,
                    windowEndKey = peakReturn.windowEndKey,
                    tempFocusBucketKey = peakReturn.tempFocusBucketKey,
                    returnAnchor = null,
                    peakReturn = null,
                ),
            )
        } else {
            current.copy(
                dynamics = nav.copy(
                    tempFocusBucketKey = null,
                ),
            )
        }
    }

    private fun earliestDateOr(fallback: LocalDate): LocalDate {
        val oldestBucket = uiState.value.dynamics?.window?.let { window ->
            CategoryChartEngine.bucketStart(
                window.oldestEndKey - window.scale.visibleCount + 1,
                window.scale,
            )
        }
        return if (oldestBucket != null) minOf(oldestBucket, fallback) else fallback
    }

    /**
     * Формирует итоговый [AnalyticsUiState] на основе текущих фильтров, всей истории операций и категорий.
     */
    private fun buildUiState(
        filter: FilterState,
        allTransactions: List<Transaction>,
        categories: List<Category>,
    ): AnalyticsUiState {
        val today = todayProvider()
        val startMillis = filter.startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = filter.endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val periodTransactions = allTransactions.filter { !it.isDeleted && it.dateTime in startMillis..<endMillis }

        val categoriesById = categories.associateBy { it.id }
        val dynamicsState = if (filter.selectedTab == AnalyticsTab.DYNAMICS) {
            buildDynamicsUiState(filter, allTransactions, categoriesById, today)
        } else {
            null
        }

        val incomeTotal: Money
        val expenseTotal: Money
        if (dynamicsState != null && dynamicsState.hasTemporaryFocus) {
            incomeTotal = dynamicsState.summary.income
            expenseTotal = dynamicsState.summary.expense
        } else {
            incomeTotal = periodTransactions
                .filter { it.type == TransactionType.INCOME }
                .sumOfMoney { it.amount }
            expenseTotal = periodTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOfMoney { it.amount }
        }
        val balanceTotal = incomeTotal - expenseTotal
        val balanceTone = when {
            balanceTotal.isPositive -> BalanceTone.POSITIVE
            balanceTotal.isNegative -> BalanceTone.NEGATIVE
            else -> BalanceTone.NEUTRAL
        }

        val (activeTabTotal, slices) = buildCategorySlices(filter.selectedTab, periodTransactions, categoriesById)
        val validSelectedSegment = filter.selectedSegmentId
            ?.takeIf { id -> slices.any { it.categoryId == id } }

        val showLimits = filter.selectedTab == AnalyticsTab.EXPENSE &&
            filter.periodType == AnalyticsPeriodType.MONTH
        val limits = if (showLimits) buildBudgetLimits(periodTransactions, categories) else emptyList()

        return AnalyticsUiState(
            periodType = filter.periodType,
            periodStartDate = filter.startDate,
            periodEndDate = filter.endDate,
            canNavigateForward = AnalyticsPeriodCalculator.canNavigateForward(filter.endDate, today),
            selectedTab = filter.selectedTab,
            selectedSegmentId = validSelectedSegment,
            incomeTotal = incomeTotal,
            expenseTotal = expenseTotal,
            balanceTotal = balanceTotal,
            balanceTone = balanceTone,
            activeTabTotal = activeTabTotal,
            categorySlices = slices,
            budgetLimits = limits,
            showBudgetLimitsSection = showLimits,
            dynamics = dynamicsState,
            isLoading = false,
        )
    }

    /** Собирает состояние вкладки «Динамика» через чистый [AnalyticsDynamicsEngine]. */
    private fun buildDynamicsUiState(
        filter: FilterState,
        allTransactions: List<Transaction>,
        categoriesById: Map<String, Category>,
        today: LocalDate,
    ): AnalyticsDynamicsUiState {
        val nav = filter.dynamics
        val earliestDate = AnalyticsDynamicsEngine.earliestCashFlowDate(allTransactions, zoneId)
            ?.let { minOf(it, filter.startDate, today) }
            ?: minOf(filter.startDate, today)

        val window = AnalyticsDynamicsEngine.buildWindow(
            transactions = allTransactions,
            scale = nav.scale,
            mode = nav.mode,
            requestedEndKey = nav.windowEndKey,
            earliestDate = earliestDate,
            maxDate = today,
            zoneId = zoneId,
        )

        val isNative = AnalyticsDynamicsEngine.isNativeSelectablePeriod(filter.periodType, nav.scale)
        val tempFocusKey = nav.tempFocusBucketKey?.takeIf { !isNative }
        val tempFocusBucket = tempFocusKey?.let { key ->
            window.buckets.firstOrNull { it.key == key }
        }
        val hasTempFocus = tempFocusBucket != null

        val highlightedBucketKey = when {
            hasTempFocus -> tempFocusBucket.key
            isNative -> CategoryChartEngine.bucketKey(filter.startDate, nav.scale)
            else -> null
        }

        val scopeStart: LocalDate
        val scopeEnd: LocalDate
        val scopeKind = if (hasTempFocus) {
            scopeStart = tempFocusBucket.startDate
            scopeEnd = tempFocusBucket.endDate
            AnalyticsDynamicsEngine.scopeKindForScale(nav.scale)
        } else {
            scopeStart = filter.startDate
            scopeEnd = minOf(filter.endDate, today).coerceAtLeast(filter.startDate)
            AnalyticsDynamicsEngine.scopeKindForPeriod(filter.periodType, filter.startDate, filter.endDate)
        }

        val summary = AnalyticsDynamicsEngine.buildSummary(
            transactions = allTransactions,
            scopeStart = scopeStart,
            scopeEnd = scopeEnd,
            scopeKind = scopeKind,
            zoneId = zoneId,
        )
        val comparison = AnalyticsDynamicsEngine.buildComparison(
            transactions = allTransactions,
            scopeStart = scopeStart,
            scopeEnd = scopeEnd,
            scopeKind = scopeKind,
            zoneId = zoneId,
        )
        val topMovers = AnalyticsDynamicsEngine.buildTopMovers(
            transactions = allTransactions,
            categoriesById = categoriesById,
            currentRange = comparison.currentStart..comparison.currentEnd,
            prevRange = comparison.prevStart..comparison.prevEnd,
            zoneId = zoneId,
            limit = 4,
        )

        return AnalyticsDynamicsUiState(
            window = window,
            chartMode = nav.mode,
            highlightedBucketKey = highlightedBucketKey,
            hasTemporaryFocus = hasTempFocus,
            activeScopeStart = scopeStart,
            activeScopeEnd = scopeEnd,
            activeScopeKind = scopeKind,
            summary = summary,
            comparison = comparison,
            topMovers = topMovers,
            today = today,
        )
    }

    /**
     * Группирует операции по категориям для активной вкладки и рассчитывает их доли.
     */
    private fun buildCategorySlices(
        tab: AnalyticsTab,
        transactions: List<Transaction>,
        categoriesById: Map<String, Category>,
    ): Pair<Money, List<CategoryAnalyticsSlice>> {
        val targetType = when (tab) {
            AnalyticsTab.EXPENSE -> TransactionType.EXPENSE
            AnalyticsTab.INCOME -> TransactionType.INCOME
            AnalyticsTab.DYNAMICS -> return Money.ZERO to emptyList()
        }

        val filtered = transactions.filter { it.type == targetType }
        val total = filtered.sumOfMoney { it.amount }
        if (total.minorUnits <= 0L) return Money.ZERO to emptyList()

        val slices = filtered
            .groupBy { it.categoryId.ifBlank { UNCATEGORIZED_ID } }
            .map { (catId, txs) ->
                val amount = txs.sumOfMoney { it.amount }
                val fraction = (amount.minorUnits.toFloat() / total.minorUnits.toFloat()).coerceIn(0f, 1f)

                val category = categoriesById[catId]
                CategoryAnalyticsSlice(
                    categoryId = catId,
                    name = category?.name,
                    iconRes = category?.iconRes,
                    amount = amount,
                    percent = (fraction * 100f).roundToInt(),
                    fraction = fraction,
                )
            }
            .sortedByDescending { it.amount.minorUnits }

        return total to slices
    }

    /**
     * Рассчитывает прогресс исполнения месячных лимитов бюджета по расходным категориям.
     */
    private fun buildBudgetLimits(
        transactions: List<Transaction>,
        categories: List<Category>,
    ): List<BudgetLimitProgress> {
        val spentByCategory = transactions
            .filter { it.type == TransactionType.EXPENSE && it.categoryId.isNotBlank() }
            .groupBy { it.categoryId }
            .mapValues { (_, txs) -> txs.sumOfMoney { it.amount } }

        return categories
            .filter {
                !it.isHidden &&
                    it.type == CategoryType.EXPENSE &&
                    it.budgetLimit != null &&
                    it.budgetLimit!!.isPositive
            }
            .map { category ->
                val limit = requireNotNull(category.budgetLimit)
                val spent = spentByCategory[category.id] ?: Money.ZERO
                val progress = spent.minorUnits.toFloat() / limit.minorUnits.toFloat()
                val status = when {
                    spent > limit -> BudgetLimitStatus.EXCEEDED
                    progress >= WARNING_THRESHOLD -> BudgetLimitStatus.WARNING
                    else -> BudgetLimitStatus.OK
                }
                BudgetLimitProgress(
                    categoryId = category.id,
                    name = category.name,
                    iconRes = category.iconRes,
                    spent = spent,
                    limit = limit,
                    remaining = limit - spent,
                    percent = (progress * 100f).roundToInt(),
                    progress = progress,
                    status = status,
                )
            }
            .sortedByDescending { it.progress }
    }

    /**
     * Сдвигает период на заданное число шагов. При активном временном фокусе на вкладке «Динамика»
     * игнорируется (стрелки заблокированы в UI). Если новый период в «родном» масштабе вышел за пределы
     * видимого окна графика, минимально подтягивает окно к нему.
     */
    private fun shiftPeriod(direction: Int) {
        val today = todayProvider()
        filterState.update { current ->
            if (current.selectedTab == AnalyticsTab.DYNAMICS && current.dynamics.tempFocusBucketKey != null) {
                return@update current
            }
            val (newStart, newEnd) = AnalyticsPeriodCalculator.shift(
                type = current.periodType,
                currentStart = current.startDate,
                currentEnd = current.endDate,
                direction = direction,
                today = today,
            )
            val nav = current.dynamics
            val nextWindowEndKey = if (AnalyticsDynamicsEngine.isNativeSelectablePeriod(current.periodType, nav.scale)) {
                val activeKey = CategoryChartEngine.bucketKey(newStart, nav.scale)
                val startKey = nav.windowEndKey - nav.scale.visibleCount + 1
                val maxKey = CategoryChartEngine.bucketKey(today, nav.scale)
                when {
                    activeKey < startKey -> activeKey + nav.scale.visibleCount - 1
                    activeKey > nav.windowEndKey -> minOf(activeKey, maxKey)
                    else -> nav.windowEndKey
                }
            } else {
                nav.windowEndKey
            }
            current.copy(
                startDate = newStart,
                endDate = newEnd,
                selectedSegmentId = null,
                dynamics = nav.copy(windowEndKey = nextWindowEndKey),
            )
        }
    }

    companion object {
        /** Идентификатор виртуальной категории для операций без указания категории. */
        const val UNCATEGORIZED_ID = "__uncategorized__"

        /** Порог исчерпания лимита (80%), при котором статус меняется на [BudgetLimitStatus.WARNING]. */
        private const val WARNING_THRESHOLD = 0.8f
    }
}
