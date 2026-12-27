package com.example.financetracker.feature.profile.data.export

import android.content.Context
import androidx.core.net.toUri
import com.example.financetracker.feature.profile.domain.export.ExportFileWriter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException

/** Записывает UTF-8 текст по SAF-URI на IO-диспетчере с гарантированной обрезкой старого содержимого. */
class AndroidExportFileWriter(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : ExportFileWriter {

    override suspend fun writeText(targetUri: String, content: String) {
        withContext(ioDispatcher) {
            val uri = targetUri.toUri()
            // Режим "wt" обязателен на Android 10+: при перезаписи существующего файла обрезает старый хвост.
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Failed to open output stream for URI: $targetUri")
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(content)
            }
        }
    }
}