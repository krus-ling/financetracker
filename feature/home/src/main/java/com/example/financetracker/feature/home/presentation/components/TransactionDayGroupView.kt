package com.example.financetracker.feature.home.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionDayGroup
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.card.GroupedCardRow
import com.example.financetracker.core.uikit.components.card.groupedCardRowPosition
import com.example.financetracker.core.uikit.components.text.DateHeader
import com.example.financetracker.core.uikit.components.transaction.TransactionListRow
import com.example.financetracker.core.uikit.components.transaction.TransactionTrailingMode
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import kotlin.collections.get

/**
 * Для отображения группы дня внутри обычного скроллируемого Column (например, в шторках).
 */
@Composable
fun TransactionDayGroupView(
    dayGroup: TransactionDayGroup,
    categoriesMap: Map<String, Category>,
    account: Account?,
    modifier: Modifier = Modifier,
    targetAccount: Account? = null,
    accountsMap: Map<String, Account>? = null,
    headerHorizontalPadding: Dp = 0.dp,
    trailingMode: TransactionTrailingMode = TransactionTrailingMode.ACCOUNT,
    onTransactionClick: ((Transaction) -> Unit)? = null,
    isAmountHidden: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // Заголовок дня со сводкой за день
        DateHeader(
            title = dayGroup.dateTitle,
            dailyTotal = dayGroup.dailyTotal,
            horizontalPadding = headerHorizontalPadding,
            isAmountHidden = isAmountHidden,
        )

        TransactionDayCard(
            transactions = dayGroup.transactions,
            categoriesMap = categoriesMap,
            account = account,
            targetAccount = targetAccount,
            accountsMap = accountsMap,
            trailingMode = trailingMode,
            onTransactionClick = onTransactionClick,
            isAmountHidden = isAmountHidden,
        )
    }
}

/**
 * Для ленивого отображения группы дня внутри LazyColumn (на экранах HomeScreen и AccountDetailScreen).
 */
fun LazyListScope.transactionDayItems(
    dayGroup: TransactionDayGroup,
    categoriesMap: Map<String, Category>,
    accountsMap: Map<String, Account>,
    account: Account? = null,
    itemHorizontalPadding: Dp = 20.dp,
    onTransactionClick: (Transaction) -> Unit = {},
    trailingMode: TransactionTrailingMode = TransactionTrailingMode.ACCOUNT,
    isAmountHidden: Boolean = false,
) {
    item(
        key = "header_${dayGroup.dateTitle}",
        contentType = "day_header",
    ) {
        DateHeader(
            title = dayGroup.dateTitle,
            dailyTotal = dayGroup.dailyTotal,
            horizontalPadding = itemHorizontalPadding,
            isAmountHidden = isAmountHidden,
        )
    }

    if (dayGroup.transactions.isNotEmpty()) {
        val lastIndex = dayGroup.transactions.lastIndex
        itemsIndexed(
            items = dayGroup.transactions,
            key = { _, transaction -> transaction.id },
            contentType = { _, _ -> "transaction_row" },
        ) { index, transaction ->
            GroupedCardRow(
                position = groupedCardRowPosition(index, lastIndex),
                modifier = Modifier.padding(horizontal = itemHorizontalPadding),
            ) {
                TransactionListRow(
                    transaction = transaction,
                    category = categoriesMap[transaction.categoryId],
                    account = account ?: accountsMap[transaction.accountId],
                    targetAccount = accountsMap[transaction.targetAccountId],
                    trailingMode = trailingMode,
                    onClick = { onTransactionClick(transaction) },
                    isAmountHidden = isAmountHidden,
                )
            }
        }
    }

    item(
        key = "spacer_${dayGroup.dateTitle}",
        contentType = "day_spacer",
    ) {
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/** Расстояние до конца карточки дня, на котором подгружается следующая страница. */
internal val TransactionHistoryPrefetchDistance = 152.dp

/**
 * Проверяет близость к концу истории с учётом высоты последней видимой карточки дня.
 *
 * @param prefetchDistancePx Расстояние от нижнего края окна, на котором начинается подгрузка.
 */
internal fun LazyListLayoutInfo.isNearTransactionHistoryEnd(prefetchDistancePx: Int): Boolean {
    val lastVisible = visibleItemsInfo.lastOrNull() ?: return false
    return lastVisible.index >= totalItemsCount - 2 &&
        lastVisible.offset.toLong() + lastVisible.size <= viewportEndOffset.toLong() + prefetchDistancePx
}

/** Показывает операции одного дня в общей карточке с разделителями между строками. */
@Composable
private fun TransactionDayCard(
    transactions: List<Transaction>,
    categoriesMap: Map<String, Category>,
    account: Account?,
    accountsMap: Map<String, Account>?,
    trailingMode: TransactionTrailingMode,
    onTransactionClick: ((Transaction) -> Unit)?,
    isAmountHidden: Boolean,
    modifier: Modifier = Modifier,
    targetAccount: Account? = null,
) {
    if (transactions.isEmpty()) return
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column {
            transactions.forEachIndexed { index, transaction ->
                key(transaction.id) {
                    TransactionListRow(
                        transaction = transaction,
                        category = categoriesMap[transaction.categoryId],
                        account = account ?: accountsMap?.get(transaction.accountId),
                        targetAccount = targetAccount ?: accountsMap?.get(transaction.targetAccountId),
                        trailingMode = trailingMode,
                        onClick = onTransactionClick?.let { click -> { click(transaction) } },
                        isAmountHidden = isAmountHidden,
                    )
                    if (index < transactions.lastIndex) {
                        HorizontalDivider(
                            color = colors.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

// --- ТЕСТОВЫЕ ДАННЫЕ ДЛЯ ПРЕВЬЮ ---
private val sampleAccount = Account(id = "1", name = "Основная карта", balance = Money(86_700_00L))
private val sampleTargetAccount = Account(id = "2", name = "Накопления", balance = Money(150_000_00L))
private val sampleCategories = mapOf(
    "cat1" to Category(id = "cat1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries"),
    "cat2" to Category(id = "cat2", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary"),
    "cat3" to Category(id = "cat3", name = "Кафе", type = CategoryType.EXPENSE, iconRes = "ic_category_cafe"),
    "cat4" to Category(id = "cat4", name = "Транспорт", type = CategoryType.EXPENSE, iconRes = "ic_category_transport"),
)

private val sampleDays = listOf(
    // Несколько операций в одной карточке.
    TransactionDayGroup(
        dateTitle = "Сегодня",
        dailyTotal = Money(48_500_00L),
        transactions = listOf(
            Transaction(
                id = "1",
                amount = Money(1_500_00L),
                type = TransactionType.EXPENSE,
                categoryId = "cat1",
                accountId = "1",
                dateTime = System.currentTimeMillis(),
                note = "Супермаркет"
            ),
            Transaction(
                id = "2",
                amount = Money(50_000_00L),
                type = TransactionType.INCOME,
                categoryId = "cat2",
                accountId = "1",
                dateTime = System.currentTimeMillis(),
                note = "Аванс"
            )
        )
    ),
    // Одиночная операция без разделителя.
    TransactionDayGroup(
        dateTitle = "Вчера",
        dailyTotal = Money(-350_00L),
        transactions = listOf(
            Transaction(
                id = "3",
                amount = Money(350_00L),
                type = TransactionType.EXPENSE,
                categoryId = "cat3",
                accountId = "1",
                dateTime = System.currentTimeMillis() - 86400000L,
                note = "Кофе и круассан"
            )
        )
    ),
    // День 3: перевод на другой счёт и расход
    TransactionDayGroup(
        dateTitle = "20 ноября, пятница",
        dailyTotal = Money(-10_450_00L),
        transactions = listOf(
            Transaction(
                id = "4",
                amount = Money(10_000_00L),
                type = TransactionType.TRANSFER,
                categoryId = "",
                accountId = "1",
                targetAccountId = "2",
                dateTime = System.currentTimeMillis() - 172800000L,
                note = "В инвесткопилку"
            ),
            Transaction(
                id = "5",
                amount = Money(450_00L),
                type = TransactionType.EXPENSE,
                categoryId = "cat4",
                accountId = "1",
                dateTime = System.currentTimeMillis() - 172800000L,
                note = "Такси до дома"
            )
        )
    )
)
@Preview(name = "Light Theme - Multiple Days", showBackground = true)
@Composable
private fun TransactionDayGroupViewLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sampleDays.forEach { dayGroup ->
                    TransactionDayGroupView(
                        dayGroup = dayGroup,
                        categoriesMap = sampleCategories,
                        account = sampleAccount,
                        targetAccount = sampleTargetAccount,
                        headerHorizontalPadding = 0.dp
                    )
                }
            }
        }
    }
}
@Preview(name = "Dark Theme - Multiple Days", showBackground = true)
@Composable
private fun TransactionDayGroupViewDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sampleDays.forEach { dayGroup ->
                    TransactionDayGroupView(
                        dayGroup = dayGroup,
                        categoriesMap = sampleCategories,
                        account = sampleAccount,
                        targetAccount = sampleTargetAccount,
                        headerHorizontalPadding = 0.dp
                    )
                }
            }
        }
    }
}