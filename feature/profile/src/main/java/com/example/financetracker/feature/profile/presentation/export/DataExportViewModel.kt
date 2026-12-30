package com.example.financetracker.feature.profile.presentation.export

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.BackupRestoreSnapshot
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.AppSettingsRepository
import com.example.financetracker.core.model.repository.BackupRestoreRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.feature.profile.domain.export.BackupFileTooLargeException
import com.example.financetracker.feature.profile.domain.export.BackupImportError
import com.example.financetracker.feature.profile.domain.export.BackupImportParseResult
import com.example.financetracker.feature.profile.domain.export.BackupImportPreview
import com.example.financetracker.feature.profile.domain.export.CsvDelimiter
import com.example.financetracker.feature.profile.domain.export.CsvPeriodPreset
import com.example.financetracker.feature.profile.domain.export.CsvTransactionExporter
import com.example.financetracker.feature.profile.domain.export.ExportDataBundle
import com.example.financetracker.feature.profile.domain.export.ExportFileReader
import com.example.financetracker.feature.profile.domain.export.ExportFileWriter
import com.example.financetracker.feature.profile.domain.export.ExportFormat
import com.example.financetracker.feature.profile.domain.export.JsonBackupExporter
import com.example.financetracker.feature.profile.domain.export.JsonBackupImporter
import com.example.financetracker.feature.profile.domain.export.toEpochRange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Управляет параметрами экспорта (формат, период, разделитель), живыми счётчиками
 * и записью сформированного CSV/JSON-файла по выбранному пользователем SAF-URI.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DataExportViewModel(
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    private val appSettingsRepository: AppSettingsRepository,
    private val backupRestoreRepository: BackupRestoreRepository,
    private val fileWriter: ExportFileWriter,
    private val fileReader: ExportFileReader,
    private val csvExporter: CsvTransactionExporter = CsvTransactionExporter(),
    private val jsonExporter: JsonBackupExporter = JsonBackupExporter(),
    private val jsonImporter: JsonBackupImporter = JsonBackupImporter(),
    private val defaultDispatcher: CoroutineDispatcher,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private data class ExportSelection(
        val format: ExportFormat = ExportFormat.CSV,
        val periodPreset: CsvPeriodPreset = CsvPeriodPreset.ALL,
        val customStartDate: LocalDate,
        val customEndDate: LocalDate,
        val delimiter: CsvDelimiter = CsvDelimiter.SEMICOLON,
    )

    private val initialToday: LocalDate = LocalDate.now(clock)

    private val _selection = MutableStateFlow(
        ExportSelection(
            customStartDate = initialToday.withDayOfMonth(1),
            customEndDate = initialToday,
        )
    )
    private val _isExporting = MutableStateFlow(false)
    private val _isImporting = MutableStateFlow(false)
    private val _pendingImport = MutableStateFlow<Pair<BackupImportPreview, BackupRestoreSnapshot>?>(null)
    private val _event = MutableStateFlow<ExportEvent?>(null)

    private val csvCountFlow = _selection
        .map { sel ->
            sel.periodPreset.toEpochRange(
                customStartDate = sel.customStartDate,
                customEndDate = sel.customEndDate,
                today = LocalDate.now(clock),
                zoneId = clock.zone,
            )
        }
        .distinctUntilChanged()
        .flatMapLatest { range ->
            transactionRepository
                .observeActiveTransactionCountInRange(range.startMillis, range.endMillis)
                .catch { emit(0) }
        }

    private val jsonCountsFlow = combine(
        accountRepository.getAllAccounts().catch { emit(emptyList()) },
        categoryRepository.getAllCategories().catch { emit(emptyList()) },
        transactionRepository.observeActiveTransactionCount().catch { emit(0) },
    ) { accounts, categories, txCount ->
        Triple(accounts.size, categories.size, txCount)
    }

    private val operationFlagsFlow = combine(
        _isExporting,
        _isImporting,
        _pendingImport,
    ) { isExporting, isImporting, pending ->
        Triple(isExporting, isImporting, pending?.first)
    }

    val uiState: StateFlow<ExportUiState> = combine(
        _selection,
        csvCountFlow,
        jsonCountsFlow,
        operationFlagsFlow,
        _event,
    ) { selection, csvCount, (accountsCount, categoriesCount, txCount), (isExporting, isImporting, pendingPreview), event ->
        ExportUiState(
            format = selection.format,
            periodPreset = selection.periodPreset,
            customStartDate = selection.customStartDate,
            customEndDate = selection.customEndDate,
            delimiter = selection.delimiter,
            csvTransactionsCount = csvCount,
            jsonAccountsCount = accountsCount,
            jsonCategoriesCount = categoriesCount,
            jsonTransactionsCount = txCount,
            isExporting = isExporting,
            isImporting = isImporting,
            pendingImport = pendingPreview,
            event = event,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExportUiState(
            customStartDate = initialToday.withDayOfMonth(1),
            customEndDate = initialToday,
        ),
    )

    fun setFormat(format: ExportFormat) {
        _selection.update { it.copy(format = format) }
    }

    fun setPeriodPreset(preset: CsvPeriodPreset) {
        _selection.update { it.copy(periodPreset = preset) }
    }

    fun setCustomStartDate(date: LocalDate) {
        _selection.update { current ->
            val adjustedEnd = if (date.isAfter(current.customEndDate)) date else current.customEndDate
            current.copy(customStartDate = date, customEndDate = adjustedEnd)
        }
    }

    fun setCustomEndDate(date: LocalDate) {
        _selection.update { current ->
            val adjustedStart = if (date.isBefore(current.customStartDate)) date else current.customStartDate
            current.copy(customStartDate = adjustedStart, customEndDate = date)
        }
    }

    fun setDelimiter(delimiter: CsvDelimiter) {
        _selection.update { it.copy(delimiter = delimiter) }
    }

    fun buildSuggestedFileName(): String {
        val dateStamp = DateTimeFormatter.ISO_LOCAL_DATE.format(LocalDate.now(clock))
        return when (_selection.value.format) {
            ExportFormat.CSV -> "finance_tracker_$dateStamp.csv"
            ExportFormat.JSON -> "finance_tracker_backup_$dateStamp.json"
        }
    }

    fun exportToUri(targetUri: String, appVersionName: String) {
        if (_isExporting.value || _isImporting.value) return
        val selection = _selection.value

        viewModelScope.launch {
            _isExporting.value = true
            try {
                val activeAccounts = accountRepository.getAllAccounts().first()
                val deletedAccounts = accountRepository.getDeletedAccounts().first()
                val allAccounts = (activeAccounts + deletedAccounts).distinctBy { it.id }
                val categories = categoryRepository.getAllCategories().first()
                val settings = appSettingsRepository.observeSettings().catch { emit(AppSettings()) }.first()
                val exportedAt = clock.millis()

                val content = when (selection.format) {
                    ExportFormat.CSV -> {
                        val range = selection.periodPreset.toEpochRange(
                            customStartDate = selection.customStartDate,
                            customEndDate = selection.customEndDate,
                            today = LocalDate.now(clock),
                            zoneId = clock.zone,
                        )
                        val transactions = transactionRepository
                            .observeTransactionsInRange(range.startMillis, range.endMillis)
                            .first()
                        if (transactions.isEmpty()) {
                            _event.value = ExportEvent.EmptyData
                            return@launch
                        }
                        val bundle = ExportDataBundle(
                            accounts = allAccounts,
                            categories = categories,
                            transactions = transactions,
                            settings = settings,
                            appVersionName = appVersionName,
                            exportedAtEpochMillis = exportedAt,
                        )
                        withContext(defaultDispatcher) {
                            csvExporter.export(bundle, selection.delimiter, clock.zone)
                        }
                    }

                    ExportFormat.JSON -> {
                        val activeTx = transactionRepository
                            .observeTransactionsInRange(0L, Long.MAX_VALUE)
                            .first()
                        val deletedTx = transactionRepository.getDeletedTransactions().first()
                        val allTransactions = (activeTx + deletedTx).distinctBy { it.id }
                        val bundle = ExportDataBundle(
                            accounts = allAccounts,
                            categories = categories,
                            transactions = allTransactions,
                            settings = settings,
                            appVersionName = appVersionName,
                            exportedAtEpochMillis = exportedAt,
                        )
                        withContext(defaultDispatcher) {
                            jsonExporter.export(bundle)
                        }
                    }
                }

                fileWriter.writeText(targetUri, content)
                _event.value = ExportEvent.Success(selection.format)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("DataExportViewModel", "Failed to export data", e)
                _event.value = ExportEvent.Failed
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun prepareImportFromUri(sourceUri: String) {
        if (_isExporting.value || _isImporting.value) return

        viewModelScope.launch {
            _isImporting.value = true
            try {
                val rawJson = fileReader.readText(sourceUri)
                val parseResult = withContext(defaultDispatcher) {
                    jsonImporter.parse(rawJson)
                }
                when (parseResult) {
                    is BackupImportParseResult.Success -> {
                        _pendingImport.value = parseResult.preview to parseResult.snapshot
                    }

                    is BackupImportParseResult.Failure -> {
                        _event.value = ExportEvent.ImportFailed(parseResult.error)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: BackupFileTooLargeException) {
                _event.value = ExportEvent.ImportFailed(BackupImportError.FILE_TOO_LARGE)
            } catch (e: Exception) {
                Log.e("DataExportViewModel", "Failed to read backup file", e)
                _event.value = ExportEvent.ImportFailed(BackupImportError.READ_FAILED)
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun confirmImport() {
        val pending = _pendingImport.value ?: return
        if (_isExporting.value || _isImporting.value) return

        viewModelScope.launch {
            _isImporting.value = true
            try {
                backupRestoreRepository.restoreAll(pending.second)
                _pendingImport.value = null
                _event.value = ExportEvent.ImportSuccess
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("DataExportViewModel", "Failed to restore backup", e)
                _pendingImport.value = null
                _event.value = ExportEvent.ImportFailed(BackupImportError.RESTORE_FAILED)
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun cancelImport() {
        if (_isImporting.value) return
        _pendingImport.value = null
    }

    fun consumeEvent() {
        _event.value = null
    }
}