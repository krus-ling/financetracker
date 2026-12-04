package com.example.financetracker.feature.home.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.AccountCardItem
import com.example.financetracker.core.uikit.components.account.AccountLabel
import com.example.financetracker.core.uikit.components.account.TransferRouteTitle
import com.example.financetracker.core.uikit.components.account.getIconRes
import com.example.financetracker.core.uikit.components.transaction.TransactionRowItem
import com.example.financetracker.core.uikit.theme.TransferBlue
import com.example.financetracker.core.uikit.theme.TransferSoft
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TransactionTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun HomeAccountCard(
    account: Account,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AccountCardItem(
        title = account.name,
        balance = account.balance,
        accountIcon = account.type.getIconRes(),
        isDefault = account.isDefault,
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
fun HomeTransactionRow(
    transaction: Transaction,
    category: Category?,
    account: Account?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    targetAccount: Account? = null,
    showTimeInsteadOfAccount: Boolean = false,
) {
    val note = transaction.note?.trim()?.takeIf { it.isNotEmpty() }
    val timeText = remember(transaction.dateTime, showTimeInsteadOfAccount) {
        if (showTimeInsteadOfAccount) {
            Instant.ofEpochMilli(transaction.dateTime)
                .atZone(ZoneId.systemDefault())
                .format(TransactionTimeFormatter)
        } else {
            null
        }
    }

    val rightSubtitle: @Composable () -> Unit = {
        if (timeText != null) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        } else if (transaction.type == TransactionType.TRANSFER) {
            Text(
                text = "Перевод",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        } else {
            AccountLabel(
                account = account,
                nameSnapshot = transaction.accountNameSnapshot
            )
        }
    }

    when (transaction.type) {

        TransactionType.INCOME -> {
            TransactionRowItem(
                categoryName = category?.name ?: "Пополнение",
                categoryDetails = note,
                amount = transaction.amount,
                type = transaction.type,
                iconRes = category?.iconRes ?: "ic_category_salary",
                onClick = onClick,
                modifier = modifier,
                trailingSubtitle = rightSubtitle
            )
        }

        TransactionType.EXPENSE -> {
            TransactionRowItem(
                categoryName = category?.name ?: "Разное",
                categoryDetails = note,
                amount = transaction.amount,
                type = transaction.type,
                iconRes = category?.iconRes ?: "ic_category_other",
                onClick = onClick,
                modifier = modifier,
                trailingSubtitle = rightSubtitle
            )
        }

        TransactionType.TRANSFER -> {
            TransactionRowItem(
                categoryName = "Перевод",
                categoryDetails = note,
                amount = transaction.amount,
                type = transaction.type,
                categoryIcon = Icons.Default.SwapHoriz,
                iconBackgroundColor = TransferSoft,
                iconTint = TransferBlue,
                onClick = onClick,
                modifier = modifier,
                titleContent = {
                    TransferRouteTitle(
                        sourceAccount = account,
                        sourceNameSnapshot = transaction.accountNameSnapshot,
                        targetAccount = targetAccount,
                        targetNameSnapshot = transaction.targetAccountNameSnapshot
                    )
                },
                trailingSubtitle = rightSubtitle
            )
        }
    }
}