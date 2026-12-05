package com.example.financetracker.core.model.repository

import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val isBalanceHidden: Flow<Boolean>
    suspend fun setBalanceHidden(hidden: Boolean)
}