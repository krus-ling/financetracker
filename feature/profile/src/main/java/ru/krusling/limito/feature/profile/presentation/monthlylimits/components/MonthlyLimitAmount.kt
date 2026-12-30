package ru.krusling.limito.feature.profile.presentation.monthlylimits.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.krusling.limito.core.model.Money
import ru.krusling.limito.core.uikit.util.AmountFormatter
import ru.krusling.limito.feature.profile.R

/**
 * Возвращает число или маску для подстановки в строку с обозначением валюты.
 *
 * @param amount Денежная сумма.
 * @param isBalanceHidden Признак скрытия денежных сумм.
 */
@Composable
internal fun formatLimitAmount(amount: Money, isBalanceHidden: Boolean): String =
    if (isBalanceHidden) {
        stringResource(R.string.monthly_limits_hidden_amount)
    } else {
        AmountFormatter.format(amount)
    }
