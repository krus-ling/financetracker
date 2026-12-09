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
import com.example.financetracker.feature.analytics.presentation.BudgetLimitProgress
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * ViewModel детального экрана аналитики конкретной категории.
 *
 * Реактивно вычисляет:
 * - сводку категории за период (сумму, долю от всех доходов/расходов, количество операций и средний чек);
 * - гистограмму динамики за 6 последних месяцев с отметками превышения лимита и дельта-процентами;
 * - прогресс выполнения месячного лимита бюджета (для расходных категорий);
 * - хронологический список операций за выбранный период, сгруппированный по дням.
 *
 * @param categoryId Идентификатор анализируемой категории.
 * @param periodType Тип выбранного периода (передаётся с главного экрана аналитики).
 * @param periodStartDate Начальная дата выбранного периода (включительно).
 * @param periodEndDate Конечная дата выбранного периода (включительно).
 * @param transactionRepository Источник операций за выбранный диапазон и за 6 месяцев.
 * @param categoryRepository Источник данных о категориях и управление лимитами бюджета.
 * @param accountRepository Источник счетов приложения для маппинга имён и иконок.
 * @param defaultDispatcher Фоновый диспетчер для тяжелых вычислений агрегаций.
 * @param zoneId Часовой пояс для перевода дат в миллисекунды полуинтервалов `[start, end)`.
 */
class CategoryAnalyticsViewModel(
    private val categoryId: String,
    private val periodType: AnalyticsPeriodType,
    private val periodStartDate: LocalDate,
    private val periodEndDate: LocalDate,
    transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    accountRepository: AccountRepository,
    defaultDispatcher: CoroutineDispatcher,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    /**
     * Внутренний контейнер с сырыми данными из репозиториев для единого объединения в [buildUiState].
     */
    private data class RawCategoryData(
        val periodTransactions: List<Transaction>,
        val sixMonthsTransactions: List<Transaction>,
        val monthlySummary: MonthlySummary,
        val categories: List<Category>,
        val accountsById: Map<String, Account>,
    )

    /** Состояние ошибок одиночных асинхронных операций. */
    private val _errorState = MutableStateFlow<UiError?>(null)

    private val periodStartMillis = periodStartDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    private val periodEndMillis = periodEndDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    private val limitMonth = YearMonth.from(periodEndDate)
    private val sixMonthsStartMillis = limitMonth.minusMonths(5).atDay(1)
        .atStartOfDay(zoneId).toInstant().toEpochMilli()
    private val sixMonthsEndMillis = limitMonth.plusMonths(1).atDay(1)
        .atStartOfDay(zoneId).toInstant().toEpochMilli()

    private val initialUiState = CategoryAnalyticsUiState(
        periodStartDate = periodStartDate,
        periodEndDate = periodEndDate,
        limitMonth = limitMonth,
        periodType = periodType,
    )

    private val selectedBarIndex = MutableStateFlow(LAST_BAR_INDEX)

    private val accountsFlow = combine(
        accountRepository.getAllAccounts(),
        accountRepository.getDeletedAccounts()
    ) { active, deleted -> (active + deleted).associateBy { it.id } }

    private val rawDataFlow = combine(
        transactionRepository.observeTransactionsByCategoryIdByRange(
            categoryId,
            periodStartMillis,
            periodEndMillis
        ),
        transactionRepository.observeTransactionsByCategoryIdByRange(
            categoryId,
            sixMonthsStartMillis,
            sixMonthsEndMillis
        ),
        transactionRepository.getMonthlySummary(periodStartMillis, periodEndMillis),
        categoryRepository.getAllCategories(),
        accountsFlow
    ) { periodTxs, sixMonthsTxs, summary, categories, accounts ->
        RawCategoryData(
            periodTxs,
            sixMonthsTxs,
            summary,
            categories,
            accounts
        )
    }

    /** Основной реактивный поток UI-состояния детального экрана категории. */
    val uiState: StateFlow<CategoryAnalyticsUiState> = combine(
        rawDataFlow,
        selectedBarIndex,
        _errorState,
        ::buildUiState,
    )
        .flowOn(defaultDispatcher)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            initialUiState
        )

    /** Выбирает столбец гистограммы 6 месяцев по его индексу (`0..5`). */
    fun selectBar(index: Int) {
        selectedBarIndex.value = index.coerceIn(0, LAST_BAR_INDEX)
    }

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

    /**
     * Чистая функция сборки итогового [CategoryAnalyticsUiState] из объединённого потока данных.
     *
     * @param data Сырые агрегированные данные из репозиториев [RawCategoryData].
     * @param selectedBarIndex Индекс текущего выбранного столбца на графике (`0..5`).
     * @param error Текущее состояние ошибки одиночной операции.
     * @return Сформированное состояние [CategoryAnalyticsUiState].
     */
    private fun buildUiState(
        data: RawCategoryData,
        selectedBarIndex: Int,
        error: UiError?
    ): CategoryAnalyticsUiState {
        val category = data.categories.find { it.id == categoryId }
        val periodTxs = data.periodTransactions.filter { it.type != TransactionType.TRANSFER }

        val periodTotal = periodTxs.sumOfMoney { it.amount }
        val transactionCount = periodTxs.size
        val averageCheck = if (transactionCount > 0) {
            Money(periodTotal.minorUnits / transactionCount)
        } else Money.ZERO

        val overallTotal = if (category?.type == CategoryType.INCOME) {
            data.monthlySummary.income
        } else data.monthlySummary.expense
        val sharePercent = if (overallTotal.minorUnits > 0L) {
            ((periodTotal.minorUnits.toFloat() / overallTotal.minorUnits.toFloat()).coerceIn(0f, 1f) * 100f).roundToInt()
        } else 0

        val canManageLimit = category?.type == CategoryType.EXPENSE
        val positiveLimit = category?.budgetLimit?.takeIf { it.isPositive }

        val monthlyBars = buildMonthlyBars(data.sixMonthsTransactions, canManageLimit, positiveLimit)
        val currentMonthSpent = monthlyBars.lastOrNull()?.amount ?: Money.ZERO
        val limitProgress = buildLimitProgress(positiveLimit, currentMonthSpent, category)
        val dayGroups = buildDayGroups(periodTxs)

        return CategoryAnalyticsUiState(
            category = category,
            periodType = periodType,
            periodStartDate = periodStartDate,
            periodEndDate = periodEndDate,
            limitMonth = limitMonth,
            periodTotal = periodTotal,
            sharePercent = sharePercent,
            transactionCount = transactionCount,
            averageCheck = averageCheck,
            limitProgress = limitProgress,
            canManageLimit = canManageLimit,
            monthlyBars = monthlyBars,
            selectedBarIndex = selectedBarIndex.coerceIn(0, LAST_BAR_INDEX),
            dayGroups = dayGroups,
            accountsById = data.accountsById,
            isLoading = false,
            error = error
        )
    }

    /**
     * Расчёт 6 столбцов гистограммы за последние 6 месяцев на основе быстрого маппинга O(1).
     */
    private fun buildMonthlyBars(
        sixMonthsTransactions: List<Transaction>,
        canManageLimit: Boolean,
        positiveLimit: Money?,
    ): List<CategoryMonthBar> {
        val amountByMonth = sixMonthsTransactions
            .filter { it.type != TransactionType.TRANSFER }
            .groupBy { YearMonth.from(Instant.ofEpochMilli(it.dateTime).atZone(zoneId)) }
            .mapValues { (_, txs) -> txs.sumOfMoney { it.amount } }

        return (5 downTo 0).mapIndexed { index, offset ->
            val month = limitMonth.minusMonths(offset.toLong())
            val amount = amountByMonth[month] ?: Money.ZERO
            val isOverLimit = canManageLimit && positiveLimit != null && amount > positiveLimit

            val prevAmount = if (index > 0) amountByMonth[month.minusMonths(1)] else null
            val deltaPercent = if (prevAmount != null && prevAmount.minorUnits > 0L) {
                (((amount.minorUnits - prevAmount.minorUnits).toFloat() / prevAmount.minorUnits.toFloat()) * 100f).roundToInt()
            } else null

            CategoryMonthBar(
                yearMonth = month,
                amount = amount,
                isOverLimit = isOverLimit,
                deltaPercent = deltaPercent
            )
        }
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
            .groupBy { Instant.ofEpochMilli(it.dateTime).atZone(zoneId).toLocalDate() }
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
        /** Индекс последнего столбца (текущего месяца) в гистограмме из 6 месяцев. */
        const val LAST_BAR_INDEX = 5

        /** Порог предупреждения об исчерпании лимита бюджета (80%). */
        private const val WARNING_THRESHOLD = 0.8f
    }
}
