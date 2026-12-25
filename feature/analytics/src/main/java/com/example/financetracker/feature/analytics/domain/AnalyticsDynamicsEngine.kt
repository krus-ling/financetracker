package com.example.financetracker.feature.analytics.domain

import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.feature.analytics.presentation.AnalyticsViewModel
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs

/**
 * Режим отображения графика вкладки «Динамика».
 */
enum class DynamicsChartMode {
    /** Парные столбцы доходов и расходов. */
    PAIRED,

    /** Двунаправленные столбцы разницы (`income - expense`) относительно нулевой линии. */
    NET,
}

/**
 * Столбец (бакет) графика динамики денежного потока.
 *
 * @property key Уникальный числовой индекс столбца в масштабе [CategoryChartScale].
 * @property startDate Первый день календарного интервала столбца (включительно).
 * @property endDate Последний день календарного интервала столбца (включительно).
 * @property income Сумма доходов за интервал (без переводов и удалённых операций).
 * @property expense Сумма расходов за интервал (без переводов и удалённых операций).
 * @property isInVisibleWindow Признак попадания столбца в текущее видимое окно просмотра.
 */
data class DynamicsChartBucket(
    val key: Long,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val income: Money,
    val expense: Money,
    val isInVisibleWindow: Boolean,
) {
    /** Чистая разница (`income - expense`) за интервал. */
    val net: Money get() = income - expense
}

/**
 * Данные окна просмотра графика динамики вместе с буферными столбцами для плавного свайпа.
 *
 * @property scale Текущий масштаб оси X.
 * @property mode Активный режим отображения (`PAIRED` или `NET`).
 * @property windowStartKey Индекс первого видимого столбца окна.
 * @property windowEndKey Индекс последнего видимого столбца окна.
 * @property oldestEndKey Минимально возможный правый ключ окна.
 * @property newestEndKey Максимально возможный правый ключ окна.
 * @property buckets Столбцы окна вместе с буфером `±visibleCount` в пределах доступной истории.
 * @property yAxisTop Потолок положительной оси Y для режима [DynamicsChartMode.PAIRED] (кратен 4 рублям).
 * @property yAxisHalfRange Половина симметричной оси Y для режима [DynamicsChartMode.NET] (кратна 2 рублям).
 */
data class DynamicsChartWindow(
    override val scale: CategoryChartScale,
    val mode: DynamicsChartMode,
    val windowStartKey: Long,
    override val windowEndKey: Long,
    override val oldestEndKey: Long,
    override val newestEndKey: Long,
    val buckets: List<DynamicsChartBucket>,
    val yAxisTop: Money,
    val yAxisHalfRange: Money,
) : ChartWindowBounds {
    /** Можно ли скроллить график назад в прошлое. */
    val canPanPrev: Boolean get() = windowEndKey > oldestEndKey

    /** Можно ли скроллить график вперёд к настоящему. */
    val canPanNext: Boolean get() = windowEndKey < newestEndKey
}

/**
 * Пиковый расход за активный интервал блока «Итоги».
 */
sealed interface DynamicsPeakMetric {
    /** День с максимальной суммарной суммой расходов. */
    data class PeakDay(val date: LocalDate, val amount: Money) : DynamicsPeakMetric

    /** Месяц с максимальной суммарной суммой расходов. */
    data class PeakMonth(val yearMonth: YearMonth, val amount: Money) : DynamicsPeakMetric

    /** Самая крупная отдельная расходная операция (для однодневного интервала). */
    data class LargestExpense(val title: String, val amount: Money, val date: LocalDate) : DynamicsPeakMetric
}

/**
 * Сводка блока «Итоги» на вкладке «Динамика».
 *
 * @property scopeStart Начало активного интервала (включительно).
 * @property scopeEnd Конец активного интервала (включительно).
 * @property scopeKind Календарная природа активного интервала.
 * @property income Сумма доходов за интервал.
 * @property expense Сумма расходов за интервал.
 * @property net Чистая разница (`income - expense`).
 * @property savingsPercent Доля сэкономленного от дохода (`0..100`) при профиците и `income > 0`, иначе `null`.
 * @property spentPercent Доля потраченного от дохода (`0..100`) при профиците и `income > 0`; `0` при отсутствии операций или дефиците.
 * @property daysCount Число календарных дней в интервале (`>= 1`).
 * @property averageDailyExpense Средние расходы в день (`expense / daysCount`).
 * @property peakExpense Пиковая расходная метрика или `null`, если расходов не было.
 */
data class DynamicsSummaryInsight(
    val scopeStart: LocalDate,
    val scopeEnd: LocalDate,
    val scopeKind: InsightScopeKind,
    val income: Money,
    val expense: Money,
    val net: Money,
    val savingsPercent: Int?,
    val spentPercent: Int,
    val daysCount: Int,
    val averageDailyExpense: Money,
    val peakExpense: DynamicsPeakMetric?,
)

/**
 * Сравнение активного интервала с предыдущим сопоставимым периодом.
 */
data class DynamicsComparisonInsight(
    val currentStart: LocalDate,
    val currentEnd: LocalDate,
    val prevStart: LocalDate,
    val prevEnd: LocalDate,
    val scopeKind: InsightScopeKind,
    val currentIncome: Money,
    val previousIncome: Money,
    val incomeDiff: Money,
    val incomeDiffPercent: Int?,
    val currentExpense: Money,
    val previousExpense: Money,
    val expenseDiff: Money,
    val expenseDiffPercent: Int?,
    val currentNet: Money,
    val previousNet: Money,
    val netDiff: Money,
)

/**
 * Расходная категория с наибольшим абсолютным изменением относительно прошлого периода.
 */
data class CategoryMover(
    val categoryId: String,
    val name: String?,
    val iconRes: String?,
    val currentAmount: Money,
    val previousAmount: Money,
    val diff: Money,
    val diffPercent: Int?,
)

/**
 * Чистый расчётный движок вкладки «Динамика».
 *
 * Переиспользует календарные утилиты и формулы округления осей из [CategoryChartEngine].
 * Все денежные расчёты выполняются в [Money] (целые копейки `Long`) без `Double`/`Float`.
 */
internal object AnalyticsDynamicsEngine {
    private val SymmetricAxisSteps = longArrayOf(2, 4, 6, 8, 10, 12, 16, 20, 24, 30, 40, 50, 60, 80)

    /** Операция с предварительно вычисленной локальной датой. */
    private data class DatedTx(val transaction: Transaction, val date: LocalDate)

    /**
     * Возвращает «родной» масштаб графика для выбранного типа периода.
     * Для `WEEK`, `MONTH`, `YEAR` совпадает с единицей навигации `AnalyticsPeriodCard`.
     */
    fun nativeScaleFor(
        periodType: AnalyticsPeriodType,
        startDate: LocalDate,
        endDate: LocalDate,
    ): CategoryChartScale = when (periodType) {
        AnalyticsPeriodType.WEEK -> CategoryChartScale.WEEKS
        AnalyticsPeriodType.MONTH -> CategoryChartScale.MONTHS
        AnalyticsPeriodType.YEAR -> CategoryChartScale.YEARS
        AnalyticsPeriodType.CUSTOM -> {
            val days = (endDate.toEpochDay() - startDate.toEpochDay() + 1).coerceAtLeast(1L)
            when {
                days <= 14 -> CategoryChartScale.DAYS
                days <= 60 -> CategoryChartScale.WEEKS
                days <= 730 -> CategoryChartScale.MONTHS
                else -> CategoryChartScale.YEARS
            }
        }
    }

    /**
     * `true`, если тап по столбцу в масштабе [scale] должен напрямую менять базовый период
     * `AnalyticsPeriodCard` без включения временного фокуса.
     */
    fun isNativeSelectablePeriod(
        periodType: AnalyticsPeriodType,
        scale: CategoryChartScale,
    ): Boolean = when (periodType) {
        AnalyticsPeriodType.WEEK -> scale == CategoryChartScale.WEEKS
        AnalyticsPeriodType.MONTH -> scale == CategoryChartScale.MONTHS
        AnalyticsPeriodType.YEAR -> scale == CategoryChartScale.YEARS
        AnalyticsPeriodType.CUSTOM -> false
    }

    /** Возвращает [InsightScopeKind] для заданного масштаба графика. */
    fun scopeKindForScale(scale: CategoryChartScale): InsightScopeKind = when (scale) {
        CategoryChartScale.DAYS -> InsightScopeKind.DAY
        CategoryChartScale.WEEKS -> InsightScopeKind.WEEK
        CategoryChartScale.MONTHS -> InsightScopeKind.MONTH
        CategoryChartScale.YEARS -> InsightScopeKind.YEAR
    }

    /** Возвращает [InsightScopeKind] для базового периода `AnalyticsPeriodCard`. */
    fun scopeKindForPeriod(
        periodType: AnalyticsPeriodType,
        startDate: LocalDate,
        endDate: LocalDate,
    ): InsightScopeKind = when (periodType) {
        AnalyticsPeriodType.WEEK -> InsightScopeKind.WEEK
        AnalyticsPeriodType.MONTH -> InsightScopeKind.MONTH
        AnalyticsPeriodType.YEAR -> InsightScopeKind.YEAR
        AnalyticsPeriodType.CUSTOM -> if (startDate == endDate) InsightScopeKind.DAY else InsightScopeKind.CUSTOM
    }

    /** Возвращает границы предыдущего сопоставимого периода включительно. */
    fun previousPeriodRange(
        startDate: LocalDate,
        endDate: LocalDate,
        scopeKind: InsightScopeKind,
    ): Pair<LocalDate, LocalDate> = when (scopeKind) {
        InsightScopeKind.DAY -> {
            val prev = startDate.minusDays(1)
            prev to prev
        }
        InsightScopeKind.WEEK -> startDate.minusWeeks(1) to startDate.minusDays(1)
        InsightScopeKind.MONTH -> {
            val prevStart = startDate.minusMonths(1).withDayOfMonth(1)
            prevStart to prevStart.withDayOfMonth(prevStart.lengthOfMonth())
        }
        InsightScopeKind.YEAR -> {
            val prevStart = startDate.minusYears(1).withDayOfYear(1)
            prevStart to prevStart.plusYears(1).minusDays(1)
        }
        InsightScopeKind.CUSTOM -> {
            val days = (endDate.toEpochDay() - startDate.toEpochDay() + 1).coerceAtLeast(1L)
            startDate.minusDays(days) to startDate.minusDays(1)
        }
    }

    /**
     * Выбирает половину симметричной оси Y для режима [DynamicsChartMode.NET].
     * Значение всегда положительно и кратно 2 рублям, поэтому деления `+half`, `+half/2`, `0`,
     * `−half/2`, `−half` всегда остаются целыми числами.
     */
    fun niceSymmetricAxisHalf(maxVisibleAbsNet: Money): Money {
        val positiveMax = maxVisibleAbsNet.abs()
        val target = CategoryChartEngine.withAxisHeadroom(positiveMax, extraPercent = 12)
        if (target == 0L) return Money.ofMajor(2_000L)

        val maxMajor = Long.MAX_VALUE / Money.MINOR_FACTOR
        var magnitude = 1L
        while (magnitude <= maxMajor / SymmetricAxisSteps.first()) {
            for (step in SymmetricAxisSteps) {
                if (magnitude > maxMajor / step) break
                val candidate = Money.ofMajor(step * magnitude)
                if (candidate.minorUnits >= target) return candidate
            }
            magnitude *= 10
        }
        return Money.ofMajor(maxMajor - maxMajor % 2)
    }

    /**
     * Строит окно столбцов динамики с буфером `±visibleCount` для плавного drag-скролла.
     */
    fun buildWindow(
        transactions: List<Transaction>,
        scale: CategoryChartScale,
        mode: DynamicsChartMode,
        requestedEndKey: Long,
        earliestDate: LocalDate,
        maxDate: LocalDate,
        zoneId: ZoneId,
    ): DynamicsChartWindow {
        val endBounds = CategoryChartEngine.windowEndBounds(scale, earliestDate, maxDate)
        val windowEndKey = requestedEndKey.coerceIn(endBounds)
        val windowStartKey = windowEndKey - scale.visibleCount + 1
        val visibleKeys = windowStartKey..windowEndKey
        val firstBufferedKey = minOf(
            windowStartKey,
            maxOf(CategoryChartEngine.bucketKey(earliestDate, scale), windowStartKey - scale.visibleCount),
        )
        val lastBufferedKey = minOf(endBounds.last, windowEndKey + scale.visibleCount)
        val bufferedDates = CategoryChartEngine.bucketStart(firstBufferedKey, scale)..
            CategoryChartEngine.bucketEnd(lastBufferedKey, scale, maxDate)

        val incomeByKey = HashMap<Long, Long>()
        val expenseByKey = HashMap<Long, Long>()
        for (entry in cashFlowTransactions(transactions, zoneId)) {
            if (entry.date !in bufferedDates) continue
            val key = CategoryChartEngine.bucketKey(entry.date, scale)
            val amount = entry.transaction.amount.minorUnits
            when (entry.transaction.type) {
                TransactionType.INCOME -> incomeByKey[key] = (incomeByKey[key] ?: 0L) + amount
                TransactionType.EXPENSE -> expenseByKey[key] = (expenseByKey[key] ?: 0L) + amount
                TransactionType.TRANSFER -> Unit
            }
        }

        val buckets = (firstBufferedKey..lastBufferedKey).map { key ->
            DynamicsChartBucket(
                key = key,
                startDate = CategoryChartEngine.bucketStart(key, scale),
                endDate = CategoryChartEngine.bucketEnd(key, scale, maxDate),
                income = Money(incomeByKey[key] ?: 0L),
                expense = Money(expenseByKey[key] ?: 0L),
                isInVisibleWindow = key in visibleKeys,
            )
        }

        val visible = buckets.filter { it.isInVisibleWindow }
        val maxPaired = visible.maxOfOrNull { maxOf(it.income, it.expense) } ?: Money.ZERO
        val maxAbsNet = visible.maxOfOrNull { it.net.abs() } ?: Money.ZERO

        return DynamicsChartWindow(
            scale = scale,
            mode = mode,
            windowStartKey = windowStartKey,
            windowEndKey = windowEndKey,
            oldestEndKey = endBounds.first,
            newestEndKey = endBounds.last,
            buckets = buckets,
            yAxisTop = CategoryChartEngine.niceAxisTop(
                maxVisible = maxPaired,
                monthlyLimit = null,
                showLimitLine = false,
                isIncome = false,
            ),
            yAxisHalfRange = niceSymmetricAxisHalf(maxAbsNet),
        )
    }

    /**
     * Формирует сводку «Итоги» за активный интервал `[scopeStart, scopeEnd]`.
     */
    fun buildSummary(
        transactions: List<Transaction>,
        scopeStart: LocalDate,
        scopeEnd: LocalDate,
        scopeKind: InsightScopeKind,
        zoneId: ZoneId,
    ): DynamicsSummaryInsight {
        val safeEnd = maxOf(scopeStart, scopeEnd)
        val range = scopeStart..safeEnd
        val active = cashFlowTransactions(transactions, zoneId).filter { it.date in range }.toList()
        val income = active.filter { it.transaction.type == TransactionType.INCOME }
            .sumOfMoney { it.transaction.amount }
        val expenses = active.filter { it.transaction.type == TransactionType.EXPENSE }
        val expense = expenses.sumOfMoney { it.transaction.amount }
        val net = income - expense

        val (savingsPercent, spentPercent) = when {
            income.isZero && expense.isZero -> null to 0
            net.isNegative -> null to 0
            income.isZero -> 0 to 0
            else -> {
                val saved = net.minorUnits.toBigDecimal()
                    .movePointRight(2)
                    .divide(income.minorUnits.toBigDecimal(), 0, RoundingMode.HALF_UP)
                    .toInt()
                    .coerceIn(0, 100)
                saved to (100 - saved).coerceIn(0, 100)
            }
        }

        val daysCount = (safeEnd.toEpochDay() - scopeStart.toEpochDay() + 1).coerceAtLeast(1L).toInt()
        val avgDailyExpense = Money(expense.minorUnits / daysCount)
        val peak = resolvePeakExpense(expenses, scopeKind)

        return DynamicsSummaryInsight(
            scopeStart = scopeStart,
            scopeEnd = safeEnd,
            scopeKind = scopeKind,
            income = income,
            expense = expense,
            net = net,
            savingsPercent = savingsPercent,
            spentPercent = spentPercent,
            daysCount = daysCount,
            averageDailyExpense = avgDailyExpense,
            peakExpense = peak,
        )
    }

    /**
     * Формирует сравнение активного интервала с предыдущим сопоставимым периодом.
     */
    fun buildComparison(
        transactions: List<Transaction>,
        scopeStart: LocalDate,
        scopeEnd: LocalDate,
        scopeKind: InsightScopeKind,
        zoneId: ZoneId,
    ): DynamicsComparisonInsight {
        val safeEnd = maxOf(scopeStart, scopeEnd)
        val (prevStart, prevEnd) = previousPeriodRange(scopeStart, safeEnd, scopeKind)
        val currentRange = scopeStart..safeEnd
        val prevRange = prevStart..prevEnd

        var curIncome = 0L
        var curExpense = 0L
        var prevIncome = 0L
        var prevExpense = 0L

        for (entry in cashFlowTransactions(transactions, zoneId)) {
            val amount = entry.transaction.amount.minorUnits
            when (entry.date) {
                in currentRange -> when (entry.transaction.type) {
                    TransactionType.INCOME -> curIncome += amount
                    TransactionType.EXPENSE -> curExpense += amount
                    TransactionType.TRANSFER -> Unit
                }
                in prevRange -> when (entry.transaction.type) {
                    TransactionType.INCOME -> prevIncome += amount
                    TransactionType.EXPENSE -> prevExpense += amount
                    TransactionType.TRANSFER -> Unit
                }
            }
        }

        val currentIncome = Money(curIncome)
        val previousIncome = Money(prevIncome)
        val incomeDiff = currentIncome - previousIncome
        val currentExpense = Money(curExpense)
        val previousExpense = Money(prevExpense)
        val expenseDiff = currentExpense - previousExpense
        val currentNet = currentIncome - currentExpense
        val previousNet = previousIncome - previousExpense

        return DynamicsComparisonInsight(
            currentStart = scopeStart,
            currentEnd = safeEnd,
            prevStart = prevStart,
            prevEnd = prevEnd,
            scopeKind = scopeKind,
            currentIncome = currentIncome,
            previousIncome = previousIncome,
            incomeDiff = incomeDiff,
            incomeDiffPercent = if (previousIncome.isZero) null else {
                CategoryChartEngine.relativeChangePercent(incomeDiff, previousIncome)
            },
            currentExpense = currentExpense,
            previousExpense = previousExpense,
            expenseDiff = expenseDiff,
            expenseDiffPercent = if (previousExpense.isZero) null else {
                CategoryChartEngine.relativeChangePercent(expenseDiff, previousExpense)
            },
            currentNet = currentNet,
            previousNet = previousNet,
            netDiff = currentNet - previousNet,
        )
    }

    /**
     * Выбирает топ расходных категорий с наибольшим абсолютным изменением относительно прошлого периода.
     */
    fun buildTopMovers(
        transactions: List<Transaction>,
        categoriesById: Map<String, Category>,
        currentRange: ClosedRange<LocalDate>,
        prevRange: ClosedRange<LocalDate>,
        zoneId: ZoneId,
        limit: Int = 4,
    ): List<CategoryMover> {
        val currentByCategory = HashMap<String, Long>()
        val previousByCategory = HashMap<String, Long>()

        for (entry in cashFlowTransactions(transactions, zoneId)) {
            if (entry.transaction.type != TransactionType.EXPENSE) continue
            val catId = entry.transaction.categoryId.ifBlank { AnalyticsViewModel.UNCATEGORIZED_ID }
            val amount = entry.transaction.amount.minorUnits
            if (entry.date in currentRange) {
                currentByCategory[catId] = (currentByCategory[catId] ?: 0L) + amount
            } else if (entry.date in prevRange) {
                previousByCategory[catId] = (previousByCategory[catId] ?: 0L) + amount
            }
        }

        val allIds = currentByCategory.keys + previousByCategory.keys
        return allIds.asSequence()
            .mapNotNull { catId ->
                val cur = Money(currentByCategory[catId] ?: 0L)
                val prev = Money(previousByCategory[catId] ?: 0L)
                val diff = cur - prev
                if (diff.isZero) return@mapNotNull null

                val category = categoriesById[catId]
                CategoryMover(
                    categoryId = catId,
                    name = category?.name,
                    iconRes = category?.iconRes,
                    currentAmount = cur,
                    previousAmount = prev,
                    diff = diff,
                    diffPercent = if (prev.isZero) null else {
                        CategoryChartEngine.relativeChangePercent(diff, prev)
                    },
                )
            }
            .sortedWith(
                compareByDescending<CategoryMover> { abs(it.diff.minorUnits) }
                    .thenByDescending { it.currentAmount.minorUnits },
            )
            .take(limit)
            .toList()
    }

    /** Возвращает дату самой ранней не удалённой доходной/расходной операции или `null`. */
    fun earliestCashFlowDate(transactions: List<Transaction>, zoneId: ZoneId): LocalDate? =
        cashFlowTransactions(transactions, zoneId).minOfOrNull { it.date }

    private fun cashFlowTransactions(
        transactions: List<Transaction>,
        zoneId: ZoneId,
    ): Sequence<DatedTx> = transactions.asSequence()
        .filter { !it.isDeleted && it.type != TransactionType.TRANSFER }
        .map { DatedTx(it, Instant.ofEpochMilli(it.dateTime).atZone(zoneId).toLocalDate()) }

    private fun resolvePeakExpense(
        expenses: List<DatedTx>,
        scopeKind: InsightScopeKind,
    ): DynamicsPeakMetric? {
        if (expenses.isEmpty()) return null
        return when (scopeKind) {
            InsightScopeKind.YEAR -> expenses
                .groupingBy { YearMonth.from(it.date) }
                .fold(Money.ZERO) { sum, entry -> sum + entry.transaction.amount }
                .maxByOrNull { it.value }
                ?.let { DynamicsPeakMetric.PeakMonth(it.key, it.value) }

            InsightScopeKind.DAY -> expenses
                .maxByOrNull { it.transaction.amount }
                ?.let { entry ->
                    DynamicsPeakMetric.LargestExpense(
                        title = entry.transaction.note.orEmpty().trim(),
                        amount = entry.transaction.amount,
                        date = entry.date,
                    )
                }

            InsightScopeKind.WEEK, InsightScopeKind.MONTH, InsightScopeKind.CUSTOM -> expenses
                .groupingBy { it.date }
                .fold(Money.ZERO) { sum, entry -> sum + entry.transaction.amount }
                .maxByOrNull { it.value }
                ?.let { DynamicsPeakMetric.PeakDay(it.key, it.value) }
        }
    }
}
