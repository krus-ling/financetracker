package com.example.financetracker.core.uikit.components.text

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Заголовок дня в ленте операций со сводкой доходов/расходов за день.
 *
 * @param title Текст дня («Сегодня», «Вчера», «12 мая, вторник»).
 * @param dailyTotal Чистый итог дня (доходы минус расходы).
 */
@Composable
fun DateHeader(
    title: String,
    dailyTotal: Money,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
    isAmountHidden: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Если за день были доходы или расходы (итог не 0), выводим красивый AmountText
        if (!dailyTotal.isZero) {
            val type = if (dailyTotal.isPositive) TransactionType.INCOME else TransactionType.EXPENSE
            AmountText(
                amount = dailyTotal.abs(),
                type = type,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                isHidden = isAmountHidden,
            )
        }
    }
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun DateHeaderPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            Column {
                DateHeader(
                    title = "Сегодня",
                    dailyTotal = Money(3_740_00L)
                )
                DateHeader(
                    title = "Вчера",
                    dailyTotal = Money(-1_250_50L)
                )
                DateHeader(
                    title = "12 мая, вторник",
                    dailyTotal = Money.ZERO
                )
            }
        }
    }
}

@Preview(name = "Dark Theme", showBackground = true)
@Composable
private fun DateHeaderDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            Column {
                DateHeader(
                    title = "Сегодня",
                    dailyTotal = Money(3_740_00L)
                )
                DateHeader(
                    title = "Вчера",
                    dailyTotal = Money(-1_250_50L)
                )
                DateHeader(
                    title = "12 мая, вторник",
                    dailyTotal = Money.ZERO
                )
            }
        }
    }
}