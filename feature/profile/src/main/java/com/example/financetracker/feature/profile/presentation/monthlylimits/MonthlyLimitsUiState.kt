package com.example.financetracker.feature.profile.presentation.monthlylimits

import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.error.UiError
import java.time.YearMonth

/**
 * Категория расходов и сумма [spent] за месяц, включая траты до установки лимита.
 * Если операций за этот месяц нет, [spent] равна нулю.
 *
 * @property category Категория расходов.
 * @property spent Расходы по категории за расчётный месяц.
 */
data class MonthlyLimitItem(
    val category: Category,
    val spent: Money,
) {
    /** Положительный месячный лимит категории или null, если он не установлен. */
    val limit: Money? = category.budgetLimit?.takeIf { it.isPositive }

    /** Доля использованного лимита. Может превышать единицу при перерасходе. */
    val progress: Double? = limit?.let {
        spent.minorUnits.toDouble() / it.minorUnits
    }
}

/**
 * Состояние экрана лимитов за [month].
 *
 * @property month Месяц и год расчетного периода.
 * @property isLoading Флаг первоначальной загрузки данных.
 * @property withLimit Категории расходов с положительным месячным лимитом.
 * @property withoutLimit Категории расходов с нулевым, отрицательным или отсутствующим лимитом.
 * @property totalSpent Расходы только по категориям из [withLimit].
 * @property totalLimit Сумма лимитов тех же категорий.
 * @property error Ошибка загрузки, которую экран показывает вместо списка.
 * @property exceededCount Количество категорий, расходы по которым превысили лимит.
 * @property reachedCount Количество категорий, расходы по которым равны лимиту.
 * @property warningCount Количество категорий, использовавших от 80% до 100% лимита,
 * не включая полностью исчерпанные лимиты.
 * @property isLimitUpdateFailed Признак ошибки сохранения или удаления лимита.
 * Используется для отображения уведомления без скрытия содержимого экрана.
 */
data class MonthlyLimitsUiState(
    val month: YearMonth,
    val isLoading: Boolean = true,
    val withLimit: List<MonthlyLimitItem> = emptyList(),
    val withoutLimit: List<MonthlyLimitItem> = emptyList(),
    val totalSpent: Money = Money.ZERO,
    val totalLimit: Money = Money.ZERO,
    val exceededCount: Int = 0,
    val reachedCount: Int = 0,
    val warningCount: Int = 0,
    val error: UiError? = null,
    val isLimitUpdateFailed: Boolean = false,
) {
    /** Количество категорий с лимитом, укладывающихся в норму (ниже порога предупреждения). */
    val normalCount: Int
        get() = (withLimit.size - exceededCount - reachedCount - warningCount).coerceAtLeast(0)
}