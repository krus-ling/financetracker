package com.example.financetracker.core.model.repository

import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import kotlinx.coroutines.flow.Flow

interface AppSettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setHideBalanceOnLaunch(hide: Boolean)
}