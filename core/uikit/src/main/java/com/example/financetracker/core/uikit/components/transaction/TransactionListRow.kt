package com.example.financetracker.core.uikit.components.transaction

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.AccountLabel
import com.example.financetracker.core.uikit.components.account.TransferRouteTitle
import com.example.financetracker.core.uikit.components.state.DeletedEntityChip
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TransactionTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val TransactionShortDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale("ru"))

/**
 * Режим подписи справа под суммой в [TransactionListRow].
 *
 * - [ACCOUNT] — название/статус счёта (или «Перевод»), для общих лент (`HomeScreen`, вкладка операций корзины).
 * - [TIME] — время операции (`18:30`), для лент конкретного счёта с заголовками дней (`AccountDetailScreen`, история в «Дежавю»).
 * - [DATE] — короткая дата (`24 ноя`), для компактных списков без заголовков дней (превью 5 операций в корзине и «Дежавю»).
 */
enum class TransactionTrailingMode {
    ACCOUNT,
    TIME,
    DATE
}

/**
 * Единая доменная строка финансовой операции (Расход, Доход или Перевод).
 * Используется на главном экране, экране счёта, в корзине и режиме «Дежавю».
 */
@Composable
fun TransactionListRow(
    transaction: Transaction,
    category: Category?,
    account: Account?,
    modifier: Modifier = Modifier,
    targetAccount: Account? = null,
    trailingMode: TransactionTrailingMode = TransactionTrailingMode.ACCOUNT,
    onClick: (() -> Unit)? = null,
    isAmountHidden: Boolean = false,
) {
    val note = transaction.note?.trim()?.takeIf { it.isNotEmpty() }
    val isTransfer = transaction.type == TransactionType.TRANSFER

    val formattedTimeOrDate = remember(transaction.dateTime, trailingMode) {
        when (trailingMode) {
            TransactionTrailingMode.ACCOUNT -> null
            TransactionTrailingMode.TIME -> Instant.ofEpochMilli(transaction.dateTime)
                .atZone(ZoneId.systemDefault())
                .format(TransactionTimeFormatter)
            TransactionTrailingMode.DATE -> Instant.ofEpochMilli(transaction.dateTime)
                .atZone(ZoneId.systemDefault())
                .format(TransactionShortDateFormatter)
        }
    }

    val rightSubtitle: @Composable () -> Unit = {
        when {
            formattedTimeOrDate != null -> {
                Text(
                    text = formattedTimeOrDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            isTransfer -> {
                Text(
                    text = "Перевод",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            else -> {
                AccountLabel(
                    account = account,
                    nameSnapshot = transaction.accountNameSnapshot
                )
            }
        }
    }

    val deletedCategoryName = if (!isTransfer && category == null) {
        transaction.categoryNameSnapshot?.trim()?.takeIf { it.isNotEmpty() }
    } else {
        null
    }
    val fallbackIconRes = if (transaction.type == TransactionType.INCOME) {
        "ic_category_salary"
    } else {
        "ic_category_other"
    }

    TransactionRowItem(
        categoryName = when {
            isTransfer -> "Перевод"
            category != null -> category.name
            deletedCategoryName != null -> deletedCategoryName
            transaction.type == TransactionType.INCOME -> "Пополнение"
            else -> "Разное"
        },
        amount = transaction.amount,
        type = transaction.type,
        modifier = modifier,
        onClick = onClick,
        categoryDetails = note,
        iconRes = when {
            isTransfer -> null
            category != null -> category.iconRes
            deletedCategoryName != null -> transaction.categoryIconResSnapshot?.takeIf { it.isNotBlank() } ?: fallbackIconRes
            else -> fallbackIconRes
        },
        categoryIcon = if (isTransfer) Icons.Default.SwapHoriz else null,
        iconBackgroundColor = when {
            isTransfer -> MaterialTheme.appColors.transferContainer
            deletedCategoryName != null -> MaterialTheme.colorScheme.surfaceVariant
            else -> null
        },
        iconTint = when {
            isTransfer -> MaterialTheme.appColors.transfer
            deletedCategoryName != null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            else -> null
        },
        titleContent = when {
            isTransfer -> {
                {
                    TransferRouteTitle(
                        sourceAccount = account,
                        sourceNameSnapshot = transaction.accountNameSnapshot,
                        targetAccount = targetAccount,
                        targetNameSnapshot = transaction.targetAccountNameSnapshot
                    )
                }
            }
            deletedCategoryName != null -> {
                {
                    DeletedEntityChip(
                        text = deletedCategoryName,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        contentDescription = "Удалённая категория, $deletedCategoryName",
                    )
                }
            }
            else -> null
        },
        trailingSubtitle = rightSubtitle,
        isAmountHidden = isAmountHidden,
    )
}

@Composable
private fun TransactionListRowPreviewContent() {
    val acc1 = remember { Account(id = "1", name = "Тинькофф Black", balance = Money(15_000_00L)) }
    val acc2 = remember { Account(id = "2", name = "ВТБ", balance = Money(5_000_00L)) }

    val expCategory = remember {
        Category(id = "1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries")
    }
    val incCategory = remember {
        Category(id = "2", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary")
    }

    val expenseTx = remember {
        Transaction(
            id = "1",
            amount = Money(1_450_00L),
            type = TransactionType.EXPENSE,
            categoryId = "1",
            accountId = "1",
            dateTime = System.currentTimeMillis(),
            note = "Перекрёсток на Ленина"
        )
    }

    val incomeTx = remember {
        Transaction(
            id = "2",
            amount = Money(55_000_00L),
            type = TransactionType.INCOME,
            categoryId = "2",
            accountId = "1",
            dateTime = System.currentTimeMillis(),
            note = "Аванс за ноябрь"
        )
    }

    val transferTx = remember {
        Transaction(
            id = "3",
            amount = Money(15_000_00L),
            type = TransactionType.TRANSFER,
            categoryId = "",
            accountId = "1",
            targetAccountId = "2",
            dateTime = System.currentTimeMillis(),
            note = "На отпуск"
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Расход (ACCOUNT)
        TransactionListRow(
            transaction = expenseTx,
            category = expCategory,
            account = acc1,
            trailingMode = TransactionTrailingMode.ACCOUNT
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

        // 2. Доход (TIME)
        TransactionListRow(
            transaction = incomeTx,
            category = incCategory,
            account = acc1,
            trailingMode = TransactionTrailingMode.TIME
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

        // 3. Перевод (DATE)
        TransactionListRow(
            transaction = transferTx,
            category = null,
            account = acc1,
            targetAccount = acc2,
            trailingMode = TransactionTrailingMode.DATE
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

        // 4. Удалённая категория с сохранённым снимком
        TransactionListRow(
            transaction = Transaction(
                id = "4",
                amount = Money(1_250_00L),
                type = TransactionType.EXPENSE,
                categoryId = "",
                accountId = "1",
                dateTime = System.currentTimeMillis(),
                note = "QA expense category",
                categoryNameSnapshot = "QA Books",
                categoryIconResSnapshot = "ic_category_shopping",
            ),
            category = null,
            account = acc1,
            trailingMode = TransactionTrailingMode.ACCOUNT
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

        // 5. Доход с удалённой категорией и длинным названием
        TransactionListRow(
            transaction = Transaction(
                id = "5",
                amount = Money(2_000_00L),
                type = TransactionType.INCOME,
                categoryId = "",
                accountId = null,
                dateTime = System.currentTimeMillis(),
                note = "QA income category",
                accountNameSnapshot = "QA Lifecycle",
                categoryNameSnapshot = "QA Bonus Очень длинное название",
                categoryIconResSnapshot = "ic_category_bonus",
            ),
            category = null,
            account = null,
            trailingMode = TransactionTrailingMode.ACCOUNT
        )
    }
}

@Preview(name = "Строки операций — Светлая тема", showBackground = true)
@Composable
private fun TransactionListRowLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            TransactionListRowPreviewContent()
        }
    }
}

@Preview(name = "Строки операций — Тёмная тема", showBackground = true)
@Composable
private fun TransactionListRowDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            TransactionListRowPreviewContent()
        }
    }
}