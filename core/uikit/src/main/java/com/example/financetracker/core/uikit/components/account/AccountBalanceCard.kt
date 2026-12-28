package com.example.financetracker.core.uikit.components.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.text.AmountText
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

/**
 * Универсальная фирменная карточка баланса.
 * Используется:
 * 1. На главном экране (общий баланс + доходы/расходы за месяц).
 * 2. На детальном экране счёта (баланс счёта + звёздочка).
 * 3. На детальном экране удалённого счёта в корзине (баланс + плашка «В корзине»).
 */
@Composable
fun AccountBalanceCard(
    title: String,
    balance: Money,
    modifier: Modifier = Modifier,
    periodBadge: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    isHidden: Boolean = false,
    subtitle: String? = null,
    incomeTitle: String? = null,
    incomeAmount: Money? = null,
    expenseTitle: String? = null,
    expenseAmount: Money? = null,
) {
    val colors = MaterialTheme.appColors
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardShape = RoundedCornerShape(24.dp)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = cardShape,
                ambientColor = colors.brand.copy(alpha = if (isDark) 0.45f else 0.30f),
                spotColor = colors.brand.copy(alpha = if (isDark) 0.50f else 0.36f),
            ),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = colors.brand,
            contentColor = colors.onBrand
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Верхняя строка: заголовок, пилюля периода и действие/статус
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        color = colors.onBrand.copy(alpha = 0.86f),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!periodBadge.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = colors.onBrand.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = periodBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onBrand,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                trailingContent?.invoke()
            }

            Spacer(Modifier.height(6.dp))

            // Основная сумма
            AmountText(
                amount = balance,
                type = null,
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.onBrand,
                isHidden = isHidden,
            )

            // Подпись под суммой
            if (!subtitle.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.onBrand.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Плитки доходов и расходов за месяц
            val showStats = incomeAmount != null || expenseAmount != null
            if (showStats) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (incomeAmount != null) {
                        BalanceStatTile(
                            title = incomeTitle ?: stringResource(R.string.account_summary_income),
                            amount = incomeAmount,
                            type = TransactionType.INCOME,
                            isHidden = isHidden,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (expenseAmount != null) {
                        BalanceStatTile(
                            title = expenseTitle ?: stringResource(R.string.account_summary_expense),
                            amount = expenseAmount,
                            type = TransactionType.EXPENSE,
                            isHidden = isHidden,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceStatTile(
    title: String,
    amount: Money,
    type: TransactionType,
    isHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.appColors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.onBrand.copy(alpha = 0.12f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                color = colors.onBrand.copy(alpha = 0.80f),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AmountText(
                amount = amount,
                type = type,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onBrand,
                isHidden = isHidden,
            )
        }
    }
}

@Preview(name = "1. Главный экран (Общий баланс)", showBackground = true)
@Composable
private fun AccountBalanceCardHomePreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            AccountBalanceCard(
                title = "Общий баланс",
                periodBadge = "Декабрь",
                balance = Money(440_293_00L),
                trailingContent = {
                    Icon(
                        painter = painterResource(AppIcons.Eye),
                        contentDescription = "Скрыть баланс",
                        tint = MaterialTheme.appColors.onBrand
                    )
                },
                incomeAmount = Money(76_625_00L),
                expenseAmount = Money(69_830_00L)
            )
        }
    }
}
@Preview(name = "2. Экран счёта (Со звёздочкой)", showBackground = true)
@Composable
private fun AccountBalanceCardDetailPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            AccountBalanceCard(
                title = "Текущий баланс · Карта",
                balance = Money(125_000_00L),
                trailingContent = {
                    Text("⭐", style = MaterialTheme.typography.titleLarge)
                }
            )
        }
    }
}
@Preview(name = "3. Удалённый счёт (В корзине)", showBackground = true)
@Composable
private fun AccountBalanceCardDeletedPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            AccountBalanceCard(
                title = "Текущий баланс · Карта",
                balance = Money(4_000_00L),
                trailingContent = {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.appColors.onBrand.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "В корзине",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.appColors.onBrand,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        }
    }
}

@Preview(name = "4. Главный экран (Общий баланс) dark", showBackground = true,
    backgroundColor = 0xFF121816
)
@Composable
private fun AccountBalanceCardHomeDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            AccountBalanceCard(
                title = "Общий баланс",
                periodBadge = "Декабрь",
                balance = Money(440_293_00L),
                trailingContent = {
                    Icon(
                        painter = painterResource(AppIcons.Eye),
                        contentDescription = "Скрыть баланс",
                        tint = MaterialTheme.appColors.onBrand
                    )
                },
                incomeAmount = Money(76_625_00L),
                expenseAmount = Money(69_830_00L)
            )
        }
    }
}

@Preview(name = "5. Главный экран — крупный шрифт", widthDp = 360, fontScale = 1.3f, showBackground = true)
@Composable
private fun AccountBalanceCardHomeLargeFontPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            AccountBalanceCard(
                title = "Общий баланс",
                periodBadge = "Декабрь",
                balance = Money(5_359_805_00L),
                trailingContent = {
                    Icon(
                        painter = painterResource(AppIcons.Eye),
                        contentDescription = "Скрыть баланс",
                        tint = MaterialTheme.appColors.onBrand
                    )
                },
                incomeAmount = Money(142_000_00L),
                expenseAmount = Money(54_320_00L)
            )
        }
    }
}