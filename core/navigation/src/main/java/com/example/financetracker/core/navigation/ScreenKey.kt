package com.example.financetracker.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface ScreenKey : NavKey {

    @Serializable
    data object Home : ScreenKey

    @Serializable
    data class AccountDetail(val accountId: String) : ScreenKey

    @Serializable
    data object Categories : ScreenKey

    @Serializable
    data object MonthlyLimits: ScreenKey

    @Serializable
    data object Trash : ScreenKey

    @Serializable
    data class CategoryAnalytics(
        val categoryId: String,
        val periodTypeName: String,
        val startEpochDay: Long,
        val endEpochDay: Long,
    ) : ScreenKey
}
