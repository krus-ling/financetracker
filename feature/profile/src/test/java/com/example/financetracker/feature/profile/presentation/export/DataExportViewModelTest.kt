package com.example.financetracker.feature.profile.presentation.export

import app.cash.turbine.test
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.BackupRestoreSnapshot
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.model.repository.BackupRestoreRepository
import com.example.financetracker.feature.profile.domain.export.BackupFileTooLargeException
import com.example.financetracker.feature.profile.domain.export.BackupImportError
import com.example.financetracker.feature.profile.domain.export.CsvPeriodPreset
import com.example.financetracker.feature.profile.domain.export.ExportFileReader
import com.example.financetracker.feature.profile.domain.export.ExportFileWriter
import com.example.financetracker.feature.profile.domain.export.ExportFormat
import com.example.financetracker.feature.profile.domain.export.FinanceTrackerBackupDto
import com.example.financetracker.feature.profile.testing.FakeAccountRepository
import com.example.financetracker.feature.profile.testing.FakeAppSettingsRepository
import com.example.financetracker.feature.profile.testing.FakeCategoryRepository
import com.example.financetracker.feature.profile.testing.FakeTransactionRepository
import com.example.financetracker.feature.profile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class DataExportViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeExportFileWriter : ExportFileWriter {
        var lastUri: String? = null
        var lastContent: String? = null
        var writeCalls: Int = 0
        var exceptionToThrow: Throwable? = null

        override suspend fun writeText(targetUri: String, content: String) {
            exceptionToThrow?.let { throw it }
            writeCalls++
            lastUri = targetUri
            lastContent = content
        }
    }

    private class FakeExportFileReader : ExportFileReader {
        var contentToReturn: String = ""
        var exceptionToThrow: Throwable? = null

        override suspend fun readText(sourceUri: String, maxBytes: Long): String {
            exceptionToThrow?.let { throw it }
            return contentToReturn
        }
    }

    private class FakeBackupRestoreRepository : BackupRestoreRepository {
        var restoredSnapshot: BackupRestoreSnapshot? = null
        var restoreCalls: Int = 0
        var exceptionToThrow: Throwable? = null

        override suspend fun restoreAll(snapshot: BackupRestoreSnapshot) {
            exceptionToThrow?.let { throw it }
            restoreCalls++
            restoredSnapshot = snapshot
        }
    }

    private val fixedClock = Clock.fixed(
        Instant.parse("2026-12-28T12:00:00Z"),
        ZoneOffset.UTC,
    )

    private lateinit var accountRepository: FakeAccountRepository
    private lateinit var categoryRepository: FakeCategoryRepository
    private lateinit var transactionRepository: FakeTransactionRepository
    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var backupRestoreRepository: FakeBackupRestoreRepository
    private lateinit var fileWriter: FakeExportFileWriter
    private lateinit var fileReader: FakeExportFileReader

    @Before
    fun setUp() {
        accountRepository = FakeAccountRepository()
        categoryRepository = FakeCategoryRepository()
        transactionRepository = FakeTransactionRepository()
        appSettingsRepository = FakeAppSettingsRepository()
        backupRestoreRepository = FakeBackupRestoreRepository()
        fileWriter = FakeExportFileWriter()
        fileReader = FakeExportFileReader()
    }

    private fun createViewModel() = DataExportViewModel(
        accountRepository = accountRepository,
        categoryRepository = categoryRepository,
        transactionRepository = transactionRepository,
        appSettingsRepository = appSettingsRepository,
        backupRestoreRepository = backupRestoreRepository,
        fileWriter = fileWriter,
        fileReader = fileReader,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
        clock = fixedClock,
    )

    private fun epochAt(iso: String): Long = Instant.parse(iso).toEpochMilli()

    private fun seedSampleData() {
        accountRepository.setAccounts(
            listOf(Account(id = "a1", name = "Основной", balance = Money.ofMajor(10_000)))
        )
        accountRepository.setDeletedAccounts(
            listOf(Account(id = "a_del", name = "Удалённый", balance = Money.ZERO, isDeleted = true))
        )
        categoryRepository.setCategories(
            listOf(Category(id = "c1", name = "Еда", type = CategoryType.EXPENSE, iconRes = "ic_food"))
        )
        transactionRepository.setTransactions(
            listOf(
                Transaction(
                    id = "t_dec",
                    amount = Money.ofMajor(500),
                    type = TransactionType.EXPENSE,
                    categoryId = "c1",
                    accountId = "a1",
                    dateTime = epochAt("2026-12-15T10:00:00Z"),
                ),
                Transaction(
                    id = "t_nov",
                    amount = Money.ofMajor(700),
                    type = TransactionType.EXPENSE,
                    categoryId = "c1",
                    accountId = "a1",
                    dateTime = epochAt("2026-11-20T10:00:00Z"),
                ),
            )
        )
        transactionRepository.setDeletedTransactions(
            listOf(
                Transaction(
                    id = "t_del",
                    amount = Money.ofMajor(100),
                    type = TransactionType.EXPENSE,
                    categoryId = "c1",
                    accountId = "a_del",
                    dateTime = epochAt("2026-10-05T10:00:00Z"),
                    isDeleted = true,
                    deletedAt = epochAt("2026-10-06T10:00:00Z"),
                )
            )
        )
    }

    @Test
    fun switchingPeriodPresets_updatesCsvCountAndCanExport() = runTest(mainDispatcherRule.testDispatcher) {
        seedSampleData()
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()
            assertEquals(2, expectMostRecentItem().csvTransactionsCount)

            viewModel.setPeriodPreset(CsvPeriodPreset.CURRENT_MONTH)
            advanceUntilIdle()
            assertEquals(1, expectMostRecentItem().csvTransactionsCount)

            viewModel.setPeriodPreset(CsvPeriodPreset.PREVIOUS_MONTH)
            advanceUntilIdle()
            assertEquals(1, expectMostRecentItem().csvTransactionsCount)

            viewModel.setPeriodPreset(CsvPeriodPreset.CUSTOM)
            viewModel.setCustomStartDate(LocalDate.of(2026, 1, 1))
            viewModel.setCustomEndDate(LocalDate.of(2026, 1, 10))
            advanceUntilIdle()
            val emptyCsvState = expectMostRecentItem()
            assertEquals(0, emptyCsvState.csvTransactionsCount)
            assertFalse(emptyCsvState.canExport)

            viewModel.setFormat(ExportFormat.JSON)
            advanceUntilIdle()
            assertTrue(expectMostRecentItem().canExport)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun setCustomDates_autoAlignsRangeWhenBoundsCross() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.setCustomStartDate(LocalDate.of(2026, 12, 10))
            viewModel.setCustomEndDate(LocalDate.of(2026, 12, 20))
            advanceUntilIdle()

            viewModel.setCustomStartDate(LocalDate.of(2026, 12, 25))
            advanceUntilIdle()
            val afterStart = expectMostRecentItem()
            assertEquals(LocalDate.of(2026, 12, 25), afterStart.customStartDate)
            assertEquals(LocalDate.of(2026, 12, 25), afterStart.customEndDate)

            viewModel.setCustomEndDate(LocalDate.of(2026, 12, 5))
            advanceUntilIdle()
            val afterEnd = expectMostRecentItem()
            assertEquals(LocalDate.of(2026, 12, 5), afterEnd.customStartDate)
            assertEquals(LocalDate.of(2026, 12, 5), afterEnd.customEndDate)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun buildSuggestedFileName_matchesSelectedFormatAndDate() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()
        assertEquals("finance_tracker_2026-12-28.csv", viewModel.buildSuggestedFileName())

        viewModel.setFormat(ExportFormat.JSON)
        assertEquals("finance_tracker_backup_2026-12-28.json", viewModel.buildSuggestedFileName())
    }

    @Test
    fun exportToUri_csv_writesFileAndEmitsSuccessThenClears() = runTest(mainDispatcherRule.testDispatcher) {
        seedSampleData()
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.exportToUri("content://test/export.csv", "0.7.0-beta.1")
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertFalse(state.isExporting)
            assertEquals(ExportEvent.Success(ExportFormat.CSV), state.event)
            assertEquals(1, fileWriter.writeCalls)
            assertEquals("content://test/export.csv", fileWriter.lastUri)
            assertNotNull(fileWriter.lastContent)
            assertTrue(fileWriter.lastContent!!.startsWith("\uFEFF"))

            viewModel.consumeEvent()
            advanceUntilIdle()
            assertNull(expectMostRecentItem().event)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun exportToUri_json_includesActiveAndDeletedItemsWithoutDuplicates() = runTest(mainDispatcherRule.testDispatcher) {
        seedSampleData()
        appSettingsRepository.setThemeMode(AppThemeMode.DARK)
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.setFormat(ExportFormat.JSON)
            viewModel.exportToUri("content://test/backup.json", "0.7.0-beta.1")
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertEquals(ExportEvent.Success(ExportFormat.JSON), state.event)
            assertEquals(1, fileWriter.writeCalls)

            val decoded = Json.decodeFromString<FinanceTrackerBackupDto>(fileWriter.lastContent!!)
            assertEquals("DARK", decoded.settings.themeMode)
            assertEquals(2, decoded.accounts.size)
            assertEquals(3, decoded.transactions.size)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun exportToUri_emptyCsvRange_emitsEmptyDataWithoutWriting() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.exportToUri("content://test/empty.csv", "0.7.0-beta.1")
            advanceUntilIdle()

            assertEquals(ExportEvent.EmptyData, expectMostRecentItem().event)
            assertEquals(0, fileWriter.writeCalls)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun exportToUri_writerThrowsIOException_emitsFailedAndStopsExporting() = runTest(mainDispatcherRule.testDispatcher) {
        seedSampleData()
        fileWriter.exceptionToThrow = IOException("Disk full")
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.exportToUri("content://test/fail.csv", "0.7.0-beta.1")
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertFalse(state.isExporting)
            assertEquals(ExportEvent.Failed, state.event)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun prepareAndConfirmImport_validBackup_showsPreviewThenRestoresSnapshot() = runTest(mainDispatcherRule.testDispatcher) {
        fileReader.contentToReturn = """
            {
              "backupVersion": 1,
              "appVersion": "0.7.0-beta.1",
              "exportedAtIso": "2026-12-28T10:00:00Z",
              "exportedAtEpochMillis": 1766916000000,
              "settings": {
                "themeMode": "DARK",
                "hideBalanceOnLaunch": true,
                "quickAddDefaultMode": "FAST_TEXT",
                "quickAddLongPressVoice": false,
                "userName": "Егор"
              },
              "accounts": [
                {
                  "id": "1",
                  "name": "Основной",
                  "balanceMinorUnits": 50000,
                  "currency": "RUB",
                  "type": "CARD",
                  "isDefault": true,
                  "isDeleted": false,
                  "deletedAt": null,
                  "iconRes": null
                }
              ],
              "categories": [
                {
                  "id": "2",
                  "name": "Еда",
                  "type": "EXPENSE",
                  "iconRes": "ic_food",
                  "budgetLimitMinorUnits": 100000,
                  "isSystem": false,
                  "isHidden": false
                }
              ],
              "transactions": [
                {
                  "id": "3",
                  "amountMinorUnits": 12000,
                  "type": "EXPENSE",
                  "categoryId": "2",
                  "accountId": "1",
                  "targetAccountId": null,
                  "dateTimeEpochMillis": 1766915000000,
                  "note": "Обед",
                  "isDeleted": false,
                  "deletedAt": null,
                  "accountNameSnapshot": "Основной",
                  "targetAccountNameSnapshot": null
                }
              ]
            }
        """.trimIndent()
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.prepareImportFromUri("content://test/backup.json")
            advanceUntilIdle()

            val previewState = expectMostRecentItem()
            assertFalse(previewState.isImporting)
            val preview = previewState.pendingImport
            assertNotNull(preview)
            assertEquals(1, preview!!.accountsCount)
            assertEquals(1, preview.categoriesCount)
            assertEquals(1, preview.transactionsCount)
            assertEquals(0, backupRestoreRepository.restoreCalls)

            viewModel.confirmImport()
            advanceUntilIdle()

            val doneState = expectMostRecentItem()
            assertFalse(doneState.isImporting)
            assertNull(doneState.pendingImport)
            assertEquals(ExportEvent.ImportSuccess, doneState.event)
            assertEquals(1, backupRestoreRepository.restoreCalls)
            assertEquals("Егор", backupRestoreRepository.restoredSnapshot?.userName)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun prepareImport_cancelClearsPendingPreviewWithoutRestoring() = runTest(mainDispatcherRule.testDispatcher) {
        fileReader.contentToReturn = """
            {
              "backupVersion": 1,
              "appVersion": "0.7.0",
              "exportedAtIso": "2026-12-28T10:00:00Z",
              "exportedAtEpochMillis": 1766916000000,
              "settings": { "themeMode": "SYSTEM", "hideBalanceOnLaunch": false },
              "accounts": [],
              "categories": [],
              "transactions": []
            }
        """.trimIndent()
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.prepareImportFromUri("content://test/backup.json")
            advanceUntilIdle()
            assertNotNull(expectMostRecentItem().pendingImport)

            viewModel.cancelImport()
            advanceUntilIdle()
            assertNull(expectMostRecentItem().pendingImport)
            assertEquals(0, backupRestoreRepository.restoreCalls)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun prepareImport_errorsEmitTypedImportFailedEvents() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()

            fileReader.exceptionToThrow = BackupFileTooLargeException(15L * 1024L * 1024L)
            viewModel.prepareImportFromUri("content://test/huge.json")
            advanceUntilIdle()
            assertEquals(
                ExportEvent.ImportFailed(BackupImportError.FILE_TOO_LARGE),
                expectMostRecentItem().event,
            )
            viewModel.consumeEvent()

            fileReader.exceptionToThrow = null
            fileReader.contentToReturn = "{broken"
            viewModel.prepareImportFromUri("content://test/broken.json")
            advanceUntilIdle()
            assertEquals(
                ExportEvent.ImportFailed(BackupImportError.INVALID_FORMAT),
                expectMostRecentItem().event,
            )
            viewModel.consumeEvent()

            fileReader.exceptionToThrow = IOException("Cannot read")
            viewModel.prepareImportFromUri("content://test/missing.json")
            advanceUntilIdle()
            assertEquals(
                ExportEvent.ImportFailed(BackupImportError.READ_FAILED),
                expectMostRecentItem().event,
            )

            cancelAndIgnoreRemainingEvents()
        }
    }
}
