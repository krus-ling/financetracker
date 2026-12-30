package com.example.financetracker.feature.profile.data.export

import android.content.Context
import androidx.core.net.toUri
import com.example.financetracker.feature.profile.domain.export.BackupFileTooLargeException
import com.example.financetracker.feature.profile.domain.export.ExportFileReader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Читает UTF-8 текст по SAF-URI на IO-диспетчере с потоковой проверкой лимита размера. */
class AndroidExportFileReader(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : ExportFileReader {

    override suspend fun readText(sourceUri: String, maxBytes: Long): String =
        withContext(ioDispatcher) {
            val uri = sourceUri.toUri()
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Failed to open input stream for URI: $sourceUri")
            input.use { stream ->
                val buffer = ByteArray(BUFFER_SIZE_BYTES)
                val output = ByteArrayOutputStream()
                var totalRead = 0L
                while (true) {
                    val read = stream.read(buffer)
                    if (read == -1) break
                    totalRead += read
                    if (totalRead > maxBytes) {
                        throw BackupFileTooLargeException(maxBytes)
                    }
                    output.write(buffer, 0, read)
                }
                output.toString(Charsets.UTF_8.name())
            }
        }

    private companion object {
        const val BUFFER_SIZE_BYTES = 8 * 1024
    }
}
