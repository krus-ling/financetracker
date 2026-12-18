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
     * Проверяет наличие любого из математических операторов в строке выражения
     * (учитывает как типографские символы `+`, `−`, `×`, `÷`, так и ASCII `-`, `*`, `/`).
     */
    fun hasOperator(raw: String): Boolean = raw.isNotEmpty() && raw.any { it in OPERATOR_CHARS }

    /**
     * Вычисляет выражение с обычным приоритетом операций и округляет итог
     * до копеек по правилу [RoundingMode.HALF_UP].
     *
     * @param raw Выражение с точкой или запятой в дробной части. Последний
     *   незавершённый оператор пропускается для предпросмотра суммы.
     * @return Сумма, пустой результат или причина ошибки вычисления.
     */
    fun evaluate(raw: String): AmountExpressionResult {
        val compact = raw.filterNot { it.isWhitespace() }
        if (compact.isEmpty()) return AmountExpressionResult.Empty
        val tokens = tokenize(compact)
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
                    val number = token.text.replace(',', '.').toBigDecimalOrNull()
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

        if (minorBd < BigDecimal.ZERO) {
            return AmountExpressionResult.Error(ExpressionError.NEGATIVE_RESULT)
        }
        if (minorBd > MAX_MINOR_UNITS) {
            return AmountExpressionResult.Error(ExpressionError.OVERFLOW)
        }

        val money = Money(minorBd.longValueExact())
        return AmountExpressionResult.Success(
            money = money,
            formatted = AmountFormatter.format(money),
            hasOperator = hasOperator(raw)
        )
    }

    /**
     * Обрабатывает клавишу и возвращает строку для поля суммы.
     *
     * @param current Текущее выражение. Пробелы удаляются перед обработкой.
     * @param key Нажатая клавиша. Ввод числа ограничен девятью целыми и двумя
     *   дробными разрядами. При ошибке вычисления клавиша «=» сохраняет выражение.
     */
    fun applyKey(current: String, key: CalculatorKey): String {
        val clean = current.filterNot { it.isWhitespace() }
        val lastOperatorIndex = clean.indexOfLast { it in OPERATOR_CHARS }
        val lastToken = clean.substring(lastOperatorIndex + 1)
        val decimalIndex = lastToken.indexOfFirst { it == ',' || it == '.' }

        return when (key) {
            CalculatorKey.Clear -> ""
            CalculatorKey.Backspace -> clean.dropLast(1)

            is CalculatorKey.Digit -> when {
                decimalIndex >= 0 -> {
                    val decimalDigits = lastToken.length - decimalIndex - 1
                    if (decimalDigits >= MAX_DECIMAL_DIGITS) clean else clean + key.value
                }

                lastToken == "0" -> clean.dropLast(1) + key.value
                lastToken.length >= MAX_INTEGER_DIGITS -> clean
                else -> clean + key.value
            }

            is CalculatorKey.DoubleZero -> when {
                lastToken.isEmpty() -> clean + "0"
                decimalIndex >= 0 -> {
                    val decimalDigits = lastToken.length - decimalIndex - 1
                    val remaining = (MAX_DECIMAL_DIGITS - decimalDigits).coerceAtLeast(0)
                    clean + "0".repeat(remaining)
                }

                lastToken == "0" -> clean
                else -> {
                    val remaining = (MAX_INTEGER_DIGITS - lastToken.length).coerceIn(0, 2)
                    clean + "0".repeat(remaining)
                }
            }

            is CalculatorKey.Decimal -> when {
                decimalIndex >= 0 -> clean
                lastToken.isEmpty() -> clean + "0."
                else -> "$clean."
            }

            is CalculatorKey.Operator -> {
                if (clean.isEmpty() || clean == "." || clean == ",") return clean

                val lastChar = clean.last()
                val symbol = key.operator.symbol

                when (lastChar) {
                    in OPERATOR_CHARS, '.', ',' ->
                        clean.dropLast(1) + symbol

                    else -> clean + symbol
                }
            }

            is CalculatorKey.Equals -> when (val result = evaluate(clean)) {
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
     */
    fun formatForDisplay(raw: String): String {
        val compact = raw.filterNot { it.isWhitespace() }
        val tokens = tokenize(compact) ?: return compact

        return tokens.joinToString(" ") { token ->
            when (token) {
                is Token.Number -> formatNumberForDisplay(token.text)
                is Token.Operator -> token.value.symbol.toString()
            }
        }
    }

    /** Форматирует целую часть, сохраняя введённые дробные разряды. */
    private fun formatNumberForDisplay(text: String): String {
        val separatorIndex = text.indexOfFirst { it == '.' || it == ',' }
        if (separatorIndex == -1) return AmountFormatter.formatGroupedMajor(text)

        val integer = AmountFormatter.formatGroupedMajor(text.substring(0, separatorIndex))
        val fraction = text.substring(separatorIndex + 1)
        return "$integer,$fraction"
    }

    /** Выделяет числа и операторы. При нарушении их порядка возвращает `null`. */
    private fun tokenize(compact: String): MutableList<Token>? {
        val tokens = mutableListOf<Token>()
        var numberStart = 0

        for ((index, char) in compact.withIndex()) {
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
}

/**
 * Вычисляет выражение суммы и возвращает [Money].
 * Для пустой строки или ошибки возвращает `null`.
 */
fun String.evaluateToMoneyOrNull(): Money? =
    (AmountExpressionEvaluator.evaluate(this) as? AmountExpressionResult.Success)?.money