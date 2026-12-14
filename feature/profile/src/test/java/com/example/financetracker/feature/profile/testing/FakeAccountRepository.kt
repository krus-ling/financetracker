package com.example.financetracker.feature.profile.testing

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAccountRepository : AccountRepository {
    private val accountsFlow = MutableStateFlow<List<Account>>(emptyList())
    private val deletedAccountsFlow = MutableStateFlow<List<Account>>(emptyList())

    val createdAccounts = mutableListOf<Account>()
    val updatedAccounts = mutableListOf<Account>()
    val deletedAccountIds = mutableListOf<String>()
    val restoredAccountIds = mutableListOf<String>()
    val purgedAccountIds = mutableListOf<String>()

    var exceptionToThrow: Throwable? = null

    fun setAccounts(list: List<Account>) {
        accountsFlow.value = list
    }

    fun setDeletedAccounts(list: List<Account>) {
        deletedAccountsFlow.value = list
    }

    override fun getAllAccounts(): Flow<List<Account>> = accountsFlow

    override fun getDeletedAccounts(): Flow<List<Account>> = deletedAccountsFlow

    override suspend fun checkAndSeedDefaultAccount() {
        exceptionToThrow?.let { throw it }
        if (accountsFlow.value.isEmpty()) {
            val defaultAcc = Account(
                id = "1",
                name = "Основная карта",
                balance = Money.ZERO,
                isDefault = true
            )
            accountsFlow.value = listOf(defaultAcc)
        }
    }

    override suspend fun getAccountById(id: Long): Account? {
        exceptionToThrow?.let { throw it }
        return accountsFlow.value.find { it.id == id.toString() } ?: deletedAccountsFlow.value.find { it.id == id.toString() }
    }

    override suspend fun getAccountById(id: String): Account? {
        exceptionToThrow?.let { throw it }
        return accountsFlow.value.find { it.id == id } ?: deletedAccountsFlow.value.find { it.id == id }
    }

    override suspend fun findDeletedAccountByName(name: String): Account? {
        exceptionToThrow?.let { throw it }
        return deletedAccountsFlow.value.find { it.name.equals(name, ignoreCase = true) }
    }

    override suspend fun createAccount(
        name: String,
        initialBalance: Money,
        currency: String,
        isDefault: Boolean,
        type: AccountType,
        iconRes: String?
    ): Long {
        exceptionToThrow?.let { throw it }
        val newId = (accountsFlow.value.size + deletedAccountsFlow.value.size + 1).toLong()
        val newAccount = Account(
            id = newId.toString(),
            name = name,
            balance = initialBalance,
            currency = currency,
            isDefault = isDefault,
            type = type,
            iconRes = iconRes
        )
        createdAccounts += newAccount
        val currentAccounts = accountsFlow.value.map {
            if (isDefault) it.copy(isDefault = false) else it
        }
        accountsFlow.value = currentAccounts + newAccount
        return newId
    }

    override suspend fun updateAccount(account: Account) {
        exceptionToThrow?.let { throw it }
        updatedAccounts += account
        accountsFlow.value = accountsFlow.value.map { if (it.id == account.id) account else it }
    }

    override suspend fun deleteAccount(id: Long) {
        deleteAccount(id.toString(), deleteTransactions = false)
    }

    override suspend fun deleteAccount(id: String, deleteTransactions: Boolean) {
        exceptionToThrow?.let { throw it }
        deletedAccountIds += id
        val acc = accountsFlow.value.find { it.id == id } ?: return
        accountsFlow.value = accountsFlow.value.filter { it.id != id }
        deletedAccountsFlow.value += acc.copy(isDeleted = true, deletedAt = System.currentTimeMillis())
    }

    override suspend fun restoreAccount(id: String) {
        exceptionToThrow?.let { throw it }
        restoredAccountIds += id
        val acc = deletedAccountsFlow.value.find { it.id == id } ?: return
        deletedAccountsFlow.value = deletedAccountsFlow.value.filter { it.id != id }
        accountsFlow.value += acc.copy(isDeleted = false, deletedAt = null)
    }

    override suspend fun purgeAccount(id: String) {
        exceptionToThrow?.let { throw it }
        purgedAccountIds += id
        deletedAccountsFlow.value = deletedAccountsFlow.value.filter { it.id != id }
        accountsFlow.value = accountsFlow.value.filter { it.id != id }
    }

    override suspend fun setDefaultAccount(id: String, isDefault: Boolean) {
        exceptionToThrow?.let { throw it }
        accountsFlow.value = accountsFlow.value.map { acc ->
            when {
                acc.id == id -> acc.copy(isDefault = isDefault)
                isDefault -> acc.copy(isDefault = false)
                else -> acc
            }
        }
    }

    override suspend fun purgeAllDeletedAccounts() {
        exceptionToThrow?.let { throw it }
        deletedAccountsFlow.value = emptyList()
    }
}
