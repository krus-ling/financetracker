package com.example.financetracker.core.database.mapper

import com.example.financetracker.core.database.dao.MonthlySummaryTuple
import com.example.financetracker.core.database.entity.AccountEntity
import com.example.financetracker.core.database.entity.CategoryEntity
import com.example.financetracker.core.database.entity.TransactionEntity
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.Transaction

fun AccountEntity.toDomain(): Account {
    return Account(
        id = id.toString(),
        name = name,
        balance = Money(balance),
        currency = currency,
        type = type,
        isDefault = isDefault,
        isDeleted = isDeleted,
        deletedAt = deletedAt,
        iconRes = iconRes,
    )
}

fun Account.toEntity(): AccountEntity {
    return AccountEntity(
        id = id.toLongOrNull() ?: 0L,
        name = name,
        balance = balance.minorUnits,
        currency = currency,
        type = type,
        isDefault = isDefault,
        isDeleted = isDeleted,
        deletedAt = deletedAt,
        iconRes = iconRes,
    )
}

fun CategoryEntity.toDomain(): Category {
    return Category(
        id = id.toString(),
        name = name,
        type = type,
        iconRes = iconRes,
        budgetLimit = budgetLimit?.let(::Money),
        isSystem = isSystem,
        isHidden = isHidden,
    )
}

fun Category.toEntity(): CategoryEntity {
    return CategoryEntity(
        id = id.toLongOrNull() ?: 0L,
        name = name,
        type = type,
        iconRes = iconRes,
        budgetLimit = budgetLimit?.minorUnits,
        isSystem = isSystem,
        isHidden = isHidden,
    )
}

fun TransactionEntity.toDomain(): Transaction {
    return Transaction(
        id = id.toString(),
        amount = Money(amount),
        categoryId = categoryId?.toString() ?: "",
        accountId = accountId?.toString(),
        targetAccountId = targetAccountId?.toString(),
        type = type,
        dateTime = dateTime,
        note = note,
        isDeleted = isDeleted,
        deletedAt = deletedAt,
        accountNameSnapshot = accountNameSnapshot,
        targetAccountNameSnapshot = targetAccountNameSnapshot,
        categoryNameSnapshot = categoryNameSnapshot,
        categoryIconResSnapshot = categoryIconResSnapshot,
    )
}

fun Transaction.toEntity(): TransactionEntity {
    return TransactionEntity(
        id = id.toLongOrNull() ?: 0L,
        amount = amount.minorUnits,
        categoryId = categoryId.toLongOrNull(),
        accountId = accountId?.toLongOrNull(),
        targetAccountId = targetAccountId?.toLongOrNull(),
        type = type,
        dateTime = dateTime,
        note = note,
        isDeleted = isDeleted,
        deletedAt = deletedAt,
        accountNameSnapshot = accountNameSnapshot,
        targetAccountNameSnapshot = targetAccountNameSnapshot,
        categoryNameSnapshot = categoryNameSnapshot,
        categoryIconResSnapshot = categoryIconResSnapshot,
    )
}

fun MonthlySummaryTuple.toDomain(): MonthlySummary = MonthlySummary(
    income = Money(income),
    expense = Money(expense)
)