package com.example.financetracker.core.model

data class Transaction(
    val id: String,
    val amount: Money,
    val type: TransactionType,
    val categoryId: String,
    val accountId: String? = null,
    val targetAccountId: String? = null,
    val dateTime: Long, // timestamp в миллисекундах или Instant
    val note: String? = null,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val accountNameSnapshot: String? = null,
    val targetAccountNameSnapshot: String? = null,
    val categoryNameSnapshot: String? = null,
    val categoryIconResSnapshot: String? = null,
)