package com.example.financetracker.core.uikit.util

import com.example.financetracker.core.model.Money
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Арифметические операции калькулятора.
 *
 * @property symbol Символ, который отображается на клавише и в выражении.
 */
enum class CalculatorOperator(val symbol: Char) {
    ADD('+'),
    SUBTRACT('−'),
    MULTIPLY('×'),
    DIVIDE('÷')
}

/** Клавиши встроенной клавиатуры-калькулятора */
sealed interface CalculatorKey {
    /** Вводит одну цифру. [value] должен быть в диапазоне от 0 до 9. */
    data class Digit(val value: Int) : CalculatorKey {
        init {
            require(value in 0..9) { "Digit value must be in 0..9, got $value" }
        }
    }
    /** Дописывает нули в пределах доступных разрядов текущего числа. */
    data object DoubleZero : CalculatorKey
    /** Начинает дробную часть текущего числа. */
    data object Decimal : CalculatorKey
    /** Добавляет выбранную операцию или заменяет последний оператор. */
    data class Operator(val operator: CalculatorOperator) : CalculatorKey
    /** Удаляет последний символ выражения. */
    data object Backspace : CalculatorKey
    /** Очищает выражение целиком. */
    data object Clear : CalculatorKey
    /** Заменяет корректное выражение вычисленной суммой. */
    data object Equals : CalculatorKey
}

/** Причина ошибки при вычислении выражения суммы. */
enum class ExpressionError {
    DIVISION_BY_ZERO,
    NEGATIVE_RESULT,
    OVERFLOW,
    INVALID,
}

/** Результат вычисления арифметического выражения суммы. */
sealed interface AmountExpressionResult {
    /** Выражение пока не содержит числа для вычисления. */
    data object Empty : AmountExpressionResult
    /**
     * Выражение успешно вычислено.
     *
     * @property money Сумма после округления до копеек.
     * @property formatted Сумма для отображения без знака валюты.
     * @property hasOperator В исходном выражении был хотя бы один оператор.
     */
    data class Success(
        val money: Money,
        val formatted: String,
        val hasOperator: Boolean,
    ) : AmountExpressionResult
    /** Вычисление завершилось ошибкой с причиной [reason]. */
    data class Error(val reason: ExpressionError) : AmountExpressionResult
}

/**
 * Вычислитель математических выражений сумм для клавиатуры-калькулятора.
 */
object AmountExpressionEvaluator {

    private val OPERATOR_CHARS = setOf('+', '−', '-', '×', '*', '÷', '/')
    private const val MAX_INTEGER_DIGITS = 9
    private const val MAX_DECIMAL_DIGITS = 2
    private const val DIVISION_SCALE = 10
    private val MAX_MINOR_UNITS = BigDecimal(999_999_999_99L)

    /** Число или оператор в разобранном выражении. */
    private sealed interface Token {
        data class Number(val text: String) : Token
        data class Operator(val value: CalculatorOperator) : Token
    }

    /**
     * Проверяет наличие любого из бинарных математических операторов в строке выражения
     * (учитывает как типографские символы `+`, `−`, `×`, `÷`, так и ASCII `-`, `*`, `/`).
     * При [allowNegative] = `true` ведущий минус первого числа знаком оператора не считается.
     */
    fun hasOperator(raw: String, allowNegative: Boolean = false): Boolean {
        val compact = raw.filterNot { it.isWhitespace() }
        if (compact.isEmpty()) return false
        val body = if (allowNegative && compact.first().isMinusSign()) {
            compact.drop(1)
        } else {
            compact
        }
        return body.any { it in OPERATOR_CHARS }
    }

    /**
     * Вычисляет выражение с обычным приоритетом операций и округляет итог
     * до копеек по правилу [RoundingMode.HALF_UP].
     *
     * @param raw Выражение с точкой или запятой в дробной части. Последний
     *   незавершённый оператор пропускается для предпросмотра суммы.
     * @param allowNegative Разрешает ведущий минус и отрицательный итог вычисления.
     * @return Сумма, пустой результат или причина ошибки вычисления.
     */
    fun evaluate(raw: String, allowNegative: Boolean = false): AmountExpressionResult {
        val compact = raw.filterNot { it.isWhitespace() }
        if (compact.isEmpty()) return AmountExpressionResult.Empty
        if (allowNegative && compact.length == 1 && compact.first().isMinusSign()) {
            return AmountExpressionResult.Empty
        }
        val tokens = tokenize(compact, allowLeadingMinus = allowNegative)
            ?: return AmountExpressionResult.Error(ExpressionError.INVALID)

        if (tokens.lastOrNull() is Token.Operator) {
            tokens.removeAt(tokens.lastIndex)
        }
        if (tokens.isEmpty()) return AmountExpressionResult.Empty

        val numbers = mutableListOf<BigDecimal>()
        val operators = mutableListOf<CalculatorOperator>()

        for (token in tokens) {
            when (token) {
                is Token.Number -> {
                    val normalizedNumber = token.text
                        .replace('−', '-')
                        .replace(',', '.')
                    val number = normalizedNumber.toBigDecimalOrNull()
                        ?: return AmountExpressionResult.Error(ExpressionError.INVALID)
                    numbers += number
                }

                is Token.Operator -> operators += token.value
            }
        }

        val terms = mutableListOf<BigDecimal>()
        val addSubtract = mutableListOf<CalculatorOperator>()
        var term = numbers.first()

        for ((index, operator) in operators.withIndex()) {
            val right = numbers[index + 1]

            when (operator) {
                CalculatorOperator.MULTIPLY -> term = term.multiply(right)
                CalculatorOperator.DIVIDE -> {
                    if (right.compareTo(BigDecimal.ZERO) == 0) {
                        return AmountExpressionResult.Error(ExpressionError.DIVISION_BY_ZERO)
                    }
                    term = term.divide(right, DIVISION_SCALE, RoundingMode.HALF_UP)
                }

                CalculatorOperator.ADD, CalculatorOperator.SUBTRACT -> {
                    terms += term
                    addSubtract += operator
                    term = right
                }
            }
        }
        terms += term

        var total = terms.first()

        for ((index, operator) in addSubtract.withIndex()) {
            val right = terms[index + 1]
            total = if (operator == CalculatorOperator.ADD) {
                total.add(right)
            } else {
                total.subtract(right)
            }
        }

        val minorBd = total.movePointRight(2).setScale(0, RoundingMode.HALF_UP)

        if (!allowNegative && minorBd < BigDecimal.ZERO) {
            return AmountExpressionResult.Error(ExpressionError.NEGATIVE_RESULT)
        }
        if (minorBd.abs() > MAX_MINOR_UNITS) {
            return AmountExpressionResult.Error(ExpressionError.OVERFLOW)
        }

        val money = Money(minorBd.longValueExact())
        return AmountExpressionResult.Success(
            money = money,
            formatted = AmountFormatter.format(money),
            hasOperator = hasOperator(raw, allowNegative = allowNegative)
        )
    }

    /**
     * Обрабатывает клавишу и возвращает строку для поля суммы.
     *
     * @param current Текущее выражение. Пробелы удаляются перед обработкой.
     * @param key Нажатая клавиша. Ввод числа ограничен девятью целыми и двумя
     *   дробными разрядами. При ошибке вычисления клавиша «=» сохраняет выражение.
     * @param allowNegative Разрешает ввод ведущего минуса и сохранение отрицательного результата.
     */
    fun applyKey(
        current: String,
        key: CalculatorKey,
        allowNegative: Boolean = false,
    ): String {
        val clean = current.filterNot { it.isWhitespace() }
        val hasLeadingMinus = allowNegative && clean.firstOrNull()?.isMinusSign() == true
        val searchStart = if (hasLeadingMinus) 1 else 0
        val lastOperatorIndex = if (searchStart >= clean.length) {
            -1
        } else {
            val relative = clean.substring(searchStart).indexOfLast { it in OPERATOR_CHARS }
            if (relative >= 0) relative + searchStart else -1
        }
        val lastToken = clean.substring(lastOperatorIndex + 1)
        val hasSignOnLastToken = lastOperatorIndex == -1 && hasLeadingMinus
        val unsignedLastToken = if (hasSignOnLastToken) lastToken.drop(1) else lastToken
        val decimalIndex = unsignedLastToken.indexOfFirst { it == ',' || it == '.' }

        return when (key) {
            CalculatorKey.Clear -> ""
            CalculatorKey.Backspace -> clean.dropLast(1)

            is CalculatorKey.Digit -> when {
                decimalIndex >= 0 -> {
                    val decimalDigits = unsignedLastToken.length - decimalIndex - 1
                    if (decimalDigits >= MAX_DECIMAL_DIGITS) clean else clean + key.value
                }

                unsignedLastToken == "0" -> clean.dropLast(1) + key.value
                unsignedLastToken.length >= MAX_INTEGER_DIGITS -> clean
                else -> clean + key.value
            }

            is CalculatorKey.DoubleZero -> when {
                unsignedLastToken.isEmpty() -> clean + "0"
                decimalIndex >= 0 -> {
                    val decimalDigits = unsignedLastToken.length - decimalIndex - 1
                    val remaining = (MAX_DECIMAL_DIGITS - decimalDigits).coerceAtLeast(0)
                    clean + "0".repeat(remaining)
                }

                unsignedLastToken == "0" -> clean
                else -> {
                    val remaining = (MAX_INTEGER_DIGITS - unsignedLastToken.length).coerceIn(0, 2)
                    clean + "0".repeat(remaining)
                }
            }

            is CalculatorKey.Decimal -> when {
                decimalIndex >= 0 -> clean
                unsignedLastToken.isEmpty() -> clean + "0."
                else -> "$clean."
            }

            is CalculatorKey.Operator -> {
                if (clean.isEmpty()) {
                    return if (allowNegative && key.operator == CalculatorOperator.SUBTRACT) "−" else ""
                }
                if (clean == "." || clean == ",") return clean
                if (allowNegative && clean.length == 1 && clean.first().isMinusSign()) return clean

                val lastChar = clean.last()
                val symbol = key.operator.symbol

                when (lastChar) {
                    in OPERATOR_CHARS -> clean.dropLast(1) + symbol
                    '.', ',' -> {
                        val beforeSeparator = clean.dropLast(1)
                        if (allowNegative && beforeSeparator.length == 1 && beforeSeparator.first().isMinusSign()) {
                            clean
                        } else {
                            beforeSeparator + symbol
                        }
                    }

                    else -> clean + symbol
                }
            }

            is CalculatorKey.Equals -> when (val result = evaluate(clean, allowNegative = allowNegative)) {
                is AmountExpressionResult.Success -> AmountFormatter.formatForInput(result.money)
                AmountExpressionResult.Empty, is AmountExpressionResult.Error -> clean
            }
        }
    }

    /**
     * Группирует разряды каждого числа, выводит дробный разделитель запятой
     * и добавляет пробелы вокруг операторов, включая незавершённое выражение.
     *
     * @param raw Исходная строка поля суммы.
     * @param allowNegative Сохраняет ведущий минус рядом с первым числом.
     */
    fun formatForDisplay(raw: String, allowNegative: Boolean = false): String {
        val compact = raw.filterNot { it.isWhitespace() }
        if (allowNegative && compact.length == 1 && compact.first().isMinusSign()) {
            return "−"
        }
        val tokens = tokenize(compact, allowLeadingMinus = allowNegative) ?: return compact

        return tokens.joinToString(" ") { token ->
            when (token) {
                is Token.Number -> formatNumberForDisplay(token.text)
                is Token.Operator -> token.value.symbol.toString()
            }
        }
    }

    /** Форматирует целую часть, сохраняя ведущий минус и введённые дробные разряды. */
    private fun formatNumberForDisplay(text: String): String {
        val hasMinus = text.firstOrNull()?.isMinusSign() == true
        val unsigned = if (hasMinus) text.drop(1) else text
        val prefix = if (hasMinus) "−" else ""
        val separatorIndex = unsigned.indexOfFirst { it == '.' || it == ',' }
        if (separatorIndex == -1) return prefix + AmountFormatter.formatGroupedMajor(unsigned)

        val integer = AmountFormatter.formatGroupedMajor(unsigned.substring(0, separatorIndex))
        val fraction = unsigned.substring(separatorIndex + 1)
        return "$prefix$integer,$fraction"
    }

    /** Выделяет числа и операторы. При нарушении их порядка возвращает `null`. */
    private fun tokenize(compact: String, allowLeadingMinus: Boolean): MutableList<Token>? {
        val tokens = mutableListOf<Token>()
        var numberStart = 0
        val startIndex = if (allowLeadingMinus && compact.firstOrNull()?.isMinusSign() == true) 1 else 0

        if (startIndex == 1 && compact.length > 1 && compact[1] in OPERATOR_CHARS) {
            return null
        }

        for (index in startIndex until compact.length) {
            val char = compact[index]
            val operator = when (char) {
                '+' -> CalculatorOperator.ADD
                '−', '-' -> CalculatorOperator.SUBTRACT
                '×', '*' -> CalculatorOperator.MULTIPLY
                '÷', '/' -> CalculatorOperator.DIVIDE
                else -> continue
            }
            if (index == numberStart && compact.length > 1) {
                return null
            }
            if (index > numberStart) {
                tokens += Token.Number(compact.substring(numberStart, index))
            }
            tokens += Token.Operator(operator)
            numberStart = index + 1
        }
        if (numberStart < compact.length) {
            tokens += Token.Number(compact.substring(numberStart))
        }

        return tokens
    }

    private fun Char.isMinusSign(): Boolean = this == '-' || this == '−'
}

/**
 * Вычисляет выражение суммы и возвращает [Money].
 * Для пустой строки или ошибки возвращает `null`.
 */
fun String.evaluateToMoneyOrNull(allowNegative: Boolean = false): Money? =
    (AmountExpressionEvaluator.evaluate(this, allowNegative = allowNegative) as? AmountExpressionResult.Success)?.money