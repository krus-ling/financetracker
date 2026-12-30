package com.example.financetracker.feature.profile.domain.export

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant

@Serializable
internal data class FinanceTrackerBackupDto(
    val backupVersion: Int = BACKUP_SCHEMA_VERSION,
    val appVersion: String,
    val exportedAtIso: String,
    val exportedAtEpochMillis: Long,
    val settings: AppSettingsBackupDto,
    val accounts: List<AccountBackupDto>,
    val categories: List<CategoryBackupDto>,
    val transactions: List<TransactionBackupDto>,
) {
    companion object {
        const val BACKUP_SCHEMA_VERSION = 1
    }
}

@Serializable
internal data class AppSettingsBackupDto(
    val themeMode: String,
    val hideBalanceOnLaunch: Boolean,
    val quickAddDefaultMode: String? = null,
    val quickAddLongPressVoice: Boolean? = null,
    val userName: String? = null,
)

@Serializable
internal data class AccountBackupDto(
    val id: String,
    val name: String,
    val balanceMinorUnits: Long,
    val currency: String,
    val type: String,
    val isDefault: Boolean,
    val isDeleted: Boolean,
    val deletedAt: Long?,
    val iconRes: String?,
)

@Serializable
internal data class CategoryBackupDto(
    val id: String,
    val name: String,
    val type: String,
    val iconRes: String,
    val budgetLimitMinorUnits: Long?,
    val isSystem: Boolean,
    val isHidden: Boolean = false,
)

@Serializable
internal data class TransactionBackupDto(
    val id: String,
    val amountMinorUnits: Long,
    val type: String,
    val categoryId: String,
    val accountId: String?,
    val targetAccountId: String?,
    val dateTimeEpochMillis: Long,
    val note: String?,
    val isDeleted: Boolean,
    val deletedAt: Long?,
    val accountNameSnapshot: String?,
    val targetAccountNameSnapshot: String?,
    val categoryNameSnapshot: String? = null,
    val categoryIconResSnapshot: String? = null,
)

/**
 * Сериализует полный локальный снимок базы и настроек в форматированный JSON-бэкап (v1).
 * Все денежные значения сохраняются в минимальных единицах (`Long`).
 */
class JsonBackupExporter {

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun export(bundle: ExportDataBundle): String {
        val dto = FinanceTrackerBackupDto(
            appVersion = bundle.appVersionName,
            exportedAtIso = Instant.ofEpochMilli(bundle.exportedAtEpochMillis).toString(),
            exportedAtEpochMillis = bundle.exportedAtEpochMillis,
            settings = AppSettingsBackupDto(
                themeMode = bundle.settings.themeMode.name,
                hideBalanceOnLaunch = bundle.settings.hideBalanceOnLaunch,
                quickAddDefaultMode = bundle.settings.quickAddDefaultMode.name,
                quickAddLongPressVoice = bundle.settings.quickAddLongPressVoice,
                userName = bundle.settings.userName,
            ),
            accounts = bundle.accounts.map { acc ->
                AccountBackupDto(
                    id = acc.id,
                    name = acc.name,
                    balanceMinorUnits = acc.balance.minorUnits,
                    currency = acc.currency,
                    type = acc.type.name,
                    isDefault = acc.isDefault,
                    isDeleted = acc.isDeleted,
                    deletedAt = acc.deletedAt,
                    iconRes = acc.iconRes,
                )
            },
            categories = bundle.categories.map { cat ->
                CategoryBackupDto(
                    id = cat.id,
                    name = cat.name,
                    type = cat.type.name,
                    iconRes = cat.iconRes,
                    budgetLimitMinorUnits = cat.budgetLimit?.minorUnits,
                    isSystem = cat.isSystem,
                    isHidden = cat.isHidden,
                )
            },
            transactions = bundle.transactions
                .sortedByDescending { it.dateTime }
                .map { tx ->
                    TransactionBackupDto(
                        id = tx.id,
                        amountMinorUnits = tx.amount.minorUnits,
                        type = tx.type.name,
                        categoryId = tx.categoryId,
                        accountId = tx.accountId,
                        targetAccountId = tx.targetAccountId,
                        dateTimeEpochMillis = tx.dateTime,
                        note = tx.note,
                        isDeleted = tx.isDeleted,
                        deletedAt = tx.deletedAt,
                        accountNameSnapshot = tx.accountNameSnapshot,
                        targetAccountNameSnapshot = tx.targetAccountNameSnapshot,
                        categoryNameSnapshot = tx.categoryNameSnapshot,
                        categoryIconResSnapshot = tx.categoryIconResSnapshot,
                    )
                },
        )
        return json.encodeToString(dto)
    }
}