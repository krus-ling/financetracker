package com.example.financetracker.core.uikit.util

import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.util.AmountExpressionEvaluator.applyKey
import com.example.financetracker.core.uikit.util.AmountExpressionEvaluator.evaluate
import com.example.financetracker.core.uikit.util.AmountExpressionEvaluator.formatForDisplay
import com.example.financetracker.core.uikit.util.AmountExpressionEvaluator.hasOperator
import com.example.financetracker.core.uikit.util.AmountExpressionResult.Empty
import com.example.financetracker.core.uikit.util.AmountExpressionResult.Success
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Проверяет вычисления и обработку клавиш в [AmountExpressionEvaluator]. */
class AmountExpressionEvaluatorTest {

    /** Проверяет приоритет операций, пробелы в числах, десятичную запятую и операторы ASCII. */
    @Test
    fun `evaluate respects precedence and accepts alternative operator symbols`() {
        assertEquals(Success(Money(710_00L), "710", hasOperator = true), evaluate("350+180×2"))
        assertEquals(Success(Money(275_00L), "275", hasOperator = true), evaluate("100+200−50×2÷4"))
        assertEquals(Success(Money(275_00L), "275", hasOperator = true), evaluate("100+200-50*2/4"))
        assertEquals(
            Success(Money(1_501_00L), "1 501", hasOperator = true),
            evaluate("1 000 + 250,50 * 2"),
        )
    }

    /** Проверяет округление половины копейки вверх и сохранение точности между операциями. */
    @Test
    fun `evaluate rounds half up to kopecks after chained operations`() {
        assertEquals(Success(Money(33_33L), "33,33", hasOperator = true), evaluate("100÷3"))
        assertEquals(Success(Money(16_67L), "16,67", hasOperator = true), evaluate("100÷6"))
        assertEquals(Success(Money(13L), "0,13", hasOperator = true), evaluate("1÷8"))
        assertEquals(Success(Money(100_00L), "100", hasOperator = true), evaluate("100÷3×3"))
    }

    /** Проверяет пустой ввод, одиночное число, предпросмотр после оператора и нулевой итог. */
    @Test
    fun `evaluate handles empty input numbers trailing operators and zero`() {
        assertEquals(Empty, evaluate(""))
        assertEquals(Empty, evaluate("   "))
        assertEquals(Success(Money(1_500_00L), "1 500", hasOperator = false), evaluate("1500"))
        assertEquals(Success(Money(1_500_00L), "1 500", hasOperator = true), evaluate("1500+"))
        assertEquals(Success(Money.ZERO, "0", hasOperator = true), evaluate("100−100"))
    }

    /** Проверяет точную причину отказа и допустимость максимальной суммы до копейки. */
    @Test
    fun `evaluate distinguishes arithmetic errors overflow and invalid input`() {
        assertEquals(
            Success(Money(999_999_999_99L), "999 999 999,99", hasOperator = false),
            evaluate("999999999.99"),
        )
        val cases = mapOf(
            ExpressionError.DIVISION_BY_ZERO to listOf("100÷0", "50+10÷0.00"),
            ExpressionError.NEGATIVE_RESULT to listOf("100−200", "10−50+20"),
            ExpressionError.OVERFLOW to listOf("999999999+1", "100000×100000"),
            ExpressionError.INVALID to listOf(".", "100++200", "100+.", "abc"),
        )
        for ((reason, expressions) in cases) {
            for (expression in expressions) {
                assertEquals(expression, AmountExpressionResult.Error(reason), evaluate(expression))
            }
        }
    }

    /** Проверяет замену ведущего нуля и ограничения на разряды и разделители последнего числа. */
    @Test
    fun `applyKey limits digits and decimal separators per operand`() {
        assertEquals("5", applyKey("0", CalculatorKey.Digit(5)))
        assertEquals("10+7", applyKey("10+0", CalculatorKey.Digit(7)))
        assertEquals("123456789", applyKey("123456789", CalculatorKey.Digit(0)))
        assertEquals("123456789", applyKey("12 345 678", CalculatorKey.Digit(9)))
        assertEquals("0.", applyKey("", CalculatorKey.Decimal))
        assertEquals("10+0.", applyKey("10+", CalculatorKey.Decimal))
        assertEquals("12.", applyKey("12", CalculatorKey.Decimal))
        assertEquals("12.3", applyKey("12.3", CalculatorKey.Decimal))
        assertEquals("12,3", applyKey("12,3", CalculatorKey.Decimal))
        assertEquals("12.34", applyKey("12.34", CalculatorKey.Digit(5)))
        assertEquals("123456789.5", applyKey("123456789.", CalculatorKey.Digit(5)))
    }

    /** Проверяет, что клавиша «00» добавляет только доступные разряды и не дублирует ведущий ноль. */
    @Test
    fun `applyKey fits double zero into the remaining digits`() {
        assertEquals("0", applyKey("", CalculatorKey.DoubleZero))
        assertEquals("0", applyKey("0", CalculatorKey.DoubleZero))
        assertEquals("1200", applyKey("12", CalculatorKey.DoubleZero))
        assertEquals("12.50", applyKey("12.5", CalculatorKey.DoubleZero))
        assertEquals("12.50", applyKey("12.50", CalculatorKey.DoubleZero))
        assertEquals("123456780", applyKey("12345678", CalculatorKey.DoubleZero))
    }

    /** Проверяет замену оператора, удаление незавершённого разделителя и очистку ввода. */
    @Test
    fun `applyKey replaces operators and handles backspace and clear`() {
        val add = CalculatorKey.Operator(CalculatorOperator.ADD)
        val multiply = CalculatorKey.Operator(CalculatorOperator.MULTIPLY)
        assertEquals("", applyKey("", add))
        assertEquals(".", applyKey(".", add))
        assertEquals(",", applyKey(",", add))
        assertEquals("100×", applyKey("100+", multiply))
        assertEquals("100+", applyKey("100.", add))
        assertEquals("100+", applyKey("100", add))
        assertEquals("100+", applyKey("100+2", CalculatorKey.Backspace))
        assertEquals("", applyKey("", CalculatorKey.Backspace))
        assertEquals("", applyKey("100+2", CalculatorKey.Clear))
    }

    /** Проверяет формат результата для дальнейшего ввода и сохранение ошибочного выражения. */
    @Test
    fun `applyKey evaluates valid expressions and keeps errors editable`() {
        assertEquals("710", applyKey("350+180×2", CalculatorKey.Equals))
        assertEquals("33.33", applyKey("100÷3", CalculatorKey.Equals))
        assertEquals("100÷0", applyKey("100÷0", CalculatorKey.Equals))
        assertEquals("10−50", applyKey("10−50", CalculatorKey.Equals))
    }

    /** Проверяет группировку каждого числа и распознавание операторов при выборе клавиши «=». */
    @Test
    fun `display groups operands and detects trailing and ASCII operators`() {
        assertEquals("12 500 + 3 400,5", formatForDisplay("12500+3400.5"))
        assertEquals("1 000 ×", formatForDisplay("1000×"))
        assertFalse(hasOperator("1500"))
        assertTrue(hasOperator("1500+"))
        assertTrue(hasOperator("1500/2"))
    }

    /** Проверяет получение суммы при сохранении формы без нажатия «=», включая нулевой баланс. */
    @Test
    fun `evaluateToMoneyOrNull returns money only for successful calculations`() {
        assertEquals(710_00L, "350+180×2".evaluateToMoneyOrNull()?.minorUnits)
        assertEquals(0L, "100−100".evaluateToMoneyOrNull()?.minorUnits)
        assertNull("".evaluateToMoneyOrNull())
        assertNull("100÷0".evaluateToMoneyOrNull())
        assertNull("10−50".evaluateToMoneyOrNull())
        assertNull("999999999+1".evaluateToMoneyOrNull())
        assertNull("abc".evaluateToMoneyOrNull())
    }

    /** Проверяет поддержку отрицательного баланса при `allowNegative = true` и запрет по умолчанию. */
    @Test
    fun `evaluate supports negative balances only when allowNegative is enabled`() {
        assertEquals(
            Success(Money(-530_00L), "-530", hasOperator = false),
            evaluate("-530", allowNegative = true),
        )
        assertEquals(
            Success(Money(-330_00L), "-330", hasOperator = true),
            evaluate("-530+200", allowNegative = true),
        )
        assertEquals(
            Success(Money(-400_00L), "-400", hasOperator = true),
            evaluate("100−500", allowNegative = true),
        )
        assertEquals(Empty, evaluate("−", allowNegative = true))
        assertEquals(
            AmountExpressionResult.Error(ExpressionError.INVALID),
            evaluate("--5", allowNegative = true),
        )
        assertEquals(
            AmountExpressionResult.Error(ExpressionError.OVERFLOW),
            evaluate("-999999999-1", allowNegative = true),
        )
        assertEquals(-530_00L, "-530".evaluateToMoneyOrNull(allowNegative = true)?.minorUnits)
        assertEquals(
            AmountExpressionResult.Error(ExpressionError.INVALID),
            evaluate("-530"),
        )
        assertEquals(
            AmountExpressionResult.Error(ExpressionError.NEGATIVE_RESULT),
            evaluate("100−500"),
        )
    }

    /** Проверяет ввод ведущего минуса, ограничения разрядов и форматирование при `allowNegative = true`. */
    @Test
    fun `applyKey and display handle leading minus when allowNegative is enabled`() {
        val subtract = CalculatorKey.Operator(CalculatorOperator.SUBTRACT)
        val add = CalculatorKey.Operator(CalculatorOperator.ADD)
        assertEquals("−", applyKey("", subtract, allowNegative = true))
        assertEquals("−", applyKey("−", add, allowNegative = true))
        assertEquals("−5", applyKey("−0", CalculatorKey.Digit(5), allowNegative = true))
        assertEquals("−0.", applyKey("−", CalculatorKey.Decimal, allowNegative = true))
        assertEquals("−0", applyKey("−", CalculatorKey.DoubleZero, allowNegative = true))
        assertEquals("−.", applyKey("−.", add, allowNegative = true))
        assertEquals("−0+", applyKey("−0.", add, allowNegative = true))
        assertEquals(
            "−123456789",
            applyKey("−123456789", CalculatorKey.Digit(0), allowNegative = true),
        )
        assertEquals("-400", applyKey("100−500", CalculatorKey.Equals, allowNegative = true))
        assertEquals("−1 500,5", formatForDisplay("-1500.5", allowNegative = true))
        assertEquals("−530 + 200", formatForDisplay("-530+200", allowNegative = true))
        assertEquals("−", formatForDisplay("-", allowNegative = true))
        assertFalse(hasOperator("-530", allowNegative = true))
        assertFalse(hasOperator("−", allowNegative = true))
        assertTrue(hasOperator("-530+200", allowNegative = true))
    }
}
