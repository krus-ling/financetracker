package com.example.financetracker.core.uikit.components.account

import androidx.compose.ui.graphics.Color
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.uikit.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-тесты каталогов и восстановления сохранённых стилей счёта в [AccountStyleRegistry].
 */
class AccountStyleRegistryTest {

    /**
     * Проверяет количество и уникальность ключей в обоих каталогах и префикс банковских иконок.
     */
    @Test
    fun catalogsHaveExpectedSizesAndUniqueKeys() {
        val banks = AccountStyleRegistry.BankOptions
        val general = AccountStyleRegistry.GeneralOptions

        assertEquals(20, banks.size)
        assertTrue(banks.all { it.key.startsWith("ic_bank_") })
        assertEquals(banks.size, banks.distinctBy { it.key }.size)
        assertEquals(16, general.size)
        assertEquals(general.size, general.distinctBy { it.key }.size)
    }

    /**
     * Проверяет выбор обычной иконки по типу счёта для отсутствующего или пустого ключа.
     */
    @Test
    fun getStyle_nullOrBlank_fallsBackToAccountTypeIcon() {
        for (type in AccountType.entries) {
            for (key in listOf(null, "", "   ")) {
                val style = AccountStyleRegistry.getStyle(key, type)

                assertEquals(type.name, type.getIconRes(), style.iconResId)
                assertFalse(type.name, style.isBrandBadge)
            }
        }
    }

    /**
     * Проверяет фирменный акцент Т-Банка и сохранение стиля Сбера при переданных цветах.
     */
    @Test
    fun getStyle_bankKey_returnsBrandBadgeAndAccent() {
        val tBank = AccountStyleRegistry.getStyle("ic_bank_tbank")
        val expectedSberStyle = AccountStyleRegistry.BankOptions.single { it.key == "ic_bank_sber" }.defaultStyle
        val storedSberStyle = AccountStyleRegistry.getStyle("ic_bank_sber|000000|FFFFFF")

        assertTrue(tBank.isBrandBadge)
        assertEquals(R.drawable.ic_bank_tbank, tBank.iconResId)
        assertEquals(Color(0xFFFFDD2D), tBank.accentColor)
        assertEquals(expectedSberStyle, storedSberStyle)
    }

    /**
     * Проверяет кодирование обычной иконки с цветами и банковской иконки только ключом.
     */
    @Test
    fun encodeIconRes_distinguishesBankAndGeneralIcons() {
        assertEquals(
            "ic_bank_alfa",
            AccountStyleRegistry.encodeIconRes("ic_bank_alfa", Color.Black, Color.White),
        )
        assertEquals(
            "ic_account_wallet|0F5C4A|FFFFFF",
            AccountStyleRegistry.encodeIconRes("ic_account_wallet", Color(0xFF0F5C4A), Color.White),
        )
    }

    /**
     * Проверяет применение пользовательских цветов и выбор цвета подложки для акцента белой иконки.
     */
    @Test
    fun getStyle_customGeneralIcon_appliesCustomColorsAndWhiteLuminanceFallback() {
        val orange = AccountStyleRegistry.getStyle("ic_account_wallet|FAEEE1|E0892B")
        val white = AccountStyleRegistry.getStyle("ic_account_wallet|0F5C4A|FFFFFF")

        assertEquals(R.drawable.ic_account_wallet, orange.iconResId)
        assertEquals(Color(0xFFFAEEE1), orange.backgroundColor)
        assertEquals(Color(0xFFE0892B), orange.iconColor)
        assertEquals(Color(0xFFE0892B), orange.accentColor)
        assertEquals(Color(0xFF0F5C4A), white.backgroundColor)
        assertEquals(Color.White, white.iconColor)
        assertEquals(Color(0xFF0F5C4A), white.accentColor)
    }

    /**
     * Проверяет сохранение пользовательских цветов, когда неизвестный ключ заменяется иконкой типа счёта.
     */
    @Test
    fun getStyle_unknownKey_fallsBackToTypeAndKeepsCustomColors() {
        val style = AccountStyleRegistry.getStyle("ic_unknown|D3E7E0|0F5C4A", AccountType.CASH)

        assertEquals(R.drawable.ic_account_cash, style.iconResId)
        assertEquals(Color(0xFFD3E7E0), style.backgroundColor)
        assertEquals(Color(0xFF0F5C4A), style.iconColor)
        assertEquals(Color(0xFF0F5C4A), style.accentColor)
    }

    /**
     * Проверяет ключ каждого типа счёта и его соответствие резервному drawable, включая «Другое».
     */
    @Test
    fun defaultIconKey_mapsAllAccountTypes() {
        val expectedKeys = mapOf(
            AccountType.CARD to "ic_account_card",
            AccountType.CASH to "ic_account_cash",
            AccountType.SAVINGS to "ic_account_savings",
            AccountType.INVESTMENT to "ic_account_investment",
            AccountType.OTHER to "ic_other",
        )

        for (type in AccountType.entries) {
            val key = AccountStyleRegistry.defaultIconKey(type)

            assertEquals(expectedKeys.getValue(type), key)
            assertEquals(type.getIconRes(), AccountStyleRegistry.getStyle(key).iconResId)
        }
    }
}
