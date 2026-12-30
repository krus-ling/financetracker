package com.example.financetracker.feature.profile.domain.export

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.BackupRestoreSnapshot
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.math.abs

/** Сводка резервной копии для показа пользователю перед подтверждением замены данных. */
data class BackupImportPreview(
    val exportedAtEpochMillis: Long,
    val appVersion: String,
    val accountsCount: Int,
    val categoriesCount: Int,
    val transactionsCount: Int,
)

/** Причина неудачи чтения, проверки или восстановления резервной копии. */
enum class BackupImportError {
    FILE_TOO_LARGE,
    INVALID_FORMAT,
    UNSUPPORTED_VERSION,
    INVALID_DATA,
    READ_FAILED,
    RESTORE_FAILED,
}

/** Результат разбора и строгой проверки JSON-бэкапа перед записью в БД. */
sealed interface BackupImportParseResult {
    data class Success(
        val preview: BackupImportPreview,
        val snapshot: BackupRestoreSnapshot,
    ) : BackupImportParseResult

    data class Failure(val error: BackupImportError) : BackupImportParseResult
}

/**
 * Разбирает и строго валидирует JSON-бэкап (`backupVersion = 1`) до обращения к БД.
 */
class JsonBackupImporter {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun parse(rawJson: String): BackupImportParseResult {
        val dto = try {
            json.decodeFromString<FinanceTrackerBackupDto>(rawJson)
        } catch (_: SerializationException) {
            return BackupImportParseResult.Failure(BackupImportError.INVALID_FORMAT)
        } catch (_: IllegalArgumentException) {
            return BackupImportParseResult.Failure(BackupImportError.INVALID_FORMAT)
        }

        if (dto.backupVersion != FinanceTrackerBackupDto.BACKUP_SCHEMA_VERSION) {
            return BackupImportParseResult.Failure(BackupImportError.UNSUPPORTED_VERSION)
        }

        val themeMode = AppThemeMode.entries.firstOrNull { it.name == dto.settings.themeMode }
            ?: return BackupImportParseResult.Failure(BackupImportError.INVALID_DATA)

        val quickAddDefaultMode = dto.settings.quickAddDefaultMode?.let { modeName ->
            QuickAddDefaultMode.entries.firstOrNull { it.name == modeName }
                ?: return BackupImportParseResult.Failure(BackupImportError.INVALID_DATA)
        }

        val categories = parseCategories(dto.categories)
            ?: return BackupImportParseResult.Failure(BackupImportError.INVALID_DATA)
        val categoryIds = categories.mapTo(HashSet(categories.size)) { it.id }

        val accounts = parseAccounts(dto.accounts)
            ?: return BackupImportParseResult.Failure(BackupImportError.INVALID_DATA)
        val accountIds = accounts.mapTo(HashSet(accounts.size)) { it.id }

        val transactions = parseTransactions(dto.transactions, categoryIds, accountIds)
            ?: return BackupImportParseResult.Failure(BackupImportError.INVALID_DATA)

        val sanitizedUserName = dto.settings.userName?.trim()?.take(AppSettings.MAX_USER_NAME_LENGTH)

        val snapshot = BackupRestoreSnapshot(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            themeMode = themeMode,
            hideBalanceOnLaunch = dto.settings.hideBalanceOnLaunch,
            quickAddDefaultMode = quickAddDefaultMode,
            quickAddLongPressVoice = dto.settings.quickAddLongPressVoice,
            userName = sanitizedUserName,
        )

        val preview = BackupImportPreview(
            exportedAtEpochMillis = dto.exportedAtEpochMillis,
            appVersion = dto.appVersion,
            accountsCount = accounts.size,
            categoriesCount = categories.size,
            transactionsCount = transactions.size,
        )

        return BackupImportParseResult.Success(preview = preview, snapshot = snapshot)
    }

    private fun parseCategories(items: List<CategoryBackupDto>): List<Category>? {
        val seenIds = HashSet<String>(items.size)
        val result = ArrayList<Category>(items.size)
        for (item in items) {
            val numericId = item.id.toLongOrNull() ?: return null
            if (numericId <= 0L) return null
            val id = numericId.toString()
            if (!seenIds.add(id)) return null

            val name = item.name.trim()
            if (name.isEmpty()) return null

            val type = CategoryType.entries.firstOrNull { it.name == item.type } ?: return null
            val limit = item.budgetLimitMinorUnits?.let { raw ->
                if (raw <= 0L || raw > MAX_BACKUP_AMOUNT_MINOR_UNITS) return null
                Money(raw)
            }

            result += Category(
                id = id,
                name = name,
                type = type,
                iconRes = item.iconRes,
                budgetLimit = limit,
                isSystem = item.isSystem,
                isHidden = item.isHidden,
            )
        }
        return result
    }

    private fun parseAccounts(items: List<AccountBackupDto>): List<Account>? {
        val seenIds = HashSet<String>(items.size)
        val result = ArrayList<Account>(items.size)
        for (item in items) {
            val numericId = item.id.toLongOrNull() ?: return null
            if (numericId <= 0L) return null
            val id = numericId.toString()
            if (!seenIds.add(id)) return null

            val name = item.name.trim()
            if (name.isEmpty()) return null

            val type = AccountType.entries.firstOrNull { it.name == item.type } ?: return null
            if (item.balanceMinorUnits == Long.MIN_VALUE || abs(item.balanceMinorUnits) > MAX_BACKUP_BALANCE_MINOR_UNITS) {
                return null
            }

            result += Account(
                id = id,
                name = name,
                balance = Money(item.balanceMinorUnits),
                currency = item.currency.ifBlank { "RUB" },
                type = type,
                isDefault = item.isDefault,
                isDeleted = item.isDeleted,
                deletedAt = item.deletedAt,
                iconRes = item.iconRes,
            )
        }
        return result
    }

    private fun parseTransactions(
        items: List<TransactionBackupDto>,
        categoryIds: Set<String>,
        accountIds: Set<String>,
    ): List<Transaction>? {
        val seenIds = HashSet<String>(items.size)
        val result = ArrayList<Transaction>(items.size)
        for (item in items) {
            val numericId = item.id.toLongOrNull() ?: return null
            if (numericId <= 0L) return null
            val id = numericId.toString()
            if (!seenIds.add(id)) return null

            val type = TransactionType.entries.firstOrNull { it.name == item.type } ?: return null
            if (item.amountMinorUnits !in 1L..MAX_BACKUP_AMOUNT_MINOR_UNITS) return null

            val normalizedCategoryId = if (item.categoryId.isBlank()) {
                ""
            } else {
                val catNumericId = item.categoryId.toLongOrNull() ?: return null
                if (catNumericId <= 0L) return null
                val catId = catNumericId.toString()
                if (catId !in categoryIds) return null
                catId
            }

            val normalizedAccountId = item.accountId?.let { raw ->
                val accNumericId = raw.toLongOrNull() ?: return null
                if (accNumericId <= 0L) return null
                val accId = accNumericId.toString()
                if (accId !in accountIds) return null
                accId
            }

            val normalizedTargetAccountId = item.targetAccountId?.let { raw ->
                val targetNumericId = raw.toLongOrNull() ?: return null
                if (targetNumericId <= 0L) return null
                val targetId = targetNumericId.toString()
                if (targetId !in accountIds) return null
                targetId
            }

            result += Transaction(
                id = id,
                amount = Money(item.amountMinorUnits),
                type = type,
                categoryId = normalizedCategoryId,
                accountId = normalizedAccountId,
                targetAccountId = normalizedTargetAccountId,
                dateTime = item.dateTimeEpochMillis,
                note = item.note,
                isDeleted = item.isDeleted,
                deletedAt = item.deletedAt,
                accountNameSnapshot = item.accountNameSnapshot,
                targetAccountNameSnapshot = item.targetAccountNameSnapshot,
                categoryNameSnapshot = item.categoryNameSnapshot,
                categoryIconResSnapshot = item.categoryIconResSnapshot,
            )
        }
        return result
    }

    companion object {
        /** Максимальная сумма одной операции или лимита (999 999 999,99 ₽). */
        const val MAX_BACKUP_AMOUNT_MINOR_UNITS: Long = 999_999_999_99L

        /** Максимальный модуль накопленного баланса счёта в бэкапе (10 трлн ₽). */
        const val MAX_BACKUP_BALANCE_MINOR_UNITS: Long = 1_000_000_000_000_00L
    }
}
