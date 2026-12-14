package com.example.financetracker.core.database.repository

import androidx.room.withTransaction
import com.example.financetracker.core.database.AppDatabase
import com.example.financetracker.core.database.dao.AccountDao
import com.example.financetracker.core.database.dao.TransactionDao
import com.example.financetracker.core.database.entity.AccountEntity
import com.example.financetracker.core.database.mapper.toDomain
import com.example.financetracker.core.database.mapper.toEntity
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AccountRepositoryImpl(
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val appDatabase: AppDatabase
) : AccountRepository {
    override fun getAllAccounts(): Flow<List<Account>> {
        return accountDao.getAllAccounts().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getAccountById(id: Long): Account? {
        return accountDao.getAccountById(id)?.toDomain()
    }

    override suspend fun checkAndSeedDefaultAccount() = appDatabase.withTransaction {
        if (accountDao.getCount() == 0) {
            accountDao.insertAccount(
                AccountEntity(
                    name = "Основная карта",
                    balance = 0L,
                    currency = "RUB",
                    colorHex = "#0F5C4A",
                    type = AccountType.CARD,
                    isDefault = true,
                    isDeleted = false
                )
            )
        }
    }

    override suspend fun getAccountById(id: String): Account? {
        return id.toLongOrNull()?.let { getAccountById(it) }
    }

    override suspend fun createAccount(
        name: String,
        initialBalance: Money,
        currency: String,
        isDefault: Boolean,
        type: AccountType,
        iconRes: String?
    ): Long = appDatabase.withTransaction {
        val isFirst = accountDao.getCount() == 0
        val shouldBeDefault = isDefault || isFirst
        if (shouldBeDefault) {
            accountDao.clearDefaultAccount()
        }
        return@withTransaction accountDao.insertAccount(
            AccountEntity(
                name = name,
                balance = initialBalance.minorUnits,
                currency = currency,
                type = type,
                isDefault = shouldBeDefault,
                iconRes = iconRes,
            )
        )
    }

    override suspend fun updateAccount(account: Account) = appDatabase.withTransaction {
        if (account.isDefault) {
            accountDao.clearDefaultAccount()
        }
        accountDao.updateAccount(account.toEntity())
    }

    override suspend fun deleteAccount(id: Long) {
        accountDao.deleteAccountById(id)
    }

    override suspend fun deleteAccount(id: String, deleteTransactions: Boolean) {
        val accountId = id.toLongOrNull() ?: return
        appDatabase.withTransaction {
            if (deleteTransactions) {
                transactionDao.softDeleteTransactionsByAccountId(accountId)
            }
            accountDao.softDeleteAccount(accountId)
        }
    }

    override fun getDeletedAccounts(): Flow<List<Account>> {
        return accountDao.getDeletedAccounts().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun findDeletedAccountByName(name: String): Account? {
        val trimmedName = name.trim()
        return accountDao.getDeletedAccountsList()
            .firstOrNull { it.name.trim().equals(trimmedName, ignoreCase = true) }
            ?.toDomain()
    }

    override suspend fun restoreAccount(id: String) {
        val accountId = id.toLongOrNull() ?: return
        appDatabase.withTransaction {
            accountDao.restoreAccount(accountId)
            transactionDao.restoreTransactionsByAccountId(accountId)
        }
    }

    override suspend fun purgeAccount(id: String) = appDatabase.withTransaction {
        val accountId = id.toLongOrNull() ?: return@withTransaction
        val account = accountDao.getAccountById(accountId) ?: return@withTransaction
        purgeAccountInternal(account)
    }

    override suspend fun purgeAllDeletedAccounts() = appDatabase.withTransaction {
        accountDao.getDeletedAccountsList().forEach { account ->
            purgeAccountInternal(account)
        }
    }

    override suspend fun setDefaultAccount(id: String, isDefault: Boolean) {
        val accountId = id.toLongOrNull() ?: return
        if (isDefault) {
            accountDao.setAccountAsDefault(accountId)
        } else {
            accountDao.updateDefaultStatus(accountId, false)
        }
    }

    private suspend fun purgeAccountInternal(account: AccountEntity) {
        // 1. Сохраняем снимок названия счета у всех связанных операций
        transactionDao.saveAccountNameSnapshot(account.id, account.name)
        transactionDao.saveTargetAccountNameSnapshot(account.id, account.name)

        // 2. Удаляем только скрытые вместе со счетом операции (оставленные в истории выживают)
        transactionDao.deleteHiddenTransactionsByAccountId(account.id)

        // 3. Удаляем счет - ForeignKey(SET_NULL) обнулит FK у выживших операций
        accountDao.deleteAccountById(account.id)
    }
}
