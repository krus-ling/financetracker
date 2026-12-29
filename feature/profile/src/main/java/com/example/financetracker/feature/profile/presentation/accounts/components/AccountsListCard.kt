package com.example.financetracker.feature.profile.presentation.accounts.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.uikit.components.account.AccountIcon
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.text.AmountText
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.components.ProfileSectionCountHeader
import com.example.financetracker.feature.profile.presentation.profile.components.ProfileItemCard

/** Отображает активные счета в одной карточке в порядке репозитория. */
@Composable
internal fun AccountsListCard(
    accounts: List<Account>,
    isBalanceHidden: Boolean,
    onAccountClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ProfileSectionCountHeader(
            title = stringResource(R.string.accounts_section_title),
            countLabel = pluralStringResource(
                R.plurals.profile_accounts_plural,
                accounts.size,
                accounts.size,
            ),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
        ) {
            Column {
                accounts.forEachIndexed { index, account ->
                    key(account.id) {
                        AccountRow(account, isBalanceHidden, onClick = { onAccountClick(account.id) })
                        if (index < accounts.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                                color = colors.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Показывает название, тип и остаток счёта и открывает его детали по нажатию. */
@Composable
private fun AccountRow(
    account: Account,
    isBalanceHidden: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccountIcon(
            iconRes = account.iconRes,
            accountType = account.type,
            size = 42.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (account.isDefault) {
                    DefaultAccountBadge()
                }
            }
            Text(
                text = stringResource(account.type.accountsLabelRes()),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        AmountText(
            amount = account.balance,
            type = null,
            isHidden = isBalanceHidden,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
        )
    }
}

/** Отмечает основной счёт звёздочкой и текстовой подписью. */
@Composable
private fun DefaultAccountBadge() {
    val starColor = MaterialTheme.appColors.star
    Row(
        modifier = Modifier
            .background(starColor.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 6.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(AppIcons.StarFilled),
            contentDescription = null,
            modifier = Modifier.size(11.dp),
            tint = starColor,
        )
        Text(
            text = stringResource(R.string.accounts_default_badge),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Показывает количество удалённых счетов и открывает корзину. */
@Composable
internal fun DeletedAccountsCard(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        ProfileItemCard(
            title = stringResource(R.string.accounts_deleted_title),
            subtitle = stringResource(R.string.accounts_deleted_subtitle),
            iconRes = AppIcons.Delete,
            onClick = onClick,
            iconTint = colors.onSurfaceVariant,
            iconBackgroundColor = colors.surfaceVariant,
            badgeText = count.toString(),
            badgeContainerColor = colors.surfaceVariant,
            badgeContentColor = colors.onSurfaceVariant,
        )
    }
}

/** Название типа в карточке счёта или в легенде распределения. */
@StringRes
internal fun AccountType.accountsLabelRes(group: Boolean = false): Int = when (this) {
    AccountType.CARD -> if (group) R.string.accounts_type_cards else R.string.accounts_type_card
    AccountType.SAVINGS -> R.string.accounts_type_savings
    AccountType.CASH -> R.string.accounts_type_cash
    AccountType.INVESTMENT -> R.string.accounts_type_investment
    AccountType.OTHER -> R.string.accounts_type_other
}
