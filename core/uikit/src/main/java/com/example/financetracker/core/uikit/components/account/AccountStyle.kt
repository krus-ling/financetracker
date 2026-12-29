package com.example.financetracker.core.uikit.components.account

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry

/**
 * Визуальный стиль счёта.
 *
 * При [isBrandBadge] иконка рисуется в цветах ресурса без применения [iconColor].
 * [accentColor] используется для подсветки и мягкой тени на экране счёта.
 */
data class AccountStyle(
    @DrawableRes val iconResId: Int,
    val backgroundColor: Color,
    val iconColor: Color,
    val isBrandBadge: Boolean = false,
    val accentColor: Color = iconColor,
)

data class AccountIconOption(
    val key: String,
    @DrawableRes val iconResId: Int,
    val defaultStyle: AccountStyle,
    val isBank: Boolean = false,
)

object AccountStyleRegistry {

    private const val DefaultIconKey = "ic_account_card"
    private const val OtherIconKey = "ic_other"
    private const val BankKeyPrefix = "ic_bank_"
    private val DefaultPreset = CategoryStyleRegistry.BackgroundPresets[0]

    val BankOptions: List<AccountIconOption> = listOf(
        bankOption("ic_bank_tbank", R.drawable.ic_bank_tbank, Color(0xFFFFDD2D)),
        bankOption("ic_bank_sber", R.drawable.ic_bank_sber, Color(0xFF21A038)),
        bankOption("ic_bank_alfa", R.drawable.ic_bank_alfa, Color(0xFFEF3124)),
        bankOption("ic_bank_vtb", R.drawable.ic_bank_vtb, Color(0xFF0A2896)),
        bankOption("ic_bank_ozon", R.drawable.ic_bank_ozon, Color(0xFF005BFF)),
        bankOption("ic_bank_yandex_pay", R.drawable.ic_bank_yandex_pay, Color(0xFFF8604C)),
        bankOption("ic_bank_sovcombank", R.drawable.ic_bank_sovcombank, Color(0xFF0047BB)),
        bankOption("ic_bank_raiffeisen", R.drawable.ic_bank_raiffeisen, Color(0xFFFEE600)),
        bankOption("ic_bank_gazprombank", R.drawable.ic_bank_gazprombank, Color(0xFF476BF0)),
        bankOption("ic_bank_yoomoney", R.drawable.ic_bank_yoomoney, Color(0xFF8B3FFD)),
        bankOption("ic_bank_wb", R.drawable.ic_bank_wb, Color(0xFFCB11AB)),
        bankOption("ic_bank_mts", R.drawable.ic_bank_mts, Color(0xFFE30611)),
        bankOption("ic_bank_psb", R.drawable.ic_bank_psb, Color(0xFFEA5616)),
        bankOption("ic_bank_rshb", R.drawable.ic_bank_rshb, Color(0xFF42AB44)),
        bankOption("ic_bank_uralsib", R.drawable.ic_bank_uralsib, Color(0xFF3B2682)),
        bankOption("ic_bank_otp", R.drawable.ic_bank_otp, Color(0xFF65B32E)),
        bankOption("ic_bank_mkb", R.drawable.ic_bank_mkb, Color(0xFFE01833)),
        bankOption("ic_bank_akbars", R.drawable.ic_bank_akbars, Color(0xFF009B3A)),
        bankOption("ic_bank_rsb", R.drawable.ic_bank_rsb, Color(0xFF414042)),
        bankOption("ic_bank_sinara", R.drawable.ic_bank_sinara, Color(0xFFE40134)),
    )

    val GeneralOptions: List<AccountIconOption> = listOf(
        generalOption(DefaultIconKey, R.drawable.ic_account_card),
        generalOption("ic_account_cash", R.drawable.ic_account_cash),
        generalOption("ic_account_savings", R.drawable.ic_account_savings),
        generalOption("ic_account_investment", R.drawable.ic_account_investment),
        generalOption("ic_account_wallet", R.drawable.ic_account_wallet),
        generalOption("ic_account_vault", R.drawable.ic_account_vault),
        generalOption("ic_account_crypto", R.drawable.ic_account_crypto),
        generalOption("ic_account_dollar", R.drawable.ic_account_dollar),
        generalOption("ic_account_euro", R.drawable.ic_account_euro),
        generalOption("ic_account_ruble", R.drawable.ic_account_ruble),
        generalOption("ic_account_credit", R.drawable.ic_account_credit),
        generalOption("ic_account_deposit", R.drawable.ic_account_deposit),
        generalOption("ic_account_coins", R.drawable.ic_account_coins),
        generalOption("ic_account_briefcase", R.drawable.ic_account_briefcase),
        generalOption("ic_account_family", R.drawable.ic_account_family),
        generalOption("ic_account_gem", R.drawable.ic_account_gem),
    )

    private val OptionsByKey = (
        BankOptions + GeneralOptions + generalOption(OtherIconKey, R.drawable.ic_other)
    ).associateBy { it.key }

    fun isBankKey(iconRes: String?): Boolean = extractBaseKey(iconRes).startsWith(BankKeyPrefix)

    fun extractBaseKey(iconRes: String?): String = iconRes?.substringBefore('|')?.trim().orEmpty()

    /**
     * Кодирует ключ и пользовательские цвета для хранения в `iconRes`.
     * Для банковских иконок сохраняется только ключ.
     */
    fun encodeIconRes(iconKey: String, backgroundColor: Color, iconColor: Color): String {
        val baseKey = extractBaseKey(iconKey).ifBlank { DefaultIconKey }
        if (isBankKey(baseKey)) return baseKey

        val backgroundHex = CategoryStyleRegistry.colorToHex6(backgroundColor)
        val iconHex = CategoryStyleRegistry.colorToHex6(iconColor)
        return "$baseKey|$backgroundHex|$iconHex"
    }

    /**
     * Восстанавливает стиль счёта. Для пустого или неизвестного ключа
     * использует иконку [accountType]. Банковские стили сохраняют фирменные цвета.
     */
    fun getStyle(iconRes: String?, accountType: AccountType = AccountType.CARD): AccountStyle {
        if (iconRes.isNullOrBlank()) return generalStyle(accountType.getIconRes())

        val option = OptionsByKey[extractBaseKey(iconRes)]
        if (option?.isBank == true) return option.defaultStyle

        val base = option?.defaultStyle ?: generalStyle(accountType.getIconRes())
        val parts = iconRes.split('|', limit = 4)
        val customBg = parts.getOrNull(1)?.let(CategoryStyleRegistry::parseColorHex)
        val customFg = parts.getOrNull(2)?.let(CategoryStyleRegistry::parseColorHex)
        if (customBg == null && customFg == null) return base

        val resolvedBg = customBg ?: base.backgroundColor
        val resolvedFg = customFg ?: base.iconColor
        val resolvedAccent = if (resolvedFg.luminance() > 0.85f) resolvedBg else resolvedFg

        return base.copy(
            backgroundColor = resolvedBg,
            iconColor = resolvedFg,
            accentColor = resolvedAccent,
        )
    }

    fun defaultIconKey(accountType: AccountType): String = when (accountType) {
        AccountType.CARD -> DefaultIconKey
        AccountType.CASH -> "ic_account_cash"
        AccountType.SAVINGS -> "ic_account_savings"
        AccountType.INVESTMENT -> "ic_account_investment"
        AccountType.OTHER -> OtherIconKey
    }

    private fun bankOption(
        key: String,
        @DrawableRes iconResId: Int,
        accentColor: Color,
    ): AccountIconOption = AccountIconOption(
        key = key,
        iconResId = iconResId,
        defaultStyle = AccountStyle(
            iconResId = iconResId,
            backgroundColor = Color.Transparent,
            iconColor = Color.Unspecified,
            isBrandBadge = true,
            accentColor = accentColor,
        ),
        isBank = true,
    )

    private fun generalOption(key: String, @DrawableRes iconResId: Int): AccountIconOption =
        AccountIconOption(key = key, iconResId = iconResId, defaultStyle = generalStyle(iconResId))

    private fun generalStyle(@DrawableRes iconResId: Int): AccountStyle = AccountStyle(
        iconResId = iconResId,
        backgroundColor = DefaultPreset.backgroundColor,
        iconColor = DefaultPreset.defaultIconColor,
    )
}
