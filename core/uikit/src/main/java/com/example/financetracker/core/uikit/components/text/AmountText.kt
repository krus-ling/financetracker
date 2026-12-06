package com.example.financetracker.core.uikit.components.text

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.IncomeGreen
import com.example.financetracker.core.uikit.theme.TransferBlue
import com.example.financetracker.core.uikit.util.AmountFormatter

/**
 * Универсальный компонент для отображения отформатированной денежной суммы.
 *
 * @param type Тип операции. Если равен null, сумма отображается без префиксов (`+`/`−`) с цветом текста по умолчанию.
 */
@Composable
fun AmountText(
    amount: Money,
    type: TransactionType?,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    currencySymbol: String = "₽",
    isHidden: Boolean = false,
    color: Color = Color.Unspecified
) {
    val formattedNumber = remember(amount) {
        AmountFormatter.format(amount.abs())
    }

    val prefix: String
    val textColor = if (color != Color.Unspecified) {
        prefix = when (type) {
            TransactionType.INCOME -> "+ "
            TransactionType.EXPENSE -> "− "
            TransactionType.TRANSFER -> ""
            null -> if (amount.isNegative) "– " else ""
        }
        color
    } else {
        when (type) {
            TransactionType.INCOME -> {
                prefix = "+ "
                IncomeGreen
            }
            TransactionType.EXPENSE -> {
                prefix = "− "
                MaterialTheme.colorScheme.onSurface
            }
            TransactionType.TRANSFER -> {
                prefix = ""
                TransferBlue
            }
            null -> {
                prefix = if (amount.isNegative) "– " else ""
                MaterialTheme.colorScheme.onSurface
            }
        }
    }

    val displayText = if (isHidden) {
        "•••• $currencySymbol"
    } else {
        "$prefix$formattedNumber $currencySymbol"
    }

    Text(
        text = displayText,
        modifier = modifier,
        style = style,
        color = textColor
    )
}

@Preview(name = "Light Preview", showBackground = true)
@Composable
fun AmountTextPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AmountText(
                amount = Money(15_000_00L),
                type = TransactionType.INCOME
            )
            AmountText(
                amount = Money(2_070_50L),
                type = TransactionType.EXPENSE
            )
            AmountText(
                amount = Money(5_000_00L),
                type = TransactionType.TRANSFER
            )
            AmountText(
                amount = Money(45_200_00L),
                type = null
            )
        }
    }
}

@Preview(name = "Dark Preview", showBackground = false)
@Composable
fun AmountTextDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AmountText(
                amount = Money(15_000_00L),
                type = TransactionType.INCOME
            )
            AmountText(
                amount = Money(2_070_50L),
                type = TransactionType.EXPENSE
            )
            AmountText(
                amount = Money(5_000_00L),
                type = TransactionType.TRANSFER
            )
            AmountText(
                amount = Money(45_200_00L),
                type = null,
                isHidden = true
            )
        }
    }
}
