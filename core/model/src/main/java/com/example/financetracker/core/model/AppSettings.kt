package com.example.financetracker.core.model

enum class AppThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val hideBalanceOnLaunch: Boolean = false
)