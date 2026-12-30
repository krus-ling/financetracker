package ru.krusling.limito.core.database.repository

import androidx.room.withTransaction
import ru.krusling.limito.core.database.AppDatabase
import ru.krusling.limito.core.database.dao.AccountDao
import ru.krusling.limito.core.database.dao.CategoryDao
import ru.krusling.limito.core.database.dao.TransactionDao
import ru.krusling.limito.core.database.mapper.toEntity
import ru.krusling.limito.core.database.preferences.SeedPreferences
import ru.krusling.limito.core.model.BackupRestoreSnapshot
import ru.krusling.limito.core.model.repository.AppSettingsRepository
import ru.krusling.limito.core.model.repository.BackupRestoreRepository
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
