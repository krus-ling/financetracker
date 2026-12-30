package com.example.financetracker.core.model

/**
 * Проверенный снимок базы данных и настроек для атомарного восстановления из резервной копии.
 */
data class BackupRestoreSnapshot(
    val accounts: List<Account>,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val themeMode: AppThemeMode,
    val hideBalanceOnLaunch: Boolean,
    val quickAddDefaultMode: QuickAddDefaultMode?,
    val quickAddLongPressVoice: Boolean?,
    val userName: String?,
)
