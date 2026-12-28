package com.example.financetracker.core.uikit.components.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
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
    trailingContent: (@Composable () -> Unit)? = null,
    isHidden: Boolean = false,
    subtitle: String? = null,
    incomeTitle: String? = null,
    incomeAmount: Money? = null,
    expenseTitle: String? = null,
    expenseAmount: Money? = null,
) {
    val colors = MaterialTheme.appColors
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.brand,
            contentColor = colors.onBrand
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Верхняя строка: заголовок и действие/статус
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = colors.onBrand.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailingContent?.invoke()
            }

            Spacer(Modifier.height(4.dp))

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
                    color = colors.onBrand.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Разделитель и доходы/расходы за месяц
            val showStats = incomeAmount != null || expenseAmount != null
            if (showStats) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(
                    color = colors.onBrand.copy(alpha = 0.2f),
                    thickness = 1.dp
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Доходы за месяц
                    if (incomeAmount != null) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = incomeTitle ?: "Доходы",
                                color = colors.onBrand.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(2.dp))
                            AmountText(
                                amount = incomeAmount,
                                type = TransactionType.INCOME,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onBrand,
                                isHidden = isHidden
                            )
                        }
                    }

                    // Расходы за месяц
                    if (expenseAmount != null) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = expenseTitle ?: "Расходы",
                                color = colors.onBrand.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(2.dp))
                            AmountText(
                                amount = expenseAmount,
                                type = TransactionType.EXPENSE,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onBrand,
                                isHidden = isHidden
                            )
                        }
                    }
                }
            }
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
                balance = Money(440_293_00L),
                subtitle = "Валютные счета пересчитаны по демо-курсу",
                trailingContent = {
                    Icon(
                        painter = painterResource(AppIcons.Eye),
                        contentDescription = "Скрыть баланс",
                        tint = MaterialTheme.appColors.onBrand.copy(alpha = 0.8f)
                    )
                },
                incomeTitle = "Доходы за май",
                incomeAmount = Money(76_625_00L),
                expenseTitle = "Расходы за май",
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
                balance = Money(440_293_00L),
                subtitle = "Валютные счета пересчитаны по демо-курсу",
                trailingContent = {
                    Icon(
                        painter = painterResource(AppIcons.Eye),
                        contentDescription = "Скрыть баланс",
                        tint = MaterialTheme.appColors.onBrand.copy(alpha = 0.8f)
                    )
                },
                incomeTitle = "Доходы за май",
                incomeAmount = Money(76_625_00L),
                expenseTitle = "Расходы за май",
                expenseAmount = Money(69_830_00L)
            )
        }
    }
}