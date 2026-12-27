package com.example.financetracker.feature.profile.domain.export

/** Записывает текстовое содержимое в файл, выбранный пользователем через SAF. */
interface ExportFileWriter {
    suspend fun writeText(targetUri: String, content: String)
}