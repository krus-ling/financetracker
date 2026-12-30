package com.example.financetracker.core.database.repository

import androidx.room.withTransaction
import com.example.financetracker.core.database.AppDatabase
import com.example.financetracker.core.database.dao.AccountDao
import com.example.financetracker.core.database.dao.CategoryDao
import com.example.financetracker.core.database.dao.TransactionDao
import com.example.financetracker.core.database.mapper.toEntity
import com.example.financetracker.core.database.preferences.SeedPreferences
import com.example.financetracker.core.model.BackupRestoreSnapshot
import com.example.financetracker.core.model.repository.AppSettingsRepository
import com.example.financetracker.core.model.repository.BackupRestoreRepository
import kotlinx.coroutines.flow.first

/**
 * Реализация атомарного восстановления резервной копии в Room и DataStore.
 */
class BackupRestoreRepositoryImpl(
    private val appDatabase: AppDatabase,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val appSettingsRepository: AppSettingsRepository,
    private val seedPreferences: SeedPreferences,
) : BackupRestoreRepository {

    override suspend fun restoreAll(snapshot: BackupRestoreSnapshot) {
        appDatabase.withTransaction {
            transactionDao.deleteAllTransactions()
            accountDao.deleteAllAccounts()
            categoryDao.deleteAllCategories()

            categoryDao.insertAll(snapshot.categories.map { it.toEntity() })
            accountDao.insertAll(snapshot.accounts.map { it.toEntity() })
            transactionDao.insertAll(snapshot.transactions.map { it.toEntity() })
        }

        // Помечаем текущую версию сидирования, чтобы при следующем запуске не добавились дефолтные категории.
        seedPreferences.setSeedVersion(SeedPreferences.CURRENT_SEED_VERSION)

        appSettingsRepository.setThemeMode(snapshot.themeMode)
        appSettingsRepository.setHideBalanceOnLaunch(snapshot.hideBalanceOnLaunch)
        snapshot.quickAddDefaultMode?.let { appSettingsRepository.setQuickAddDefaultMode(it) }
        snapshot.quickAddLongPressVoice?.let { appSettingsRepository.setQuickAddLongPressVoice(it) }
        snapshot.userName?.let { restoredName ->
            val currentAvatarPath = appSettingsRepository.observeSettings().first().userAvatarPath
            appSettingsRepository.updateUserProfile(restoredName, currentAvatarPath)
        }
    }
}
