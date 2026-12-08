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
import com.example.financetracker.feature.analytics.domain.AnalyticsPeriodCalculator
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsTab
import com.example.financetracker.feature.analytics.presentation.model.BalanceTone
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * ViewModel экрана аналитики.
 *
 * Реактивно объединяет выбранный пользователем период/вкладку ([filterState]),
 * поток операций за текущий диапазон ([TransactionRepository.observeTransactionsInRange])
 * и список категорий ([CategoryRepository.getAllCategories]), вычисляя сводку доходов/расходов,
 * разбивку по категориям и прогресс месячных лимитов бюджета.
 *
 * Все вычисления выполняются на [defaultDispatcher] без привязки к Android `Context` —
 * форматирование строк, плюралы и скрытие сумм происходят на уровне UI.
 *
 * @param transactionRepository Источник операций за выбранный период.
 * @param categoryRepository Источник категорий и их месячных лимитов.
 * @param defaultDispatcher Диспетчер для фоновой агрегации данных.
 * @param todayProvider Поставщик текущей даты (подменяется в unit-тестах).
 * @param zoneId Часовой пояс для перевода [LocalDate] в миллисекунды полуинтервала `[start, end)`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    defaultDispatcher: CoroutineDispatcher,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    /**
     * Внутреннее состояние фильтров навигации и отображения.
     *
     * @property periodType Выбранный тип периода (Неделя, Месяц, Год, Произвольный).
     * @property startDate Начальная дата отображаемого интервала (включительно).
     * @property endDate Конечная дата отображаемого интервала (включительно).
     * @property selectedTab Активная вкладка аналитики (`Расходы`, `Доходы` или `Динамика`).
     * @property selectedSegmentId Идентификатор выбранной категории на кольцевой диаграмме (`null`, если ни одна не выделена).
     */
    private data class FilterState(
        val periodType: AnalyticsPeriodType = AnalyticsPeriodType.MONTH,
        val startDate: LocalDate,
        val endDate: LocalDate,
        val selectedTab: AnalyticsTab = AnalyticsTab.EXPENSE,
        val selectedSegmentId: String? = null,
    )

    /** Начальный диапазон дат (текущий месяц) для инициализации состояния при старте [AnalyticsViewModel]. */
    private val initialRange = AnalyticsPeriodCalculator.rangeFor(
        type = AnalyticsPeriodType.MONTH,
        anchorDate = todayProvider(),
        zoneId = zoneId,
    )

    /** Реактивный поток внутренних фильтров пользователя (период, даты, выбранная вкладка, выделенный сектор). */
    private val filterState = MutableStateFlow(
        FilterState(
            startDate = initialRange.startDate,
            endDate = initialRange.endDate
        )
    )

    /** Начальное UI-состояние для моментальной отрисовки экрана до выполнения первой подписки. */
    private val initialUiState = AnalyticsUiState(
        periodStartDate = initialRange.startDate,
        periodEndDate = initialRange.endDate,
    )

    /**
     * Реактивный поток операций за текущий выбранный диапазон.
     * `distinctUntilChanged()` по границам в мс не даёт перезапускать SQL-запрос
     * при переключении вкладок или выборе сектора диаграммы.
     */
    private val transactionsFlow = filterState
        .map { filter ->
            val startMillis = filter.startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val endMillis = filter.endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            startMillis to endMillis
        }
        .distinctUntilChanged()
        .flatMapLatest { (startMillis, endMillis) ->
            transactionRepository.observeTransactionsInRange(startMillis, endMillis)
        }

    /** Основной реактивный поток состояния экрана для подписки через `collectAsStateWithLifecycle()`. */
    val uiState: StateFlow<AnalyticsUiState> = combine(
        filterState,
        transactionsFlow,
        categoryRepository.getAllCategories(),
        ::buildUiState
    )
        .flowOn(defaultDispatcher)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            initialUiState
        )

    /**
     * Переключает тип периода (Неделя, Месяц, Год, Произвольный).
     *
     * Для стандартных типов пересчитывает интервал относительно текущей даты.
     * Для [AnalyticsPeriodType.CUSTOM] сохраняет текущий интервал, чтобы затем
     * пользователь мог уточнить его через календарь. Всегда сбрасывает выбранный сектор.
     */
    fun selectPeriodType(type: AnalyticsPeriodType) {
        filterState.update { current ->
            if (type == AnalyticsPeriodType.CUSTOM) {
                current.copy(
                    periodType = AnalyticsPeriodType.CUSTOM,
                    selectedSegmentId = null,
                )
            } else {
                val range = AnalyticsPeriodCalculator.rangeFor(
                    type = type,
                    anchorDate = todayProvider(),
                    zoneId = zoneId,
                )
                current.copy(
                    periodType = type,
                    startDate = range.startDate,
                    endDate = range.endDate,
                    selectedSegmentId = null,
                )
            }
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
        val range = AnalyticsPeriodCalculator.rangeFor(
            type = AnalyticsPeriodType.CUSTOM,
            anchorDate = todayProvider(),
            customStart = startDate,
            customEnd = endDate,
            zoneId = zoneId,
        )
        filterState.update { current ->
            current.copy(
                periodType = AnalyticsPeriodType.CUSTOM,
                startDate = range.startDate,
                endDate = range.endDate,
                selectedSegmentId = null,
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

    /**
     * Формирует итоговый [AnalyticsUiState] на основе текущих фильтров, списка транзакций и категорий.
     *
     * Вычисляет общие суммы доходов/расходов, баланс и его визуальный тон, собирает категории
     * для активной вкладки и подготавливает прогресс месячных лимитов (если применимо).
     *
     * @param filter Текущее состояние фильтров периода и вкладок.
     * @param transactions Список операций за выбранный интервал дат.
     * @param categories Список всех существующих категорий приложения.
     * @return Заполненное состояние [AnalyticsUiState] для отображения в UI.
     */
    private fun buildUiState(
        filter: FilterState,
        transactions: List<Transaction>,
        categories: List<Category>,
    ): AnalyticsUiState {
        val incomeTotal = transactions
            .filter { it.type == TransactionType.INCOME }
            .sumOfMoney { it.amount }
        val expenseTotal = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOfMoney { it.amount }
        val balanceTotal = incomeTotal - expenseTotal
        val balanceTone = when {
            balanceTotal.isPositive -> BalanceTone.POSITIVE
            balanceTotal.isNegative -> BalanceTone.NEGATIVE
            else -> BalanceTone.NEUTRAL
        }

        val categoriesById = categories.associateBy { it.id }
        val (activeTabTotal, slices) = buildCategorySlices(filter.selectedTab, transactions, categoriesById)
        val validSelectedSegment = filter.selectedSegmentId
            ?.takeIf { id -> slices.any { it.categoryId == id } }

        val showLimits = filter.selectedTab == AnalyticsTab.EXPENSE &&
                filter.periodType == AnalyticsPeriodType.MONTH
        val limits = if (showLimits) buildBudgetLimits(transactions, categories) else emptyList()

        return AnalyticsUiState(
            periodType = filter.periodType,
            periodStartDate = filter.startDate,
            periodEndDate = filter.endDate,
            canNavigateForward = AnalyticsPeriodCalculator.canNavigateForward(filter.endDate, todayProvider()),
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
            isLoading = false,
        )

    }

    /**
     * Группирует операции по категориям для активной вкладки и рассчитывает их доли.
     *
     * @param tab Активная вкладка (`EXPENSE` или `INCOME`; для `DYNAMICS` возвращает пустой список).
     * @param transactions Список операций за период.
     * @param categoriesById Карта категорий по их `id` для быстрого получения имён и иконок.
     * @return Пара из общей суммы по вкладке и отсортированного по убыванию списка [CategoryAnalyticsSlice].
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
                    fraction = fraction
                )
            }
            .sortedByDescending { it.amount.minorUnits }

        return total to slices
    }

    /**
     * Рассчитывает прогресс исполнения месячных лимитов бюджета по расходным категориям.
     *
     * Учитывает только расходные категории с установленным положительным [Category.budgetLimit].
     *
     * @param transactions Список операций за выбранный месяц.
     * @param categories Список всех категорий.
     * @return Список [BudgetLimitProgress], отсортированный по убыванию процента выполнения лимита.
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
            .filter { it.type == CategoryType.EXPENSE && it.budgetLimit != null && it.budgetLimit!!.isPositive }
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
     * Вспомогательный метод для сдвига периода на заданное число шагов.
     *
     * @param direction Направление сдвига (-1 для перехода в прошлое, +1 для перехода в будущее).
     */
    private fun shiftPeriod(direction: Int) {
        filterState.update { current ->
            val (newStart, newEnd) = AnalyticsPeriodCalculator.shift(
                type = current.periodType,
                currentStart = current.startDate,
                currentEnd = current.endDate,
                direction = direction,
                today = todayProvider(),
            )
            current.copy(
                startDate = newStart,
                endDate = newEnd,
                selectedSegmentId = null,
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