package com.example.financetracker.core.uikit.util

import com.example.financetracker.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountFormatterTest {

    @Test
    fun `format formats money with grouped thousands and comma for kopecks`() {
        assertEquals("1 500", AmountFormatter.format(Money(150_000L)))
        assertEquals("1 500,50", AmountFormatter.format(Money(150_050L)))
        assertEquals("1 500,05", AmountFormatter.format(Money(150_005L)))
        assertEquals("-0,50", AmountFormatter.format(Money(-50L)))
        assertEquals("-1 250 000", AmountFormatter.format(Money(-1_250_000_00L)))
    }

    @Test
    fun `formatForInput formats money cleanly without trailing zeros`() {
        assertEquals("1500", AmountFormatter.formatForInput(Money(150_000L)))
        assertEquals("1500.5", AmountFormatter.formatForInput(Money(150_050L)))
        assertEquals("1500.05", AmountFormatter.formatForInput(Money(150_005L)))
        assertEquals("-0.5", AmountFormatter.formatForInput(Money(-50L)))
    }

    @Test
    fun `parseToMoneyOrNull parses string representations safely`() {
        assertEquals(Money(150_000L), AmountFormatter.parseToMoneyOrNull("1500"))
        assertEquals(Money(150_050L), AmountFormatter.parseToMoneyOrNull("1 500,50"))
        assertEquals(Money(150_050L), AmountFormatter.parseToMoneyOrNull("1500.5"))
        assertEquals(Money(-50L), AmountFormatter.parseToMoneyOrNull("-0.5"))
        assertNull(AmountFormatter.parseToMoneyOrNull("abc"))
    }

    @Test
    fun `toMoneyOrNull extension delegates to AmountFormatter`() {
        assertEquals(Money(150_000L), "1500".toMoneyOrNull())
        assertEquals(Money(150_050L), "1500.50".toMoneyOrNull())
        assertNull("invalid".toMoneyOrNull())
    }
}
