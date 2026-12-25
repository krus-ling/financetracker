package com.example.financetracker.feature.analytics.domain

import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Масштаб горизонтальной оси гистограммы динамики категории.
 *
 * @property visibleCount Количество столбцов, одновременно видимых в окне просмотра.
 */
enum class CategoryChartScale(val visibleCount: Int) {
    /** Подневный масштаб (7 столбцов). */
    DAYS(7),

    /** Понедельный масштаб (6 столбцов). */
    WEEKS(6),

    /** Помесячный масштаб (6 столбцов). */
    MONTHS(6),

    /** Погодовой масштаб (5 столбцов). */
    YEARS(5),
}

/**
 * Тип временного интервала активного инсайта категории.
 */
enum class InsightScopeKind {
    /** Инсайт за 1 день. */
    DAY,

    /** Инсайт за 1 неделю. */
    WEEK,

    /** Инсайт за 1 месяц. */
    MONTH,

    /** Инсайт за 1 год. */
    YEAR,

    /** Инсайт за произвольный диапазон дат. */
    CUSTOM
}

/**
 * Столбец (бакет) гистограммы.
 *
 * @property key Уникальный числовой индекс столбца в выбранном масштабе [CategoryChartScale].
 * @property startDate Начальная дата календарного интервала столбца.
 * @property endDate Конечная дата календарного интервала столбца.
 * @property amount Сумма трат или доходов в этом интервале.
 * @property isOverLimit Признак превышения месячного лимита (активен только в масштабе [CategoryChartScale.MONTHS] для расходов с лимитом).
 * @property isInVisibleWindow Признак попадания столбца в активное видимое окно просмотра.
 */
data class ChartBucket(
    val key: Long,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val amount: Money,
    val isOverLimit: Boolean,
    val isInVisibleWindow: Boolean
)

/**
 * Данные текущего окна просмотра гистограммы.
 *
 * @property scale Текущий масштаб оси X.
 * @property windowStartKey Индекс первого видимого столбца окна.
 * @property windowEndKey Индекс последнего видимого столбца окна.
 * @property oldestEndKey Минимально возможный правый ключ окна (самая старая историческая граница).
 * @property newestEndKey Максимально возможный правый ключ окна (текущая дата / наиболее свежая граница).
 * @property buckets Полный список столбцов гистограммы с буфером `±visibleCount` для плавного drag-скролла.
 * @property yAxisTop Потолок вертикальной оси Y (всегда делится на 4 для 5 ровных сетчатых линий).
 * @property showLimitLine Флаг отображения горизонтальной линии месячного лимита бюджета.
 */
/** Общие границы видимого и исторического окна для жестов прокрутки и масштабирования графиков. */
interface ChartWindowBounds {
    val scale: CategoryChartScale
    val windowEndKey: Long
    val oldestEndKey: Long
    val newestEndKey: Long
}

data class ChartWindowData(
    override val scale: CategoryChartScale,
    val windowStartKey: Long,
    override val windowEndKey: Long,
    override val oldestEndKey: Long,
    override val newestEndKey: Long,
    val buckets: List<ChartBucket>,
    val yAxisTop: Money,
    val showLimitLine: Boolean
) : ChartWindowBounds {
    /** Можно ли скроллить график назад в прошлое. */
    val canPanPrev: Boolean get() = windowEndKey > oldestEndKey

    /** Можно ли скроллить график вперёд к настоящему. */
    val canPanNext: Boolean get() = windowEndKey < newestEndKey
}

/**
 * Якорь для возврата исходного масштаба и позиции окна при обратном жесте масштабирования (pinch-out).
 *
 * @property fromScale Исходный масштаб гистограммы до зума.
 * @property toScale Целевой масштаб гистограммы при зуме.
 * @property fromEndKey Правый ключ окна до зума.
 * @property fromFocusKey Ключ выделенного столбца до зума (если был выделен).
 */
data class ZoomReturnAnchor(
    val fromScale: CategoryChartScale,
    val toScale: CategoryChartScale,
    val fromEndKey: Long,
    val fromFocusKey: Long?,
)

/**
 * Результат масштабирования гистограммы.
 *
 * @property scale Новый масштаб оси X.
 * @property endKey Новый правый ключ окна просмотра.
 * @property focusKey Новый ключ выделенного столбца.
 * @property returnAnchor Данные якоря для возможности точного возврата назад.
 */
data class ZoomResult(
    val scale: CategoryChartScale,
    val endKey: Long,
    val focusKey: Long?,
    val returnAnchor: ZoomReturnAnchor?,
)

/**
 * Описание интервала времени, по которому сформирован блок аналитических инсайтов.
 *
 * @property startDate Начальная дата интервала.
 * @property endDate Конечная дата интервала.
 * @property kind Календарная природа интервала.
 * @property isFromChartFocus `true`, если интервал соответствует выделенному столбцу на гистограмме.
 */
data class ActiveInsightScope(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val kind: InsightScopeKind,
    val isFromChartFocus: Boolean,
)

/**
 * Средняя метрика активности категории за интервал.
 */
sealed interface InsightAverageMetric {
    /** Средний чек за 1 операцию. */
    data class AverageCheck(val amount: Money, val txCount: Int) : InsightAverageMetric

    /** Среднедневные траты. */
    data class Daily(val amount: Money, val daysCount: Int) : InsightAverageMetric

    /** Среднемесячные траты. */
    data class Monthly(val amount: Money, val monthsCount: Int) : InsightAverageMetric
}

/**
 * Пиковая метрика активности категории за интервал.
 */
sealed interface InsightPeakMetric {
    /**
     * Самая крупная отдельная операция за интервал.
     *
     * @property title Заметка операции или пустая строка.
     * @property amount Сумма операции.
     * @property date Локальная дата операции для перехода к столбцу графика.
     */
    data class LargestTransaction(val title: String, val amount: Money, val date: LocalDate) : InsightPeakMetric

    /** День с максимальной суммой списаний/поступлений. */
    data class PeakDay(val date: LocalDate, val amount: Money) : InsightPeakMetric

    /** Месяц с максимальной суммой списаний/поступлений. */
    data class PeakMonth(val yearMonth: YearMonth, val amount: Money) : InsightPeakMetric
}

/**
 * Нижний инсайт активности (прогноз бюджета или сравнение с предыдущим периодом).
 */
sealed interface CategoryBottomInsight {
    /**
     * Прогноз выполнения месячного бюджета при текущем темпе трат.
     *
     * @property limit Установленный месячный лимит.
     * @property spent Текущие траты за неполный месяц.
     * @property remaining Доступный остаток средств.
     * @property remainingDays Количество оставшихся дней до конца календарного месяца.
     * @property currentDailyPace Текущая среднедневная скорость списаний.
     * @property projectedTotal Прогнозируемый итоговый расход к концу месяца.
     * @property safeDailyAllowance Безопасный дневной лимит трат на оставшиеся дни.
     * @property isProjectedOverLimit Превышает ли прогноз месячный лимит.
     */
    data class PaceForecast(
        val limit: Money,
        val spent: Money,
        val remaining: Money,
        val remainingDays: Int,
        val currentDailyPace: Money,
        val projectedTotal: Money,
        val safeDailyAllowance: Money,
        val isProjectedOverLimit: Boolean,
    ) : CategoryBottomInsight

    /**
     * Сравнение суммы трат/доходов с аналогичным предыдущим интервалом.
     *
     * @property prevStartDate Начало предыдущего сопоставимого интервала.
     * @property prevEndDate Конец предыдущего сопоставимого интервала.
     * @property currentTotal Итоговая сумма за текущий интервал.
     * @property previousTotal Итоговая сумма за предыдущий интервал.
     * @property diff Разница сумм (`currentTotal - previousTotal`) со знаком.
     * @property diffPercent Изменение в процентах или `null`, если предыдущая сумма равна нулю.
     * @property isPositiveOutcome Благоприятный ли результат (`true` при снижении расходов или росте доходов).
     */
    data class PeriodComparison(
        val prevStartDate: LocalDate,
        val prevEndDate: LocalDate,
        val currentTotal: Money,
        val previousTotal: Money,
        val diff: Money,
        val diffPercent: Int?,
        val isPositiveOutcome: Boolean?,
    ) : CategoryBottomInsight
}

/**
 * Итоговая сводка аналитических инсайтов по категории.
 *
 * @property scope Активный временной интервал.
 * @property total Итоговая сумма за интервал.
 * @property transactionCount Количество проведенных операций.
 * @property daysCount Число календарных дней в интервале.
 * @property averageMetric Рассчитанная средняя метрика.
 * @property peakMetric Рассчитанный пиковый показатель (или `null`, если нет транзакций).
 * @property bottomInsight Прогноз лимита либо сравнение с предыдущим периодом.
 */
data class CategoryInsightSummary(
    val scope: ActiveInsightScope,
    val total: Money,
    val transactionCount: Int,
    val daysCount: Int,
    val averageMetric: InsightAverageMetric,
    val peakMetric: InsightPeakMetric?,
    val bottomInsight: CategoryBottomInsight,
)

/** Вычисляет календарные интервалы столбцов и границы навигации по графику категории. */
internal object CategoryChartEngine {
    private val EpochMondayDay = LocalDate.of(1970, 1, 5).toEpochDay()
    private val AxisSteps = longArrayOf(4, 8, 12, 16, 20, 24, 32, 40, 48, 60, 80)

    /** Возвращает ключ интервала, содержащего [date], в масштабе [scale]. Неделя начинается в понедельник. */
    fun bucketKey(date: LocalDate, scale: CategoryChartScale): Long = when (scale) {
        CategoryChartScale.DAYS -> date.toEpochDay()
        CategoryChartScale.WEEKS -> Math.floorDiv(date.toEpochDay() - EpochMondayDay, 7L)
        CategoryChartScale.MONTHS -> date.year * 12L + (date.monthValue - 1)
        CategoryChartScale.YEARS -> date.year.toLong()
    }

    /** Возвращает первый календарный день интервала с ключом [key] в масштабе [scale]. */
    fun bucketStart(key: Long, scale: CategoryChartScale): LocalDate = when (scale) {
        CategoryChartScale.DAYS -> LocalDate.ofEpochDay(key)
        CategoryChartScale.WEEKS -> LocalDate.ofEpochDay(EpochMondayDay + key * 7L)
        CategoryChartScale.MONTHS -> {
            val year = Math.floorDiv(key, 12L).toInt()
            val month = Math.floorMod(key, 12L).toInt() + 1
            LocalDate.of(year, month, 1)
        }
        CategoryChartScale.YEARS -> LocalDate.of(key.toInt(), 1, 1)
    }

    /**
     * Возвращает последний день интервала включительно, ограниченный датой [maxDate].
     * Ключ [key] должен обозначать интервал, начавшийся к [maxDate].
     */
    fun bucketEnd(key: Long, scale: CategoryChartScale, maxDate: LocalDate): LocalDate =
        minOf(maxDate, bucketStart(key + 1, scale).minusDays(1))

    /**
     * Ограничивает правый ключ окна интервалом от [earliestDate] до [periodEnd].
     * Если история короче окна, единственный допустимый правый ключ соответствует [periodEnd].
     */
    fun clampWindowEndKey(
        requestedEndKey: Long,
        scale: CategoryChartScale,
        earliestDate: LocalDate,
        periodEnd: LocalDate,
    ): Long = requestedEndKey.coerceIn(windowEndBounds(scale, earliestDate, periodEnd))

    /** Выбирает начальное разрешение графика для включительного диапазона дат. */
    fun defaultScaleForPeriod(
        type: AnalyticsPeriodType,
        startDate: LocalDate,
        endDate: LocalDate,
    ): CategoryChartScale = when (type) {
        AnalyticsPeriodType.WEEK -> CategoryChartScale.DAYS
        AnalyticsPeriodType.MONTH, AnalyticsPeriodType.YEAR -> CategoryChartScale.MONTHS
        AnalyticsPeriodType.CUSTOM -> {
            val days = endDate.toEpochDay() - startDate.toEpochDay() + 1
            when {
                days <= 14 -> CategoryChartScale.DAYS
                days <= 60 -> CategoryChartScale.WEEKS
                days <= 730 -> CategoryChartScale.MONTHS
                else -> CategoryChartScale.YEARS
            }
        }
    }

    /**
     * Выбирает верх оси Y с запасом над видимым максимумом и линией лимита.
     * Верх кратен четырём рублям, поэтому каждое из четырёх делений имеет целую подпись.
     */
    fun niceAxisTop(
        maxVisible: Money,
        monthlyLimit: Money?,
        showLimitLine: Boolean,
        isIncome: Boolean,
    ): Money {
        val target = maxOf(
            withAxisHeadroom(maxVisible, extraPercent = 4),
            if (showLimitLine && monthlyLimit != null) {
                withAxisHeadroom(monthlyLimit, extraPercent = 12)
            } else {
                0L
            },
        )
        if (target == 0L) return Money.ofMajor(if (isIncome) 160_000L else 2_000L)

        val maxMajor = Long.MAX_VALUE / Money.MINOR_FACTOR
        var magnitude = 1L
        while (magnitude <= maxMajor / AxisSteps.first()) {
            for (step in AxisSteps) {
                if (magnitude > maxMajor / step) break
                val candidate = Money.ofMajor(step * magnitude)
                if (candidate.minorUnits >= target) return candidate
            }
            magnitude *= 10
        }

        // Для предельной суммы сохраняем целые подписи, когда следующий шаг выходит за Long.
        return Money.ofMajor(maxMajor - maxMajor % 4)
    }

    /**
     * Собирает полное видимое окно, заполняя интервалы до начала истории нулевыми столбцами.
     * По обе стороны добавляет до одного окна буферных столбцов в пределах истории.
     * Для оси Y учитываются видимые суммы. Линия лимита участвует в масштабе месячных расходов.
     *
     * @param categoryTransactions Операции категории за доступную историю.
     * @param scale Календарный масштаб столбцов.
     * @param requestedEndKey Запрошенная правая граница окна.
     * @param earliestDate Первая доступная дата истории.
     * @param periodEnd Правая граница графика включительно.
     * @param zoneId Часовой пояс дат операций.
     * @param isIncome Признак категории доходов.
     * @param limit Месячный лимит расходов.
     */
    fun buildChartWindow(
        categoryTransactions: List<Transaction>,
        scale: CategoryChartScale,
        requestedEndKey: Long,
        earliestDate: LocalDate,
        periodEnd: LocalDate,
        zoneId: ZoneId,
        isIncome: Boolean,
        limit: Money? = null,
    ): ChartWindowData {
        val endBounds = windowEndBounds(scale, earliestDate, periodEnd)
        val windowEndKey = requestedEndKey.coerceIn(endBounds)
        val windowStartKey = windowEndKey - scale.visibleCount + 1
        val visibleKeys = windowStartKey..windowEndKey
        val firstBufferedKey = minOf(
            windowStartKey,
            maxOf(bucketKey(earliestDate, scale), windowStartKey - scale.visibleCount),
        )
        val lastBufferedKey = minOf(endBounds.last, windowEndKey + scale.visibleCount)
        val bufferedDates = bucketStart(firstBufferedKey, scale)..bucketEnd(lastBufferedKey, scale, periodEnd)
        val amounts = datedTransactions(categoryTransactions, zoneId, isIncome)
            .filter { it.date in bufferedDates }
            .groupingBy { bucketKey(it.date, scale) }
            .fold(Money.ZERO) { amount, entry -> amount + entry.transaction.amount }
        val visibleLimit = limit?.takeIf { scale == CategoryChartScale.MONTHS && !isIncome && it.isPositive }
        val buckets = (firstBufferedKey..lastBufferedKey).map { key ->
            val amount = amounts[key] ?: Money.ZERO
            ChartBucket(
                key = key,
                startDate = bucketStart(key, scale),
                endDate = bucketEnd(key, scale, periodEnd),
                amount = amount,
                isOverLimit = visibleLimit != null && amount > visibleLimit,
                isInVisibleWindow = key in visibleKeys,
            )
        }
        val maxVisible = buckets.asSequence()
            .filter { it.isInVisibleWindow }
            .maxOfOrNull { it.amount }
            ?: Money.ZERO

        return ChartWindowData(
            scale = scale,
            windowStartKey = windowStartKey,
            windowEndKey = windowEndKey,
            oldestEndKey = endBounds.first,
            newestEndKey = endBounds.last,
            buckets = buckets,
            yAxisTop = niceAxisTop(maxVisible, visibleLimit, visibleLimit != null, isIncome),
            showLimitLine = visibleLimit != null,
        )
    }

    /**
     * Переносит календарную дату из фокуса или центра щипка в ту же часть нового окна.
     * Обратный щипок с [previousAnchor] восстанавливает исходное окно и фокус.
     *
     * @param currentScale Исходный масштаб.
     * @param targetScale Целевой масштаб.
     * @param currentEndKey Правая граница исходного окна.
     * @param earliestDate Первая доступная дата истории.
     * @param periodEnd Правая граница графика включительно.
     * @param focusedBucketKey Ключ выбранного столбца исходного окна.
     * @param anchorFraction Горизонтальная доля центра щипка от 0 до 1.
     * @param previousAnchor Сохранённое положение перед предыдущим щипком.
     */
    fun zoomAnchored(
        currentScale: CategoryChartScale,
        targetScale: CategoryChartScale,
        currentEndKey: Long,
        earliestDate: LocalDate,
        periodEnd: LocalDate,
        focusedBucketKey: Long? = null,
        anchorFraction: Float? = null,
        previousAnchor: ZoomReturnAnchor? = null,
    ): ZoomResult {
        if (currentScale == targetScale) {
            return ZoomResult(currentScale, currentEndKey, focusedBucketKey, previousAnchor)
        }
        if (anchorFraction != null && previousAnchor?.toScale == currentScale &&
            previousAnchor.fromScale == targetScale
        ) {
            return ZoomResult(targetScale, previousAnchor.fromEndKey, previousAnchor.fromFocusKey, null)
        }

        val firstAvailableDate = minOf(earliestDate, periodEnd)
        val newestKey = bucketKey(periodEnd, currentScale)
        if (anchorFraction == null && focusedBucketKey == null) {
            val sourceKey = minOf(currentEndKey, newestKey)
            val anchorDate = bucketEnd(sourceKey, currentScale, periodEnd).coerceAtLeast(firstAvailableDate)
            val endKey = clampWindowEndKey(bucketKey(anchorDate, targetScale), targetScale, earliestDate, periodEnd)
            return ZoomResult(targetScale, endKey, null, null)
        }

        val currentCount = currentScale.visibleCount
        val currentStartKey = currentEndKey - currentCount + 1
        val at = if (focusedBucketKey != null) {
            (focusedBucketKey - currentStartKey + 0.5f) / currentCount
        } else {
            anchorFraction?.takeIf { it.isFinite() } ?: 0.99f
        }.coerceIn(0f, 1f)

        val position = at * currentCount
        val index = position.toInt().coerceIn(0, currentCount - 1)
        val sourceKey = minOf(focusedBucketKey ?: (currentStartKey + index), newestKey)
        val sourceEnd = bucketEnd(sourceKey, currentScale, periodEnd)
        val anchorDate = if (focusedBucketKey != null) {
            sourceEnd
        } else {
            val sourceStart = bucketStart(sourceKey, currentScale)
            val lastDayOffset = sourceEnd.toEpochDay() - sourceStart.toEpochDay()
            val offset = ((lastDayOffset + 1) * (position - index)).toLong().coerceIn(0, lastDayOffset)
            sourceStart.plusDays(offset)
        }.coerceAtLeast(firstAvailableDate)

        val anchorKey = bucketKey(anchorDate, targetScale)
        val count = targetScale.visibleCount
        val anchorIndex = (at * count).toInt().coerceIn(0, count - 1)
        val endKey = clampWindowEndKey(anchorKey + count - 1 - anchorIndex, targetScale, earliestDate, periodEnd)
        val returnAnchor = if (anchorFraction != null) {
            ZoomReturnAnchor(currentScale, targetScale, currentEndKey, focusedBucketKey)
        } else {
            null
        }
        return ZoomResult(targetScale, endKey, anchorKey.takeIf { focusedBucketKey != null }, returnAnchor)
    }

    /** Возвращает допустимые правые границы, включая случай истории короче окна. */
    internal fun windowEndBounds(
        scale: CategoryChartScale,
        earliestDate: LocalDate,
        periodEnd: LocalDate,
    ): LongRange {
        val newestEndKey = bucketKey(periodEnd, scale)
        val oldestEndKey = minOf(bucketKey(earliestDate, scale) + scale.visibleCount - 1, newestEndKey)
        return oldestEndKey..newestEndKey
    }

    /** Добавляет запас в копейках, округляя вверх и не выходя за диапазон Long. */
    internal fun withAxisHeadroom(amount: Money, extraPercent: Long): Long {
        val minor = amount.minorUnits.coerceAtLeast(0)
        val extra = minor / 100 * extraPercent + (minor % 100 * extraPercent + 99) / 100
        return minor.coerceAtMost(Long.MAX_VALUE - extra) + extra
    }

    /**
     * Рассчитывает сводку по выбранному периоду или по столбцу в фокусе.
     *
     * @param categoryTransactions Операции категории, включая историю для сравнения.
     * @param period Выбранный диапазон дат включительно. Конец ограничивается датой [today].
     * @param periodKind Тип выбранного периода.
     * @param earliestDate Первая дата доступной истории графика.
     * @param scale Текущий масштаб графика.
     * @param today Текущая дата в часовом поясе [zoneId].
     * @param zoneId Часовой пояс для определения календарных дат операций.
     * @param isIncome Признак категории доходов.
     * @param focusedBucketKey Ключ выбранного столбца, если он задан.
     * @param limit Месячный лимит категории расходов, если он задан.
     */
    fun buildInsights(
        categoryTransactions: List<Transaction>,
        period: ClosedRange<LocalDate>,
        periodKind: InsightScopeKind,
        earliestDate: LocalDate,
        scale: CategoryChartScale,
        today: LocalDate,
        zoneId: ZoneId,
        isIncome: Boolean,
        focusedBucketKey: Long? = null,
        limit: Money? = null,
    ): CategoryInsightSummary {
        val periodEnd = maxOf(period.start, minOf(period.endInclusive, today))

        val scope = resolveInsightScope(
            period.start, periodEnd, periodKind, earliestDate, scale, focusedBucketKey,
        )
        val history = datedTransactions(categoryTransactions, zoneId, isIncome).toList()
        val active = history.filter { it.date in scope.startDate..scope.endDate }
        val total = active.sumOfMoney { it.transaction.amount }
        val daysCount = (scope.endDate.toEpochDay() - scope.startDate.toEpochDay() + 1).toInt()
        val (average, peak) = insightMetrics(scope, active, total, daysCount, isIncome)
        val bottom = paceForecast(scope, total, today, limit, isIncome)
            ?: periodComparison(scope, history, total, daysCount, isIncome)

        return CategoryInsightSummary(scope, total, active.size, daysCount, average, peak, bottom)
    }

    /** Определяет активный период по выбранному столбцу или возвращает исходный период. */
    fun resolveInsightScope(
        periodStart: LocalDate,
        periodEnd: LocalDate,
        periodKind: InsightScopeKind,
        earliestDate: LocalDate,
        scale: CategoryChartScale,
        focusedBucketKey: Long?,
    ): ActiveInsightScope {
        val period = ActiveInsightScope(periodStart, periodEnd, periodKind, false)
        val key = focusedBucketKey ?: return period
        val focusedStart = bucketStart(key, scale)
        if (focusedStart > periodEnd) return period

        val end = bucketEnd(key, scale, periodEnd)
        if (end < earliestDate) return period

        val kind = when (scale) {
            CategoryChartScale.DAYS -> InsightScopeKind.DAY
            CategoryChartScale.WEEKS -> InsightScopeKind.WEEK
            CategoryChartScale.MONTHS -> InsightScopeKind.MONTH
            CategoryChartScale.YEARS -> InsightScopeKind.YEAR
        }
        return ActiveInsightScope(focusedStart, end, kind, isFromChartFocus = true)
    }

    /** Операция вместе с локальной датой, используемой во всех расчётах сводки. */
    private data class DatedTransaction(val transaction: Transaction, val date: LocalDate)

    /** Оставляет действующие операции нужного типа и определяет их локальные даты. */
    private fun datedTransactions(
        categoryTransactions: List<Transaction>,
        zoneId: ZoneId,
        isIncome: Boolean,
    ): Sequence<DatedTransaction> {
        val type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE
        return categoryTransactions.asSequence()
            .filter { it.type == type && !it.isDeleted }
            .map { DatedTransaction(it, Instant.ofEpochMilli(it.dateTime).atZone(zoneId).toLocalDate()) }
    }

    /** Выбирает способ усреднения и поиска пика по типу интервала и категории. */
    private fun insightMetrics(
        scope: ActiveInsightScope,
        active: List<DatedTransaction>,
        total: Money,
        daysCount: Int,
        isIncome: Boolean,
    ): Pair<InsightAverageMetric, InsightPeakMetric?> = when {
        scope.kind == InsightScopeKind.YEAR -> {
            val monthsCount = (bucketKey(scope.endDate, CategoryChartScale.MONTHS) -
                bucketKey(scope.startDate, CategoryChartScale.MONTHS) + 1).toInt()
            val peak = active.groupingBy { YearMonth.from(it.date) }
                .fold(Money.ZERO) { sum, entry -> sum + entry.transaction.amount }
                .maxByOrNull { it.value }
                ?.let { InsightPeakMetric.PeakMonth(it.key, it.value) }
            InsightAverageMetric.Monthly(Money(total.minorUnits / monthsCount), monthsCount) to peak
        }

        scope.kind == InsightScopeKind.DAY || isIncome -> {
            val peak = active.maxByOrNull { it.transaction.amount }?.let { entry ->
                InsightPeakMetric.LargestTransaction(
                    title = entry.transaction.note.orEmpty().trim(),
                    amount = entry.transaction.amount,
                    date = entry.date,
                )
            }
            val average = if (active.isEmpty()) Money.ZERO else Money(total.minorUnits / active.size)
            InsightAverageMetric.AverageCheck(average, active.size) to peak
        }

        else -> {
            val peak = active.groupingBy { it.date }
                .fold(Money.ZERO) { sum, entry -> sum + entry.transaction.amount }
                .maxByOrNull { it.value }
                ?.let { InsightPeakMetric.PeakDay(it.key, it.value) }
            InsightAverageMetric.Daily(Money(total.minorUnits / daysCount), daysCount) to peak
        }
    }

    /** Строит прогноз по фактическим тратам с начала текущего незавершённого месяца. */
    private fun paceForecast(
        scope: ActiveInsightScope,
        spent: Money,
        today: LocalDate,
        limit: Money?,
        isIncome: Boolean,
    ): CategoryBottomInsight.PaceForecast? {
        val remainingDays = today.lengthOfMonth() - today.dayOfMonth
        if (isIncome || limit == null || !limit.isPositive || remainingDays == 0) return null
        if (scope.kind != InsightScopeKind.MONTH ||
            scope.startDate != today.withDayOfMonth(1) || scope.endDate != today
        ) return null

        val elapsed = today.dayOfMonth
        val monthLength = today.lengthOfMonth()
        val pace = spent.minorUnits / elapsed
        // Учитываем остаток деления, сохраняя точность до копейки в прогнозе.
        val projectedRemainder = (spent.minorUnits % elapsed) * monthLength / elapsed
        val projected = Money(
            if (pace > (Long.MAX_VALUE - projectedRemainder) / monthLength) {
                Long.MAX_VALUE
            } else {
                pace * monthLength + projectedRemainder
            },
        )
        val remaining = limit - spent
        return CategoryBottomInsight.PaceForecast(
            limit = limit,
            spent = spent,
            remaining = remaining,
            remainingDays = remainingDays,
            currentDailyPace = Money(pace),
            projectedTotal = projected,
            safeDailyAllowance = Money(remaining.minorUnits.coerceAtLeast(0L) / remainingDays),
            isProjectedOverLimit = projected > limit,
        )
    }

    /** Сравнивает итог активного интервала с итогом предыдущего сопоставимого интервала. */
    private fun periodComparison(
        scope: ActiveInsightScope,
        history: List<DatedTransaction>,
        total: Money,
        daysCount: Int,
        isIncome: Boolean,
    ): CategoryBottomInsight.PeriodComparison {
        val start = scope.startDate
        val previousStart = when (scope.kind) {
            InsightScopeKind.DAY -> start.minusDays(1)
            InsightScopeKind.WEEK -> start.minusWeeks(1)
            InsightScopeKind.MONTH -> start.minusMonths(1).withDayOfMonth(1)
            InsightScopeKind.YEAR -> start.minusYears(1).withDayOfYear(1)
            InsightScopeKind.CUSTOM -> start.minusDays(daysCount.toLong())
        }
        val previousEnd = if (scope.kind == InsightScopeKind.YEAR) {
            previousStart.plusYears(1).minusDays(1)
        } else {
            start.minusDays(1)
        }
        val previousTotal = history.asSequence()
            .filter { it.date in previousStart..previousEnd }
            .sumOf { it.transaction.amount.minorUnits }
            .let(::Money)
        val diff = total - previousTotal

        return CategoryBottomInsight.PeriodComparison(
            prevStartDate = previousStart,
            prevEndDate = previousEnd,
            currentTotal = total,
            previousTotal = previousTotal,
            diff = diff,
            diffPercent = if (previousTotal.isZero) null else relativeChangePercent(diff, previousTotal),
            isPositiveOutcome = when {
                previousTotal.isZero || diff.isZero -> null
                isIncome -> diff.isPositive
                else -> diff.isNegative
            },
        )
    }

    /** Округляет изменение до целого процента с насыщением при выходе за диапазон Int. */
    internal fun relativeChangePercent(diff: Money, previous: Money): Int =
        diff.minorUnits.toBigDecimal()
            .movePointRight(2)
            .divide(previous.minorUnits.toBigDecimal(), 0, RoundingMode.HALF_UP)
            .coerceIn(Int.MIN_VALUE.toBigDecimal(), Int.MAX_VALUE.toBigDecimal())
            .toInt()
}