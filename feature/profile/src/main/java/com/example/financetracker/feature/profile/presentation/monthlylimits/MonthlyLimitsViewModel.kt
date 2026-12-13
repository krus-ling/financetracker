package com.example.financetracker.feature.profile.presentation.monthlylimits

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.core.uikit.error.UiError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.YearMonth
import kotlin.coroutines.cancellation.CancellationException

/**
 * Сопоставляет категории расходов с операциями за месяц создания экрана.
 * Данные обновляются при изменении категорий или операций в пределах этого месяца.
 *
 * @param categoryRepository Репозиторий управления категориями и их лимитами.
 * @param transactionRepository Репозиторий операций для подсчёта трат за месяц.
 * @param defaultDispatcher Диспетчер для группировки операций и расчёта итогов.
 * @param clock Определяет текущий месяц и часовой пояс его календарных границ.
 */
class MonthlyLimitsViewModel(
    private val categoryRepository: CategoryRepository,
    transactionRepository: TransactionRepository,
    defaultDispatcher: CoroutineDispatcher,
    clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val month = YearMonth.now(clock)
    private val start = month.atDay(1).atStartOfDay(clock.zone).toInstant().toEpochMilli()
    private val end = month.plusMonths(1).atDay(1).atStartOfDay(clock.zone).toInstant().toEpochMilli()

    /** Признак ошибки последней операции изменения лимита. */
    private val isLimitUpdateFailed = MutableStateFlow(false)

    /** Сводка и обе группы категорий, рассчитанные по одним и тем же данным. */
    private val monthlyLimits = combine(
        categoryRepository.getAllCategories(),
        transactionRepository.observeTransactionsInRange(start, end),
    ) { categories, transactions ->
        val spentByCategory = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .mapValues { (_, expenses) -> expenses.sumOfMoney { it.amount } }

        val (withLimit, rawWithoutLimit) = categories
            .filter { it.type == CategoryType.EXPENSE }
            .map { category ->
                MonthlyLimitItem(
                    category,
                    spentByCategory[category.id] ?: Money.ZERO
                )
            }
            .partition { it.limit != null }

        val sortedWithoutLimit = rawWithoutLimit.sortedWith(
            compareBy<MonthlyLimitItem> {
                it.category.isSystem && it.category.name.equals("Другое", ignoreCase = true)
            }.thenByDescending { it.spent.minorUnits }
        )

        MonthlyLimitsUiState(
            month = month,
            isLoading = false,
            withLimit = withLimit.sortedByDescending { it.progress },
            withoutLimit = sortedWithoutLimit,
            totalSpent = withLimit.sumOfMoney { it.spent },
            totalLimit = withLimit.sumOfMoney { it.limit ?: Money.ZERO },
            exceededCount = withLimit.count {
                it.spent > requireNotNull(it.limit)
            },
            reachedCount = withLimit.count {
                it.spent == it.limit
            },
            warningCount = withLimit.count {
                it.spent < requireNotNull(it.limit) &&
                        requireNotNull(it.progress) >= WARNING_THRESHOLD
            },
        )
    }
        .catch { error ->
            Log.e("MonthlyLimitsViewModel", "Failed to load monthly limits", error)
            emit(
                MonthlyLimitsUiState(
                    month = month,
                    isLoading = false,
                    error = UiError.UnknownError
                )
            )
        }
        .flowOn(defaultDispatcher)

    /** Состояние экрана с данными за месяц и результатом изменения лимита. */
    val uiState: StateFlow<MonthlyLimitsUiState> = combine(
        monthlyLimits,
        isLimitUpdateFailed,
    ) { state, updateFailed ->
        state.copy(isLimitUpdateFailed = updateFailed)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MonthlyLimitsUiState(month = month),
    )

    /**
     * Устанавливает, изменяет или удаляет месячный лимит категории.
     *
     * После успешного сохранения данные экрана обновляются автоматически
     * благодаря наблюдению за изменениями категорий в репозитории.
     *
     * @param categoryId Идентификатор категории расходов.
     * @param newLimit Новый положительный лимит или null для удаления лимита.
     */
    fun updateBudgetLimit(categoryId: String, newLimit: Money?) {
        if (newLimit != null && !newLimit.isPositive) return

        viewModelScope.launch {
            try {
                categoryRepository.updateBudgetLimit(categoryId, newLimit)
                isLimitUpdateFailed.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MonthlyLimitsViewModel", "Failed to update budget limit", e)
                isLimitUpdateFailed.value = true
            }
        }
    }

    /** Сбрасывает состояние ошибки после обработки уведомления интерфейсом. */
    fun onLimitUpdateErrorShown() {
        isLimitUpdateFailed.value = false
    }

    private companion object {
        /** Доля лимита, начиная с которой отображается предупреждение. */
        const val WARNING_THRESHOLD = 0.8
    }

}