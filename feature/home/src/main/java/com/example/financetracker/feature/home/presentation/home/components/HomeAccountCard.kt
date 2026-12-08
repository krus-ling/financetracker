package com.example.financetracker.feature.home.presentation.home.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.uikit.components.account.AccountCardItem
import com.example.financetracker.core.uikit.components.account.getIconRes


@Composable
fun HomeAccountCard(
    account: Account,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false
) {
    AccountCardItem(
        title = account.name,
        balance = account.balance,
        accountIcon = account.type.getIconRes(),
        isDefault = account.isDefault,
        modifier = modifier,
        onClick = onClick,
        isBalanceHidden = isBalanceHidden,
    )
}