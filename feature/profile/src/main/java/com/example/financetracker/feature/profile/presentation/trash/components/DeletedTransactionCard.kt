package com.example.financetracker.feature.profile.presentation.trash.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.AccountLabel
import com.example.financetracker.core.uikit.components.transaction.TransactionListRow
import com.example.financetracker.core.uikit.components.transaction.TransactionTrailingMode
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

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
    isExpanded: Boolean,
    deletedDateText: String?,
    modifier: Modifier = Modifier,
    onToggleExpand: () -> Unit = {},
    transactionDateText: String? = null,
    onRestore: () -> Unit = {},
    onPurge: () -> Unit = {},
    isBalanceHidden: Boolean = false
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
    val isTransfer = transaction.type == TransactionType.TRANSFER

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "chevronRotation"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleExpand
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransactionListRow(
                    transaction = transaction,
                    category = category,
                    account = account,
                    targetAccount = targetAccount,
                    trailingMode = TransactionTrailingMode.ACCOUNT,
                    onClick = null,
                    modifier = Modifier.weight(1f),
                    isAmountHidden = isBalanceHidden,
                )

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Свернуть" else "Развернуть",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(20.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }

            if (isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DeletedTransactionDetailsBox(
                        isTransfer = isTransfer,
                        account = account,
                        accountNameSnapshot = transaction.accountNameSnapshot,
                        targetAccount = targetAccount,
                        targetAccountNameSnapshot = transaction.targetAccountNameSnapshot,
                        note = note,
                        transactionDateText = transactionDateText,
                        deletedDateText = deletedDateText
                    )

                    if (accountStatusHint != null) {
                        DeletedTransactionStatusBanner(text = accountStatusHint)
                    }

                    TrashCardActionsRow(
                        onRestore = onRestore,
                        onPurge = onPurge
                    )
                }
            }
        }
    }
}

@Composable
private fun DeletedTransactionDetailsBox(
    isTransfer: Boolean,
    account: Account?,
    accountNameSnapshot: String?,
    targetAccount: Account?,
    targetAccountNameSnapshot: String?,
    note: String?,
    transactionDateText: String?,
    deletedDateText: String?,
) {
    // 1. Вложенный инсет-контейнер с деталями
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Счёт или полный маршрут перевода (с переносом, без обрезки)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (isTransfer) "Маршрут перевода" else "Счёт операции",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isTransfer) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    AccountLabel(
                        account = account,
                        nameSnapshot = accountNameSnapshot,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        activeColor = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "в",
                        tint = MaterialTheme.appColors.transfer,
                        modifier = Modifier.size(14.dp)
                    )
                    AccountLabel(
                        account = targetAccount,
                        nameSnapshot = targetAccountNameSnapshot,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        activeColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                AccountLabel(
                    account = account,
                    nameSnapshot = accountNameSnapshot,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    activeColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (note != null) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Заметка",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (transactionDateText != null || deletedDateText != null) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (transactionDateText != null) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Создана",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = transactionDateText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (deletedDateText != null) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Удалена",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = deletedDateText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletedTransactionStatusBanner(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.appColors.warnContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.appColors.warn,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.appColors.warn
        )
    }
}

@Preview(name = "1. Расход - Свёрнута - Светлая", showBackground = true)
@Composable
private fun DeletedTransactionCardExpenseLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        DeletedTransactionCard(
            transaction = Transaction(
                id = "1",
                amount = Money(1_450_00L),
                type = TransactionType.EXPENSE,
                categoryId = "cat1",
                accountId = "acc1",
                dateTime = 1763950000000L,
                note = "Пятёрочка на Ленина",
                isDeleted = true,
                deletedAt = 1764000000000L
            ),
            category = Category(
                id = "cat1",
                name = "Продукты",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_groceries"
            ),
            account = Account(id = "acc1", name = "Основная карта", balance = Money(50_000_00L)),
            targetAccount = null,
            transactionDateText = "24 ноября 2026, 12:00",
            deletedDateText = "24 ноября 2026, 18:30",
            modifier = Modifier.padding(16.dp),
            isExpanded = false,
        )
    }
}

@Preview(name = "2. Расход - Раскрыта - Светлая", showBackground = true)
@Composable
private fun DeletedTransactionCardExpenseExpandedLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        DeletedTransactionCard(
            transaction = Transaction(
                id = "1",
                amount = Money(1_450_00L),
                type = TransactionType.EXPENSE,
                categoryId = "cat1",
                accountId = "acc1",
                dateTime = 1763950000000L,
                note = "Пятёрочка на Ленина",
                isDeleted = true,
                deletedAt = 1764000000000L
            ),
            category = Category(
                id = "cat1",
                name = "Продукты",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_groceries"
            ),
            account = Account(id = "acc1", name = "Основная карта", balance = Money(50_000_00L)),
            targetAccount = null,
            transactionDateText = "24 ноября 2026, 12:00",
            deletedDateText = "24 ноября 2026, 18:30",
            modifier = Modifier.padding(16.dp),
            isExpanded = true,
        )
    }
}

@Preview(name = "3. Перевод (счёт в корзине) - Раскрыта - Тёмная", showBackground = true)
@Composable
private fun DeletedTransactionCardTransferDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        DeletedTransactionCard(
            transaction = Transaction(
                id = "2",
                amount = Money(10_000_00L),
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
            account = Account(id = "acc1", name = "Основная карта", balance = Money(50_000_00L)),
            targetAccount = Account(id = "acc2", name = "Накопления", balance = Money(120_000_00L), isDeleted = true),
            transactionDateText = "24 ноября 2026, 15:00",
            deletedDateText = "24 ноября 2026, 19:00",
            modifier = Modifier.padding(16.dp),
            isExpanded = true,
        )
    }
}

@Preview(name = "4. Перевод (счёт удалён навсегда) - Раскрыта - Тёмная", showBackground = true)
@Composable
private fun DeletedTransactionCardPurgedAccountDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        DeletedTransactionCard(
            transaction = Transaction(
                id = "3",
                amount = Money(5_000_00L),
                type = TransactionType.TRANSFER,
                categoryId = "",
                accountId = null,
                targetAccountId = "acc2",
                dateTime = 1763950000000L,
                note = "Перевод с архива",
                isDeleted = true,
                deletedAt = 1764000000000L,
                accountNameSnapshot = "Сбербанк (старый)"
            ),
            category = null,
            account = null,
            targetAccount = Account(id = "acc2", name = "Тинькофф Black", balance = Money(35_000_00L)),
            transactionDateText = "20 ноября 2026, 10:00",
            deletedDateText = "24 ноября 2026, 20:00",
            modifier = Modifier.padding(16.dp),
            isExpanded = true,
        )
    }
}