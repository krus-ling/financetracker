package com.example.financetracker.feature.analytics.testing

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory реализация [AccountRepository] на базе [MutableStateFlow] для JVM-тестов аналитики.
 *
 * Позволяет раздельно управлять активными и мягко удалёнными счетами для проверки
 * корректного отображения истории операций по удалённым счетам.
 */
class FakeAccountRepository : AccountRepository {
    private val activeAccountsFlow = MutableStateFlow<List<Account>>(emptyList())
    private val deletedAccountsFlow = MutableStateFlow<List<Account>>(emptyList())

    /** Обновляет список активных счетов в потоке [getAllAccounts]. */
    fun setAccounts(list: List<Account>) {
        activeAccountsFlow.value = list
    }

    /** Обновляет список удалённых счетов в потоке [getDeletedAccounts]. */
    fun setDeletedAccounts(list: List<Account>) {
        deletedAccountsFlow.value = list
    }

    override fun getAllAccounts(): Flow<List<Account>> = activeAccountsFlow

    override fun getDeletedAccounts(): Flow<List<Account>> = deletedAccountsFlow

    override suspend fun checkAndSeedDefaultAccount() = Unit

    override suspend fun getAccountById(id: Long): Account? =
        getAccountById(id.toString())

    override suspend fun getAccountById(id: String): Account? =
        (activeAccountsFlow.value + deletedAccountsFlow.value).find { it.id == id }

    override suspend fun findDeletedAccountByName(name: String): Account? =
        deletedAccountsFlow.value.find { it.name == name }

    override suspend fun createAccount(
        name: String,
        initialBalance: Money,
        currency: String,
        isDefault: Boolean,
        type: AccountType,
        iconRes: String?,
    ): Long {
        val newId = (activeAccountsFlow.value.size + deletedAccountsFlow.value.size + 1).toLong()
        val created = Account(
            id = newId.toString(),
            name = name,
            balance = initialBalance,
            currency = currency,
            type = type,
            isDefault = isDefault,
            iconRes = iconRes,
        )
        activeAccountsFlow.value += created
        return newId
    }

    override suspend fun updateAccount(account: Account) {
        activeAccountsFlow.value = activeAccountsFlow.value.map {
            if (it.id == account.id) account else it
        }
    }

    override suspend fun deleteAccount(id: Long) {
        deleteAccount(id.toString(), deleteTransactions = false)
    }

    override suspend fun deleteAccount(id: String, deleteTransactions: Boolean) {
        val target = activeAccountsFlow.value.find { it.id == id } ?: return
        activeAccountsFlow.value = activeAccountsFlow.value.filterNot { it.id == id }
        deletedAccountsFlow.value += target.copy(isDeleted = true)
    }

    override suspend fun restoreAccount(id: String) {
        val target = deletedAccountsFlow.value.find { it.id == id } ?: return
        deletedAccountsFlow.value = deletedAccountsFlow.value.filterNot { it.id == id }
        activeAccountsFlow.value += target.copy(isDeleted = false, deletedAt = null)
    }

    override suspend fun purgeAccount(id: String) {
        deletedAccountsFlow.value = deletedAccountsFlow.value.filterNot { it.id == id }
    }

    override suspend fun setDefaultAccount(id: String, isDefault: Boolean) {
        activeAccountsFlow.value = activeAccountsFlow.value.map {
            if (it.id == id) it.copy(isDefault = isDefault) else it.copy(isDefault = false)
        }
    }

    override suspend fun purgeAllDeletedAccounts() {
        deletedAccountsFlow.value = emptyList()
    }
}
