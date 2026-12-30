package ru.krusling.limito.core.uikit.components.account

import androidx.annotation.DrawableRes
import ru.krusling.limito.core.model.AccountType
import ru.krusling.limito.core.uikit.R

/**
 * Возвращает идентификатор векторного ресурса иконки для соответствующего типа счёта.
 */
@DrawableRes
fun AccountType.getIconRes(): Int = when(this) {
    AccountType.CARD -> R.drawable.ic_account_card
    AccountType.CASH -> R.drawable.ic_account_cash
    AccountType.SAVINGS -> R.drawable.ic_account_savings
    AccountType.INVESTMENT -> R.drawable.ic_account_investment
    AccountType.OTHER -> R.drawable.ic_other
}