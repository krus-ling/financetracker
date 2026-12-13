package com.example.financetracker.feature.profile.presentation.monthlylimits.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.profile.R
import kotlin.math.roundToInt

/**
 * Показывает прогресс использования месячного лимита.
 *
 * При перерасходе шкала заполнена целиком, а процент может превышать 100.
 *
 * @param spent Сумма расходов за месяц.
 * @param limit Положительный месячный лимит.
 * @param showRemaining Показывает под шкалой расходы, лимит и остаток
 * либо сумму перерасхода.
 * @param isBalanceHidden При включении заменяет денежные суммы маской.
 * @param headerContent Содержимое слева от процента использования лимита.
 */
@Composable
internal fun MonthlyLimitProgress(
    spent: Money,
    limit: Money,
    showRemaining: Boolean = false,
    isBalanceHidden: Boolean = false,
    headerContent: @Composable () -> Unit,
) {
    val ratio = spent.minorUnits.toFloat() / limit.minorUnits.toFloat()
    val color = when {
        spent > limit -> MaterialTheme.colorScheme.error
        ratio >= 0.8f -> MaterialTheme.appColors.warn
        else -> MaterialTheme.appColors.income
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            headerContent()
        }
        Text(
            text = stringResource(R.string.monthly_limits_percent, (ratio * 100).roundToInt()),
            color = color,
            style = MaterialTheme.typography.labelMedium,
        )
    }

    LinearProgressIndicator(
        progress = { ratio.coerceIn(0f, 1f) },
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape,
            ),
        color = color,
        trackColor = Color.Transparent,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )

    if (showRemaining) {
        val remaining = limit - spent
        val status = when {
            remaining.isNegative -> stringResource(
                R.string.monthly_limits_exceeded,
                formatLimitAmount(remaining.abs(), isBalanceHidden),
            )
            remaining.isZero -> stringResource(R.string.monthly_limits_reached)
            else -> stringResource(
                R.string.monthly_limits_remaining,
                formatLimitAmount(remaining, isBalanceHidden),
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.monthly_limits_spent_of,
                    formatLimitAmount(spent, isBalanceHidden),
                    formatLimitAmount(limit, isBalanceHidden),
                ),
                modifier = Modifier.padding(end = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = if (remaining.isNegative) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Preview(name = "MonthlyLimitProgress - Light", showBackground = true)
@Composable
private fun MonthlyLimitProgressLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MonthlyLimitProgress(
                spent = Money.ofMajor(5_000),
                limit = Money.ofMajor(10_000),
                showRemaining = true,
            ) {
                Text(
                    text = "Продукты",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            MonthlyLimitProgress(
                spent = Money.ofMajor(8_500),
                limit = Money.ofMajor(10_000),
                showRemaining = true,
            ) {
                Text(
                    text = "Кафе и рестораны",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            MonthlyLimitProgress(
                spent = Money.ofMajor(12_000),
                limit = Money.ofMajor(10_000),
                showRemaining = true,
            ) {
                Text(
                    text = "Развлечения",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Preview(name = "MonthlyLimitProgress - Dark", showBackground = true)
@Composable
private fun MonthlyLimitProgressDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MonthlyLimitProgress(
                spent = Money.ofMajor(5_000),
                limit = Money.ofMajor(10_000),
                showRemaining = true,
            ) {
                Text(
                    text = "Продукты",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            MonthlyLimitProgress(
                spent = Money.ofMajor(8_500),
                limit = Money.ofMajor(10_000),
                showRemaining = true,
            ) {
                Text(
                    text = "Кафе и рестораны",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            MonthlyLimitProgress(
                spent = Money.ofMajor(12_000),
                limit = Money.ofMajor(10_000),
                showRemaining = true,
            ) {
                Text(
                    text = "Развлечения",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}
