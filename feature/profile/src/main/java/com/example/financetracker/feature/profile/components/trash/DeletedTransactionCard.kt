package com.example.financetracker.feature.profile.components.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.AccountLabel
import com.example.financetracker.core.uikit.components.account.TransferRouteTitle
import com.example.financetracker.core.uikit.components.button.AppPrimaryButton
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import com.example.financetracker.core.uikit.components.transaction.TransactionRowItem
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.TransferBlue
import com.example.financetracker.core.uikit.theme.TransferSoft

/**
 * Карточка мягко удалённой операции в корзине.
 *
 * Показывает категорию (или маршрут перевода), сумму, дату удаления, предупреждение,
 * если связанный счёт также находится в корзине, и кнопки восстановления / окончательного удаления.
 */
@Composable
internal fun DeletedTransactionCard(
    transaction: Transaction,
    category: Category?,
    account: Account?,
    targetAccount: Account?,
    deletedDateText: String?,
    modifier: Modifier = Modifier,
    onRestore: () -> Unit = {},
    onPurge: () -> Unit = {},
) {


    val isAccountPurged = account == null ||
            (transaction.type == TransactionType.TRANSFER && targetAccount == null)
    val isAccountInTrash = account?.isDeleted == true || targetAccount?.isDeleted == true

    val accountStatusHint = when {
        isAccountPurged -> "Счёт удалён — операция вернётся в общую историю"
        isAccountInTrash -> "Счёт в корзине — операция вернётся в общую историю"
        else -> null
    }
    val note = transaction.note?.trim()?.takeIf { it.isNotEmpty() }
    val rightSubtitle: @Composable () -> Unit = {
        if (transaction.type == TransactionType.TRANSFER) {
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
    val isTransfer = transaction.type == TransactionType.TRANSFER

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TransactionRowItem(
                categoryName = category?.name ?: if (transaction.type == TransactionType.INCOME) {
                    "Пополнение"
                } else {
                    "Разное"
                },
                categoryDetails = note,
                amount = transaction.amount,
                type = transaction.type,
                iconRes = if (isTransfer) {
                    null
                } else {
                    category?.iconRes ?: if (transaction.type == TransactionType.INCOME) {
                        "ic_category_salary"
                    } else {
                        "ic_category_other"
                    }
                },
                categoryIcon = if (isTransfer) Icons.Default.SwapHoriz else null,
                iconBackgroundColor = if (isTransfer) TransferSoft else null,
                iconTint = if (isTransfer) TransferBlue else null,
                onClick = {},
                titleContent = if (isTransfer) {
                    {
                        TransferRouteTitle(
                            sourceAccount = account,
                            sourceNameSnapshot = transaction.accountNameSnapshot,
                            targetAccount = targetAccount,
                            targetNameSnapshot = transaction.targetAccountNameSnapshot
                        )
                    }
                } else {
                    null
                },
                trailingSubtitle = rightSubtitle
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (deletedDateText != null) {
                    Text(
                        text = "Удалена: $deletedDateText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (accountStatusHint != null) {
                    Text(
                        text = accountStatusHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppPrimaryButton(
                        text = "Восстановить",
                        onClick = onRestore,
                        modifier = Modifier.weight(1.2f)
                    )
                    AppSecondaryButton(
                        text = "Удалить",
                        onClick = onPurge,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

    }
}

@Preview(name = "1. Расход - Светлая", showBackground = true)
@Composable
private fun DeletedTransactionCardExpenseLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        DeletedTransactionCard(
            transaction = Transaction(
                id = "1",
                amount = 1450.0,
                type = TransactionType.EXPENSE,
                categoryId = "cat1",
                accountId = "acc1",
                dateTime = 1763950000000L,
                note = "Пятёрочка",
                isDeleted = true,
                deletedAt = 1764000000000L
            ),
            category = Category(
                id = "cat1",
                name = "Продукты",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_groceries"
            ),
            account = Account(id = "acc1", name = "Основная карта", balance = 50000.0),
            targetAccount = null,
            deletedDateText = "24 ноября 2026, 18:30",
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "2. Перевод (счёт в корзине) - Тёмная", showBackground = true)
@Composable
private fun DeletedTransactionCardTransferDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        DeletedTransactionCard(
            transaction = Transaction(
                id = "2",
                amount = 10000.0,
                type = TransactionType.TRANSFER,
                categoryId = "",
                accountId = "acc1",
                targetAccountId = "acc2",
                dateTime = 1763950000000L,
                note = "На отпуск",
                isDeleted = true,
                deletedAt = 1764000000000L
            ),
            category = null,
            account = Account(id = "acc1", name = "Основная карта", balance = 50000.0),
            targetAccount = Account(id = "acc2", name = "Накопления", balance = 120000.0, isDeleted = true),
            deletedDateText = "24 ноября 2026, 19:00",
            modifier = Modifier.padding(16.dp)
        )
    }
}