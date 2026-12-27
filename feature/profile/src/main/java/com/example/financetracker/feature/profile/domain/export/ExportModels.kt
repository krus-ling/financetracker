package com.example.financetracker.feature.profile.domain.export

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Transaction
import java.time.LocalDate
import java.time.ZoneId

/** Формат экспортируемого файла. */
enum class ExportFormat { CSV, JSON }

/** Пресет периода выгрузки операций в CSV. */
enum class CsvPeriodPreset {
    ALL,
    CURRENT_MONTH,
    PREVIOUS_MONTH,
    CURRENT_YEAR,
    CUSTOM,
}

/** Разделитель колонок CSV и совместимый десятичный разделитель суммы. */
enum class CsvDelimiter(
    val char: Char,
    val decimalSeparator: Char,
) {
    SEMICOLON(';', ','),
    COMMA(',', '.'),
}

/** Полуинтервал дат `[startMillis, endMillis)` для фильтрации операций. */
data class ExportPeriodRange(
    val startMillis: Long,
    val endMillis: Long,
)

/** Снимок данных для генерации CSV или JSON-бэкапа. */
data class ExportDataBundle(
    val accounts: List<Account>,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val settings: AppSettings,
    val appVersionName: String,
    val exportedAtEpochMillis: Long,
)

/** Вычисляет полуинтервал `[startMillis, endMillis)` для выбранного пресета периода. */
fun CsvPeriodPreset.toEpochRange(
    customStartDate: LocalDate,
    customEndDate: LocalDate,
    today: LocalDate,
    zoneId: ZoneId,
): ExportPeriodRange {
    fun LocalDate.startOfDayMillis(): Long =
        atStartOfDay(zoneId).toInstant().toEpochMilli()

    return when (this) {
        CsvPeriodPreset.ALL -> ExportPeriodRange(0L, Long.MAX_VALUE)
        CsvPeriodPreset.CURRENT_MONTH -> {
            val firstDay = today.withDayOfMonth(1)
            ExportPeriodRange(firstDay.startOfDayMillis(), firstDay.plusMonths(1).startOfDayMillis())
        }
        CsvPeriodPreset.PREVIOUS_MONTH -> {
            val firstDay = today.withDayOfMonth(1)
            ExportPeriodRange(firstDay.minusMonths(1).startOfDayMillis(), firstDay.startOfDayMillis())
        }
        CsvPeriodPreset.CURRENT_YEAR -> {
            val firstDay = LocalDate.of(today.year, 1, 1)
            ExportPeriodRange(firstDay.startOfDayMillis(), firstDay.plusYears(1).startOfDayMillis())
        }
        CsvPeriodPreset.CUSTOM -> {
            val start = minOf(customStartDate, customEndDate)
            val endExclusive = maxOf(customStartDate, customEndDate).plusDays(1)
            ExportPeriodRange(start.startOfDayMillis(), endExclusive.startOfDayMillis())
        }
    }
}