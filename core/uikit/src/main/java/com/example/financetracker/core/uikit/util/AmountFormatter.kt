package com.example.financetracker.core.uikit.util

import com.example.financetracker.core.model.Money
import kotlin.math.abs

/** Преобразует денежные суммы между представлением для экрана и строкой ввода. */
object AmountFormatter {

    /**
     * Форматирует [com.example.financetracker.core.model.Money] для отображения:
     * пробелы между тысячами, запятая для копеек, нулевые копейки скрываются
     * (150_000L -> "1 500", 150_050L -> "1 500,50", -50L -> "-0,50")
     */
    fun format(amount: Money): String {
        val minor = amount.minorUnits
        val isNegative = minor < 0L
        val absMajor = abs(minor / Money.MINOR_FACTOR)
        val absMinor = abs(minor % Money.MINOR_FACTOR)

        val majorGrouped = formatGroupedMajor(absMajor.toString())
        val sign = if (isNegative) "-" else ""

        return  if (absMinor == 0L) {
            "$sign$majorGrouped"
        } else {
            val minorStr = absMinor.toString().padStart(2, '0')
            "$sign$majorGrouped,$minorStr"
        }
    }

    /**
     * Форматирует [Money] для поля ввода без лишнего хвоста ".0"
     * (150_000L -> "1500", 150_050L -> "1500.5", 150_005L -> "1500.05").
     */
    fun formatForInput(amount: Money): String {
        val minor = amount.minorUnits
        val isNegative = minor < 0L
        val absMajor = abs(minor / Money.MINOR_FACTOR)
        val absMinor = abs(minor % Money.MINOR_FACTOR)
        val sign = if (isNegative) "-" else ""

        return when {
            absMinor == 0L -> "$sign$absMajor"
            absMinor % 10L == 0L -> "$sign$absMajor.${absMinor / 10L}"
            else -> "$sign$absMajor.${absMinor.toString().padStart(2, '0')}"
        }
    }

    /**
     * Безопасно парсит введенную строку с точкой или запятой в Money
     */
    fun parseToMoneyOrNull(input: String): Money? = Money.parseOrNull(input)

    /** Группирует цифры целой части справа налево, сохраняя исходные разряды. */
    internal fun formatGroupedMajor(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        val firstGroupLen = digits.length % 3
        if (firstGroupLen > 0) {
            sb.append(digits, 0, firstGroupLen)
        }
        var i = firstGroupLen
        while (i < digits.length) {
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(digits, i, i + 3)
            i += 3
        }
        return sb.toString()
    }
}

/**
 * Удобное расширение для парсинга сумм в любом месте приложения
 */
fun String.toMoneyOrNull(): Money? = AmountFormatter.parseToMoneyOrNull(this)