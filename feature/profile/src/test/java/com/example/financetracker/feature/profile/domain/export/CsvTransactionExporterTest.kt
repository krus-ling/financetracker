package com.example.financetracker.feature.profile.domain.export

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class CsvTransactionExporterTest {

    private val exporter = CsvTransactionExporter()
    private val utc = ZoneOffset.UTC

    private fun epochAt(dateTimeIso: String): Long = Instant.parse(dateTimeIso).toEpochMilli()

    private fun buildBundle(
        accounts: List<Account> = emptyList(),
        categories: List<Category> = emptyList(),
        transactions: List<Transaction> = emptyList(),
    ) = ExportDataBundle(
        accounts = accounts,
        categories = categories,
        transactions = transactions,
        settings = AppSettings(),
        appVersionName = "0.7.0-beta.1",
        exportedAtEpochMillis = epochAt("2026-12-28T12:00:00Z"),
    )

    @Test
    fun export_semicolon_includesBomHeadersCrlfAndFormatsAmountsWithComma() {
        val bundle = buildBundle(
            accounts = listOf(Account(id = "a1", name = "Карта", balance = Money.ofMajor(1000), currency = "RUB")),
            categories = listOf(Category(id = "c1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_food")),
            transactions = listOf(
                Transaction(
                    id = "t1",
                    amount = Money(125_50L),
                    type = TransactionType.EXPENSE,
                    categoryId = "c1",
                    accountId = "a1",
                    dateTime = epochAt("2026-12-27T09:15:00Z"),
                    note = "Молоко",
                ),
                Transaction(
                    id = "t2",
                    amount = Money.ofMajor(500),
                    type = TransactionType.INCOME,
                    categoryId = "c1",
                    accountId = "a1",
                    dateTime = epochAt("2026-12-28T10:30:00Z"),
                    note = null,
                ),
            ),
        )

        val csv = exporter.export(bundle, CsvDelimiter.SEMICOLON, zoneId = utc)

        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotEmpty() }
        assertEquals(3, lines.size)
        assertEquals("Дата;Время;Тип;Сумма;Валюта;Категория;Счёт;Счёт получения;Заметка", lines[0])
        // Сортировка от новых к старым
        assertEquals("2026-12-28;10:30;Доход;500;RUB;Продукты;Карта;;", lines[1])
        assertEquals("2026-12-27;09:15;Расход;125,50;RUB;Продукты;Карта;;Молоко", lines[2])
    }

    @Test
    fun export_comma_usesDotAsDecimalSeparatorAndEscapesRfc4180AndFormulas() {
        val bundle = buildBundle(
            accounts = listOf(Account(id = "a1", name = "Main, \"Card\"", balance = Money.ZERO, currency = "RUB")),
            categories = listOf(Category(id = "c1", name = "=SUM(A1)", type = CategoryType.EXPENSE, iconRes = "ic")),
            transactions = listOf(
                Transaction(
                    id = "t1",
                    amount = Money(99_05L),
                    type = TransactionType.EXPENSE,
                    categoryId = "c1",
                    accountId = "a1",
                    dateTime = epochAt("2026-12-20T08:00:00Z"),
                    note = "Line1\nLine2",
                ),
                Transaction(
                    id = "t2",
                    amount = Money.ofMajor(10),
                    type = TransactionType.EXPENSE,
                    categoryId = "c1",
                    accountId = "a1",
                    dateTime = epochAt("2026-12-19T08:00:00Z"),
                    note = "+100",
                ),
                Transaction(
                    id = "t3",
                    amount = Money.ofMajor(20),
                    type = TransactionType.EXPENSE,
                    categoryId = "c1",
                    accountId = "a1",
                    dateTime = epochAt("2026-12-18T08:00:00Z"),
                    note = "-50",
                ),
                Transaction(
                    id = "t4",
                    amount = Money.ofMajor(30),
                    type = TransactionType.EXPENSE,
                    categoryId = "c1",
                    accountId = "a1",
                    dateTime = epochAt("2026-12-17T08:00:00Z"),
                    note = "@cmd",
                ),
            ),
        )

        val csv = exporter.export(bundle, CsvDelimiter.COMMA, zoneId = utc)
        val body = csv.removePrefix("\uFEFF")

        assertTrue(body.contains("2026-12-20,08:00,Расход,99.05,RUB,'=SUM(A1),\"Main, \"\"Card\"\"\",,\"Line1\nLine2\"\r\n"))
        assertTrue(body.contains(",'+100\r\n"))
        assertTrue(body.contains(",'-50\r\n"))
        assertTrue(body.contains(",'@cmd\r\n"))
    }

    @Test
    fun export_transferAndDeletedAccountSnapshots_usesSnapshotsAndFallbacks() {
        val bundle = buildBundle(
            accounts = listOf(Account(id = "a1", name = "Сбер", balance = Money.ZERO)),
            categories = listOf(Category(id = "c1", name = "Игнор", type = CategoryType.EXPENSE, iconRes = "ic")),
            transactions = listOf(
                Transaction(
                    id = "t1",
                    amount = Money.ofMajor(1000),
                    type = TransactionType.TRANSFER,
                    categoryId = "c1",
                    accountId = null,
                    targetAccountId = null,
                    dateTime = epochAt("2026-12-25T15:00:00Z"),
                    accountNameSnapshot = "Старая карта",
                    targetAccountNameSnapshot = "Накопительный",
                ),
                Transaction(
                    id = "t2",
                    amount = Money.ofMajor(200),
                    type = TransactionType.TRANSFER,
                    categoryId = "c1",
                    accountId = "a1",
                    targetAccountId = null,
                    dateTime = epochAt("2026-12-24T15:00:00Z"),
                    targetAccountNameSnapshot = "   ",
                ),
                Transaction(
                    id = "t3",
                    amount = Money.ofMajor(350),
                    type = TransactionType.EXPENSE,
                    categoryId = "",
                    accountId = "a1",
                    dateTime = epochAt("2026-12-23T15:00:00Z"),
                    categoryNameSnapshot = "QA Books",
                    categoryIconResSnapshot = "ic_category_shopping",
                ),
            ),
        )

        val lines = exporter.export(bundle, CsvDelimiter.SEMICOLON, zoneId = utc)
            .removePrefix("\uFEFF")
            .split("\r\n")
            .filter { it.isNotEmpty() }

        assertEquals("2026-12-25;15:00;Перевод;1000;RUB;;Старая карта;Накопительный;", lines[1])
        assertEquals("2026-12-24;15:00;Перевод;200;RUB;;Сбер;Удалённый счёт;", lines[2])
        assertEquals("2026-12-23;15:00;Расход;350;RUB;QA Books;Сбер;;", lines[3])
    }

    @Test
    fun periodPresetToEpochRange_computesExactHalfOpenBoundsAndSwapsInvertedCustomDates() {
        val today = LocalDate.of(2026, 12, 28)

        val all = CsvPeriodPreset.ALL.toEpochRange(today, today, today, utc)
        assertEquals(0L, all.startMillis)
        assertEquals(Long.MAX_VALUE, all.endMillis)

        val currentMonth = CsvPeriodPreset.CURRENT_MONTH.toEpochRange(today, today, today, utc)
        assertEquals(epochAt("2026-12-01T00:00:00Z"), currentMonth.startMillis)
        assertEquals(epochAt("2027-01-01T00:00:00Z"), currentMonth.endMillis)

        val prevMonth = CsvPeriodPreset.PREVIOUS_MONTH.toEpochRange(today, today, today, utc)
        assertEquals(epochAt("2026-11-01T00:00:00Z"), prevMonth.startMillis)
        assertEquals(epochAt("2026-12-01T00:00:00Z"), prevMonth.endMillis)

        val year = CsvPeriodPreset.CURRENT_YEAR.toEpochRange(today, today, today, utc)
        assertEquals(epochAt("2026-01-01T00:00:00Z"), year.startMillis)
        assertEquals(epochAt("2027-01-01T00:00:00Z"), year.endMillis)

        val invertedCustom = CsvPeriodPreset.CUSTOM.toEpochRange(
            customStartDate = LocalDate.of(2026, 12, 20),
            customEndDate = LocalDate.of(2026, 12, 10),
            today = today,
            zoneId = utc,
        )
        assertEquals(epochAt("2026-12-10T00:00:00Z"), invertedCustom.startMillis)
        assertEquals(epochAt("2026-12-21T00:00:00Z"), invertedCustom.endMillis)
    }
}
