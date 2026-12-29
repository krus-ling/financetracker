package com.example.financetracker.feature.profile.domain.export

import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/**
 * Формирует CSV-таблицу активных операций (UTF-8 с BOM, RFC 4180, защита от Formula Injection).
 */
class CsvTransactionExporter {

    fun export(
        bundle: ExportDataBundle,
        delimiter: CsvDelimiter,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val accountsById = bundle.accounts.associateBy { it.id }
        val categoriesById = bundle.categories.associateBy { it.id }
        val sep = delimiter.char

        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.append(HEADERS.joinToString(sep.toString())).append(CRLF)

        val sortedTransactions = bundle.transactions.sortedByDescending { it.dateTime }
        for (tx in sortedTransactions) {
            val zonedDateTime = Instant.ofEpochMilli(tx.dateTime).atZone(zoneId)
            val sourceAccount = tx.accountId?.let { accountsById[it] }
            val targetAccount = tx.targetAccountId?.let { accountsById[it] }

            val dateStr = DATE_FORMATTER.format(zonedDateTime)
            val timeStr = TIME_FORMATTER.format(zonedDateTime)
            val typeStr = when (tx.type) {
                TransactionType.EXPENSE -> "Расход"
                TransactionType.INCOME -> "Доход"
                TransactionType.TRANSFER -> "Перевод"
            }
            val amountStr = formatAmount(tx.amount, delimiter.decimalSeparator)
            val currencyStr = sourceAccount?.currency ?: DEFAULT_CURRENCY
            val categoryStr = if (tx.type == TransactionType.TRANSFER) {
                ""
            } else {
                categoriesById[tx.categoryId]?.name ?: tx.categoryNameSnapshot.orEmpty()
            }
            val accountStr = sourceAccount?.name
                ?: tx.accountNameSnapshot?.takeIf { it.isNotBlank() }
                ?: DELETED_ACCOUNT_FALLBACK
            val targetAccountStr = if (tx.type == TransactionType.TRANSFER) {
                targetAccount?.name
                    ?: tx.targetAccountNameSnapshot?.takeIf { it.isNotBlank() }
                    ?: DELETED_ACCOUNT_FALLBACK
            } else {
                ""
            }
            val noteStr = tx.note.orEmpty()

            val cells = listOf(
                escapeCell(dateStr, sep, sanitizeFormula = false),
                escapeCell(timeStr, sep, sanitizeFormula = false),
                escapeCell(typeStr, sep, sanitizeFormula = false),
                escapeCell(amountStr, sep, sanitizeFormula = false),
                escapeCell(currencyStr, sep, sanitizeFormula = false),
                escapeCell(categoryStr, sep, sanitizeFormula = true),
                escapeCell(accountStr, sep, sanitizeFormula = true),
                escapeCell(targetAccountStr, sep, sanitizeFormula = true),
                escapeCell(noteStr, sep, sanitizeFormula = true),
            )
            sb.append(cells.joinToString(sep.toString())).append(CRLF)
        }
        return sb.toString()
    }

    private fun formatAmount(amount: Money, decimalSeparator: Char): String {
        val minor = amount.minorUnits
        val sign = if (minor < 0L) "-" else ""
        val absMajor = abs(minor / Money.MINOR_FACTOR)
        val absMinor = abs(minor % Money.MINOR_FACTOR)
        return if (absMinor == 0L) {
            "$sign$absMajor"
        } else {
            "$sign$absMajor$decimalSeparator${absMinor.toString().padStart(2, '0')}"
        }
    }

    private fun escapeCell(raw: String, delimiter: Char, sanitizeFormula: Boolean): String {
        val safe = if (sanitizeFormula && raw.isNotEmpty() && raw.first() in FORMULA_PREFIXES) {
            "'$raw"
        } else {
            raw
        }
        val needsQuotes = safe.indexOf(delimiter) >= 0 ||
                safe.indexOf('"') >= 0 ||
                safe.indexOf('\n') >= 0 ||
                safe.indexOf('\r') >= 0
        return if (needsQuotes) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }

    private companion object {
        const val UTF8_BOM = '\uFEFF'
        const val CRLF = "\r\n"
        const val DEFAULT_CURRENCY = "RUB"
        const val DELETED_ACCOUNT_FALLBACK = "Удалённый счёт"
        val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')
        val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        val HEADERS = listOf(
            "Дата",
            "Время",
            "Тип",
            "Сумма",
            "Валюта",
            "Категория",
            "Счёт",
            "Счёт получения",
            "Заметка",
        )
    }
}