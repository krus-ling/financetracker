package com.example.financetracker.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Ключи навигации для стека Navigation 3.
 */
@Serializable
sealed interface ScreenKey : NavKey {

    /** Главный экран со списком счетов и транзакций. */
    @Serializable
    data object Home : ScreenKey

    /** Детальный экран конкретного счёта по его [accountId]. */
    @Serializable
    data class AccountDetail(val accountId: String) : ScreenKey

    /** Экран управления списком категорий доходов и расходов. */
    @Serializable
    data object Categories : ScreenKey

    /** Экран настройки и управления месячными лимитами бюджета. */
    @Serializable
    data object MonthlyLimits : ScreenKey

    /** Корзина удалённых счетов и транзакций. */
    @Serializable
    data object Trash : ScreenKey

    /** Детальная аналитика конкретной категории [categoryId] за указанный период. */
    @Serializable
    data class CategoryAnalytics(
        val categoryId: String,
        val periodTypeName: String,
        val startEpochDay: Long,
        val endEpochDay: Long,
    ) : ScreenKey
}