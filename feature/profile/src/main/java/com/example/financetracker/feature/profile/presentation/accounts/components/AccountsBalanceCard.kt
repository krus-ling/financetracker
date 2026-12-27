package com.example.financetracker.feature.profile.presentation.accounts.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.text.AmountText
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.accounts.AccountTypeShare

/** Показывает общий баланс и доли положительных остатков по типам счетов. */
@Composable
internal fun AccountsBalanceCard(
    totalBalance: Money,
    distribution: List<AccountTypeShare>,
    isBalanceHidden: Boolean,
    onToggleBalanceVisibility: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.accounts_total_balance),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                IconButton(onClick = onToggleBalanceVisibility) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(colors.surfaceVariant, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isBalanceHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(
                                if (isBalanceHidden) R.string.accounts_show_balances_cd else R.string.accounts_hide_balances_cd,
                            ),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AmountText(
                amount = totalBalance,
                type = null,
                isHidden = isBalanceHidden,
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
            )

            if (distribution.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                AccountsDistribution(distribution)
            }
        }
    }
}

/** Рисует шкалу с непрерывными сегментами и легенду с фактическими процентами. */
@Composable
private fun AccountsDistribution(distribution: List<AccountTypeShare>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape),
    ) {
        distribution.forEach { share ->
            Box(
                modifier = Modifier
                    .weight(share.fraction.coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .background(distributionColor(share.type)),
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        distribution.forEach { share ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(distributionColor(share.type), CircleShape),
                )
                Text(
                    text = stringResource(share.type.accountsLabelRes(group = true)),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.accounts_distribution_percent, share.percent),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Возвращает цвет типа счёта для шкалы и легенды. */
@Composable
private fun distributionColor(type: AccountType): Color {
    val colors = MaterialTheme.appColors
    return when (type) {
        AccountType.CARD -> colors.primaryAccent
        AccountType.SAVINGS -> colors.transfer
        AccountType.CASH -> colors.warn
        AccountType.INVESTMENT -> colors.income
        AccountType.OTHER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}
