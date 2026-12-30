package com.example.financetracker.feature.profile.domain.export

import java.io.IOException

/** Исключение при попытке прочитать резервную копию, превышающую допустимый лимит размера. */
class BackupFileTooLargeException(val maxBytes: Long) :
    IOException("Backup file exceeds maximum allowed size of $maxBytes bytes")

/** Читает текстовое содержимое файла, выбранного пользователем через SAF, с лимитом размера. */
interface ExportFileReader {
    suspend fun readText(
        sourceUri: String,
        maxBytes: Long = DEFAULT_MAX_BACKUP_BYTES,
    ): String

    companion object {
        const val DEFAULT_MAX_BACKUP_BYTES: Long = 15L * 1024L * 1024L
    }
}
