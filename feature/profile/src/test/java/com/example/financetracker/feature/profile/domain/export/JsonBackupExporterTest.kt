package com.example.financetracker.feature.profile.domain.export

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class JsonBackupExporterTest {

    private val exporter = JsonBackupExporter()
    private val json = Json { ignoreUnknownKeys = false }

    @Test
    fun export_serializesFullBackupWithMinorUnitsSettingsAndDeletedItems() {
        val exportedAt = Instant.parse("2026-12-28T12:00:00Z").toEpochMilli()
        val bundle = ExportDataBundle(
            accounts = listOf(
                Account(
                    id = "a1",
                    name = "Тинькофф",
                    balance = Money(150_250_75L),
                    currency = "RUB",
                    type = AccountType.CARD,
                    isDefault = true,
                    iconRes = "ic_bank_tbank",
                ),
                Account(
                    id = "a2",
                    name = "Старый",
                    balance = Money(-5_000_00L),
                    currency = "RUB",
                    type = AccountType.CASH,
                    isDeleted = true,
                    deletedAt = 1_700_000_000_000L,
                ),
            ),
            categories = listOf(
                Category(
                    id = "c1",
                    name = "Продукты",
                    type = CategoryType.EXPENSE,
                    iconRes = "ic_food",
                    budgetLimit = Money(20_000_00L),
                    isSystem = true,
                    isHidden = true,
                ),
                Category(
                    id = "c2",
                    name = "Зарплата",
                    type = CategoryType.INCOME,
                    iconRes = "ic_salary",
                    budgetLimit = null,
                ),
            ),
            transactions = listOf(
                Transaction(
                    id = "t1",
                    amount = Money(100_00L),
                    type = TransactionType.EXPENSE,
                    categoryId = "",
                    accountId = "a1",
                    dateTime = 1_000L,
                    note = "Кофе",
                    categoryNameSnapshot = "QA Books",
                    categoryIconResSnapshot = "ic_category_shopping",
                ),
                Transaction(
                    id = "t2",
                    amount = Money(250_50L),
                    type = TransactionType.TRANSFER,
                    categoryId = "c1",
                    accountId = "a1",
                    targetAccountId = "a2",
                    dateTime = 2_000L,
                    isDeleted = true,
                    deletedAt = 3_000L,
                    accountNameSnapshot = "Тинькофф",
                    targetAccountNameSnapshot = "Старый",
                ),
            ),
            settings = AppSettings(
                themeMode = AppThemeMode.DARK,
                hideBalanceOnLaunch = true,
            ),
            appVersionName = "0.7.0-beta.1",
            exportedAtEpochMillis = exportedAt,
        )

        val encoded = exporter.export(bundle)
        val decoded = json.decodeFromString<FinanceTrackerBackupDto>(encoded)

        assertEquals(1, decoded.backupVersion)
        assertEquals("0.7.0-beta.1", decoded.appVersion)
        assertEquals("2026-12-28T12:00:00Z", decoded.exportedAtIso)
        assertEquals(exportedAt, decoded.exportedAtEpochMillis)

        assertEquals("DARK", decoded.settings.themeMode)
        assertTrue(decoded.settings.hideBalanceOnLaunch)

        assertEquals(2, decoded.accounts.size)
        assertEquals(150_250_75L, decoded.accounts[0].balanceMinorUnits)
        assertTrue(decoded.accounts[1].isDeleted)
        assertEquals(1_700_000_000_000L, decoded.accounts[1].deletedAt)

        assertEquals(2, decoded.categories.size)
        assertEquals(20_000_00L, decoded.categories[0].budgetLimitMinorUnits)
        assertTrue(decoded.categories[0].isHidden)
        assertNull(decoded.categories[1].budgetLimitMinorUnits)

        assertEquals(2, decoded.transactions.size)
        // Сортировка от новых к старым
        assertEquals("t2", decoded.transactions[0].id)
        assertEquals(250_50L, decoded.transactions[0].amountMinorUnits)
        assertEquals("Старый", decoded.transactions[0].targetAccountNameSnapshot)
        assertEquals("t1", decoded.transactions[1].id)
        assertEquals("QA Books", decoded.transactions[1].categoryNameSnapshot)
        assertEquals("ic_category_shopping", decoded.transactions[1].categoryIconResSnapshot)
    }

    @Test
    fun export_emptyBundle_producesValidEmptyCollections() {
        val bundle = ExportDataBundle(
            accounts = emptyList(),
            categories = emptyList(),
            transactions = emptyList(),
            settings = AppSettings(),
            appVersionName = "0.7.0-beta.1",
            exportedAtEpochMillis = 0L,
        )

        val decoded = json.decodeFromString<FinanceTrackerBackupDto>(exporter.export(bundle))

        assertEquals(1, decoded.backupVersion)
        assertEquals("SYSTEM", decoded.settings.themeMode)
        assertTrue(decoded.accounts.isEmpty())
        assertTrue(decoded.categories.isEmpty())
        assertTrue(decoded.transactions.isEmpty())
    }
}
