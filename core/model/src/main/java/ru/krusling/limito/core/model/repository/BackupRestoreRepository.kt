package ru.krusling.limito.core.model.repository

import ru.krusling.limito.core.model.BackupRestoreSnapshot

/**
 * Репозиторий атомарного восстановления данных из резервной копии.
 */
interface BackupRestoreRepository {
    /**
     * Полностью заменяет счета, категории, операции и настройки внутри одной транзакции БД.
     */
    suspend fun restoreAll(snapshot: BackupRestoreSnapshot)
}
