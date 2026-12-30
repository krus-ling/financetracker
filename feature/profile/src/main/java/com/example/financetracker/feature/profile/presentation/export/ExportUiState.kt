package com.example.financetracker.feature.profile.presentation.export

import com.example.financetracker.feature.profile.domain.export.BackupImportError
import com.example.financetracker.feature.profile.domain.export.BackupImportPreview
import com.example.financetracker.feature.profile.domain.export.CsvDelimiter
import com.example.financetracker.feature.profile.domain.export.CsvPeriodPreset
import com.example.financetracker.feature.profile.domain.export.ExportFormat
import java.time.LocalDate

/** Одноразовый результат попытки экспорта или импорта для отображения Snackbar. */
sealed interface ExportEvent {
    data class Success(val format: ExportFormat) : ExportEvent
    data object EmptyData : ExportEvent
    data object Failed : ExportEvent
    data object ImportSuccess : ExportEvent
    data class ImportFailed(val error: BackupImportError) : ExportEvent
}

/** Состояние шторки экспорта и восстановления данных. */
data class ExportUiState(
    val format: ExportFormat = ExportFormat.CSV,
    val periodPreset: CsvPeriodPreset = CsvPeriodPreset.ALL,
    val customStartDate: LocalDate = LocalDate.now().withDayOfMonth(1),
    val customEndDate: LocalDate = LocalDate.now(),
    val delimiter: CsvDelimiter = CsvDelimiter.SEMICOLON,
    val csvTransactionsCount: Int = 0,
    val jsonAccountsCount: Int = 0,
    val jsonCategoriesCount: Int = 0,
    val jsonTransactionsCount: Int = 0,
    val isExporting: Boolean = false,
    val isImporting: Boolean = false,
    val pendingImport: BackupImportPreview? = null,
    val event: ExportEvent? = null,
) {
    /** Экспорт доступен, если нет активной операции и (выбран JSON либо в CSV есть хотя бы 1 операция). */
    val canExport: Boolean
        get() = !isExporting && !isImporting && (format == ExportFormat.JSON || csvTransactionsCount > 0)

    /** Импорт доступен, если сейчас не выполняется экспорт или восстановление. */
    val canImport: Boolean
        get() = !isExporting && !isImporting
}