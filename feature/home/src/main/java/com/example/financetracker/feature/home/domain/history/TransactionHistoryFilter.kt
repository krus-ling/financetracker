package com.example.financetracker.feature.home.domain.history

import androidx.compose.runtime.Immutable
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionDayGroup
import com.example.financetracker.core.model.TransactionType
import java.time.LocalDate
import java.time.ZoneId

/**
 * Период истории операций: всё время, последние семь дней включая сегодня,
 * текущий календарный месяц или текущий календарный год.
 */
enum class HistoryPeriodFilter {
    ALL, WEEK, MONTH, YEAR;

    /**
     * Возвращает границы периода в миллисекундах Unix-времени.
     *
     * @param today Дата, относительно которой вычисляется период.
     * @param zoneId Часовой пояс для определения начала календарного дня.
     * @return Пара из включительной нижней и исключительной верхней границ.
     */
    fun toTimeRange(
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val startDate = when (this) {
            ALL -> return 0L to Long.MAX_VALUE
            WEEK -> today.minusDays(6)
            MONTH -> today.withDayOfMonth(1)
            YEAR -> today.withDayOfYear(1)
        }
        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return startMillis to endMillis
    }
}

/** Порядок операций в истории: по дате или по сумме. */
enum class HistorySortOrder {
    NEWEST, OLDEST, AMOUNT_DESC, AMOUNT_ASC;

    /** Возвращает `true`, когда результат нужно сгруппировать по дням. */
    val isDateSorted: Boolean
        get() = this == NEWEST || this == OLDEST
}

/**
 * Параметры поиска, фильтрации и сортировки истории операций.
 *
 * @property query Текст поискового запроса.
 * @property type Тип операции. При `null` учитываются все типы.
 * @property period Период истории.
 * @property accountIds Идентификаторы выбранных счетов.
 * @property categoryIds Идентификаторы выбранных категорий.
 * @property minAmount Нижняя граница суммы, если задана.
 * @property maxAmount Верхняя граница суммы, если задана.
 * @property sortOrder Порядок выдачи операций.
 */
@Immutable
data class TransactionHistoryFilter(
    val query: String = "",
    val type: TransactionType? = null,
    val period: HistoryPeriodFilter = HistoryPeriodFilter.ALL,
    val accountIds: Set<String> = emptySet(),
    val categoryIds: Set<String> = emptySet(),
    val minAmount: Money? = null,
    val maxAmount: Money? = null,
    val sortOrder: HistorySortOrder = HistorySortOrder.NEWEST
) {
    /**
     * Число активных настроек фильтрации и сортировки без учёта поискового запроса.
     * Диапазон суммы считается одной настройкой, даже когда заданы обе границы.
     */
    val activeFilterCount: Int
        get() {
            var count = 0
            if (type != null) count++
            if (period != HistoryPeriodFilter.ALL) count++
            if (accountIds.isNotEmpty()) count++
            if (categoryIds.isNotEmpty()) count++
            if (minAmount != null || maxAmount != null) count++
            if (sortOrder != HistorySortOrder.NEWEST) count++
            return count
        }

    /** Возвращает `true`, если изменена хотя бы одна настройка фильтрации или сортировки. */
    val hasActiveFilters: Boolean
        get() = activeFilterCount > 0

    /** Возвращает `true`, если задан поисковый запрос или активна хотя бы одна настройка. */
    val isActive: Boolean
        get() = query.isNotBlank() || hasActiveFilters
}

/**
 * Сводка по операциям, прошедшим фильтр.
 *
 * @property totalCount Количество операций в результате.
 * @property totalExpense Общая сумма расходов.
 * @property totalIncome Общая сумма доходов.
 */
@Immutable
data class FilteredHistorySummary(
    val totalCount: Int = 0,
    val totalExpense: Money = Money.ZERO,
    val totalIncome: Money = Money.ZERO,
)

/**
 * Результат применения фильтра истории.
 *
 * @property transactions Операции в выбранном порядке.
 * @property groupedDays Группы операций по дням при сортировке по дате.
 * @property summary Сводка по отфильтрованным операциям.
 */
data class FilteredHistoryResult(
    val transactions: List<Transaction> = emptyList(),
    val groupedDays: List<TransactionDayGroup> = emptyList(),
    val summary: FilteredHistorySummary = FilteredHistorySummary(),
)