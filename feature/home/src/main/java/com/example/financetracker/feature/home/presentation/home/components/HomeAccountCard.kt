package com.example.financetracker.feature.home.presentation.home.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.uikit.components.account.AccountCardItem
import com.example.financetracker.core.uikit.components.account.AccountStyleRegistry


@Composable
fun HomeAccountCard(
    account: Account,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false
) {
    val accountStyle = remember(account.iconRes, account.type) {
        AccountStyleRegistry.getStyle(account.iconRes, account.type)
    }

    AccountCardItem(
        title = account.name,
        balance = account.balance,
        accountStyle = accountStyle,
        isDefault = account.isDefault,
        modifier = modifier,
        onClick = onClick,
        isBalanceHidden = isBalanceHidden,
    )
}