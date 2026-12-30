package com.example.financetracker.core.model.repository

import com.example.financetracker.core.model.BackupRestoreSnapshot

/**
 * Репозиторий атомарного восстановления данных из резервной копии.
 */
interface BackupRestoreRepository {
    /**
     * Полностью заменяет счета, категории, операции и настройки внутри одной транзакции БД.
     */
    suspend fun restoreAll(snapshot: BackupRestoreSnapshot)
}
