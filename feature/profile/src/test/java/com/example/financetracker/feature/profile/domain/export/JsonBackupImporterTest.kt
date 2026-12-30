package com.example.financetracker.feature.profile.domain.export

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonBackupImporterTest {

    private val exporter = JsonBackupExporter()
    private val importer = JsonBackupImporter()

    private fun sampleBundle() = ExportDataBundle(
        accounts = listOf(
            Account(
                id = "1",
                name = "Основной",
                balance = Money(125_050L),
                currency = "RUB",
                type = AccountType.CARD,
                isDefault = true,
            ),
            Account(
                id = "2",
                name = "Накопления",
                balance = Money(500_000L),
                currency = "RUB",
                type = AccountType.SAVINGS,
                isDefault = false,
            ),
        ),
        categories = listOf(
            Category(
                id = "10",
                name = "Продукты",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_groceries",
                budgetLimit = Money.ofMajor(15_000),
                isSystem = true,
                isHidden = false,
            ),
        ),
        transactions = listOf(
            Transaction(
                id = "100",
                amount = Money(45_000L),
                type = TransactionType.EXPENSE,
                categoryId = "10",
                accountId = "1",
                dateTime = 1_767_000_000_000L,
                note = "Супермаркет",
            ),
            Transaction(
                id = "101",
                amount = Money(100_000L),
                type = TransactionType.TRANSFER,
                categoryId = "",
                accountId = "1",
                targetAccountId = "2",
                dateTime = 1_767_000_100_000L,
            ),
        ),
        settings = AppSettings(
            themeMode = AppThemeMode.DARK,
            hideBalanceOnLaunch = true,
            quickAddDefaultMode = QuickAddDefaultMode.FAST_TEXT,
            quickAddLongPressVoice = false,
            userName = "Егор",
        ),
        appVersionName = "0.7.0-beta.1",
        exportedAtEpochMillis = 1_767_000_200_000L,
    )

    @Test
    fun parse_roundTripExportedBackup_restoresAllFields() {
        val rawJson = exporter.export(sampleBundle())
        val result = importer.parse(rawJson)

        assertTrue(result is BackupImportParseResult.Success)
        val success = result as BackupImportParseResult.Success
        assertEquals(2, success.preview.accountsCount)
        assertEquals(1, success.preview.categoriesCount)
        assertEquals(2, success.preview.transactionsCount)
        assertEquals("0.7.0-beta.1", success.preview.appVersion)
        assertEquals(AppThemeMode.DARK, success.snapshot.themeMode)
        assertEquals(true, success.snapshot.hideBalanceOnLaunch)
        assertEquals(QuickAddDefaultMode.FAST_TEXT, success.snapshot.quickAddDefaultMode)
        assertEquals(false, success.snapshot.quickAddLongPressVoice)
        assertEquals("Егор", success.snapshot.userName)
        assertEquals(Money.ofMajor(15_000), success.snapshot.categories.single().budgetLimit)
        assertEquals(2, success.snapshot.transactions.size)
    }

    @Test
    fun parse_legacyV1WithoutExtendedSettings_succeedsWithNullDefaults() {
        val legacyJson = """
            {
              "backupVersion": 1,
              "appVersion": "0.6.0",
              "exportedAtIso": "2026-12-01T10:00:00Z",
              "exportedAtEpochMillis": 1764583200000,
              "settings": {
                "themeMode": "SYSTEM",
                "hideBalanceOnLaunch": false
              },
              "accounts": [],
              "categories": [],
              "transactions": []
            }
        """.trimIndent()

        val result = importer.parse(legacyJson)
        assertTrue(result is BackupImportParseResult.Success)
        val success = result as BackupImportParseResult.Success
        assertEquals(AppThemeMode.SYSTEM, success.snapshot.themeMode)
        assertNull(success.snapshot.quickAddDefaultMode)
        assertNull(success.snapshot.quickAddLongPressVoice)
        assertNull(success.snapshot.userName)
    }

    @Test
    fun parse_invalidJsonSyntax_returnsInvalidFormat() {
        val result = importer.parse("{not valid json")
        assertEquals(
            BackupImportParseResult.Failure(BackupImportError.INVALID_FORMAT),
            result,
        )
    }

    @Test
    fun parse_unsupportedBackupVersion_returnsUnsupportedVersion() {
        val rawJson = exporter.export(sampleBundle()).replace("\"backupVersion\": 1", "\"backupVersion\": 99")
        val result = importer.parse(rawJson)
        assertEquals(
            BackupImportParseResult.Failure(BackupImportError.UNSUPPORTED_VERSION),
            result,
        )
    }

    @Test
    fun parse_brokenCategoryForeignKey_returnsInvalidData() {
        val rawJson = exporter.export(sampleBundle()).replace("\"categoryId\": \"10\"", "\"categoryId\": \"999\"")
        val result = importer.parse(rawJson)
        assertEquals(
            BackupImportParseResult.Failure(BackupImportError.INVALID_DATA),
            result,
        )
    }

    @Test
    fun parse_brokenAccountForeignKey_returnsInvalidData() {
        val rawJson = exporter.export(sampleBundle()).replace("\"targetAccountId\": \"2\"", "\"targetAccountId\": \"888\"")
        val result = importer.parse(rawJson)
        assertEquals(
            BackupImportParseResult.Failure(BackupImportError.INVALID_DATA),
            result,
        )
    }

    @Test
    fun parse_duplicateAccountIds_returnsInvalidData() {
        val rawJson = exporter.export(sampleBundle()).replace("\"id\": \"2\"", "\"id\": \"1\"")
        val result = importer.parse(rawJson)
        assertEquals(
            BackupImportParseResult.Failure(BackupImportError.INVALID_DATA),
            result,
        )
    }

    @Test
    fun parse_negativeOrOverflowingTransactionAmount_returnsInvalidData() {
        val negativeJson = exporter.export(sampleBundle()).replace("\"amountMinorUnits\": 45000", "\"amountMinorUnits\": -100")
        assertEquals(
            BackupImportParseResult.Failure(BackupImportError.INVALID_DATA),
            importer.parse(negativeJson),
        )

        val overflowJson = exporter.export(sampleBundle()).replace(
            "\"amountMinorUnits\": 45000",
            "\"amountMinorUnits\": ${JsonBackupImporter.MAX_BACKUP_AMOUNT_MINOR_UNITS + 1L}",
        )
        assertEquals(
            BackupImportParseResult.Failure(BackupImportError.INVALID_DATA),
            importer.parse(overflowJson),
        )
    }
}
