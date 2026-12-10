package com.example.financetracker.feature.profile.presentation.trash.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import com.example.financetracker.core.model.Money
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.uikit.components.account.getIconRes
import com.example.financetracker.core.uikit.components.text.AmountText
import com.example.financetracker.core.uikit.components.transaction.TransactionListRow
import com.example.financetracker.core.uikit.components.transaction.TransactionTrailingMode
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import kotlin.collections.get

/**
 * Раскрывающаяся карточка мягко удалённого счёта в корзине.
 *
 * В свёрнутом виде отображает название, тип, дату удаления и баланс; при раскрытии
 * подгружает последние операции счёта и показывает кнопки восстановления и окончательного удаления.
 */
@Composable
internal fun DeletedAccountCard(
    account: Account,
    isExpanded: Boolean,
    deletedDateText: String?,
    categoriesMap: Map<String, Category>,
    onToggleExpand: () -> Unit,
    onRestore: () -> Unit,
    onPurge: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    accountsMap: Map<String, Account> = emptyMap(),
    onGetAccountTransactions: (suspend (String) -> List<Transaction>)? = null,
    onOpenAccountDetails: ((String) -> Unit)? = null,
) {
    // Анимация переворота стрелочки
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "chevronRotation"
    )
    // Кэш операций для этой карточки при раскрытии
    var transactions by remember(account.id) {
        mutableStateOf<List<Transaction>?>(
            null
        )
    }
    var isLoading by remember(account.id) { mutableStateOf(false) }

    LaunchedEffect(isExpanded) {
        if (isExpanded && transactions == null) {
            isLoading = true
            transactions =
                onGetAccountTransactions?.invoke(account.id)
                    ?: emptyList()
            isLoading = false
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // 1. Шапка карточки
            DeletedAccountCardHeader(
                account = account,
                isExpanded = isExpanded,
                chevronRotation = chevronRotation,
                onToggleExpand = onToggleExpand,
                isBalanceHidden = isBalanceHidden,
            )

            // 2. Раскрывающийся контент (только когда карточка развёрнута)
            if (isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DeletedAccountMetaBox(
                        deletedDateText = deletedDateText,
                        currency = account.currency
                    )

                    DeletedAccountTransactionsSection(
                        account = account,
                        transactions = transactions,
                        isLoading = isLoading,
                        categoriesMap = categoriesMap,
                        accountsMap = accountsMap,
                        onOpenAccountDetails = onOpenAccountDetails,
                        isAmountHidden = isBalanceHidden,
                    )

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
private fun DeletedAccountCardHeader(
    account: Account,
    isExpanded: Boolean,
    chevronRotation: Float,
    isBalanceHidden: Boolean = false,
    onToggleExpand: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleExpand
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(account.type.getIconRes()),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = account.type.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        AmountText(
            amount = account.balance,
            type = null,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            isHidden = isBalanceHidden
        )

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = if (isExpanded) "Свернуть" else "Развернуть",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = chevronRotation }
        )
    }
}

@Composable
private fun DeletedAccountTransactionsSection(
    account: Account,
    transactions: List<Transaction>?,
    isLoading: Boolean = false,
    categoriesMap: Map<String, Category> = emptyMap(),
    accountsMap: Map<String, Account> = emptyMap(),
    onOpenAccountDetails: ((String) -> Unit)? = null,
    isAmountHidden: Boolean = false
) {
    when {
        isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            }
        }

        transactions.isNullOrEmpty() -> {
            Text(
                text = "Операций по счёту не найдено",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        else -> {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Последние операции:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    transactions.take(5).forEach { tx ->
                        TransactionListRow(
                            transaction = tx,
                            category = categoriesMap[tx.categoryId],
                            account = accountsMap[tx.accountId] ?: account,
                            targetAccount = accountsMap[tx.targetAccountId],
                            trailingMode = TransactionTrailingMode.DATE,
                            onClick = null,
                            isAmountHidden = isAmountHidden
                        )
                    }

                    if (onOpenAccountDetails != null) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAccountDetails(account.id) }
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Все операции (${transactions.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(Modifier.width(4.dp))

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletedAccountMetaBox(
    deletedDateText: String?,
    currency: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (deletedDateText != null) {
            Column(
                modifier = Modifier.weight(1.4f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Удалён",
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
        Column(
            modifier = Modifier.weight(0.6f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Валюта",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = currency,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Preview(name = "1. Свёрнутая - Светлая", showBackground = true)
@Composable
private fun DeletedAccountCardCollapsedPreview() {
    FinancetrackerTheme(darkTheme = false) {
        DeletedAccountCard(
            account = Account(
                id = "acc1",
                name = "Тинькофф Black",
                balance = Money(42_500_00L),
                type = AccountType.CARD,
                isDeleted = true,
                deletedAt = 1764000000000L
            ),
            isExpanded = false,
            deletedDateText = "24 ноября 2026, 18:30",
            categoriesMap = emptyMap(),
            onToggleExpand = {},
            onRestore = {},
            onPurge = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "2. Раскрытая - Тёмная", showBackground = true)
@Composable
private fun DeletedAccountCardExpandedDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        DeletedAccountCard(
            account = Account(
                id = "acc2",
                name = "Накопления",
                balance = Money(120_000_00L),
                type = AccountType.SAVINGS,
                isDeleted = true,
                deletedAt = 1764000000000L
            ),
            isExpanded = true,
            deletedDateText = "24 ноября 2026, 18:30",
            categoriesMap = emptyMap(),
            onToggleExpand = {},
            onRestore = {},
            onPurge = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}