package com.example.financetracker.core.model

import kotlin.math.abs

/**
 * Денежная сумма в минимальных единицах (копейках), без погрешностей.
 * Например, 1500,50 Руб хранится как minorUnits = 150_050L.
 */
@JvmInline
value class Money(val minorUnits: Long): Comparable<Money> {

    val isZero: Boolean get() = minorUnits == 0L
    val isPositive: Boolean get() = minorUnits > 0L
    val isNegative: Boolean get() = minorUnits < 0L

    /** Целая часть (рубли) с сохранением знака. */
    val majorPart: Long get() = minorUnits / MINOR_FACTOR

    /** Дробная часть (копейки) в диапазоне 0..99. */
    val minorPart: Int get() = abs(minorUnits % MINOR_FACTOR).toInt()

    operator fun plus(other: Money): Money = Money(saturatingAdd(minorUnits, other.minorUnits))
    operator fun minus(other: Money): Money = Money(saturatingSubtract(minorUnits, other.minorUnits))
    operator fun unaryMinus(): Money = Money(if (minorUnits == Long.MIN_VALUE) Long.MAX_VALUE else -minorUnits)

    fun abs(): Money = Money(if (minorUnits == Long.MIN_VALUE) Long.MAX_VALUE else abs(minorUnits))

    override fun compareTo(other: Money): Int = minorUnits.compareTo(other.minorUnits)

    companion object {
        const val MINOR_FACTOR: Long = 100L

        /** Максимальная сумма ручного ввода / одной операции (999 999 999,99 ₽). */
        const val MAX_INPUT_MINOR_UNITS: Long = 999_999_999_99L

        val ZERO: Money = Money(0L)

        fun ofMajor(major: Long): Money = when {
            major > Long.MAX_VALUE / MINOR_FACTOR -> Money(Long.MAX_VALUE)
            major < Long.MIN_VALUE / MINOR_FACTOR -> Money(Long.MIN_VALUE)
            else -> Money(major * MINOR_FACTOR)
        }

        /**
         * Точный парсинг строки (1500,50; 1500.5; -42) в [Money] без промежуточного Double.
         * Возвращает null при невалидном формате, >2 знаках после запятой или переполнении Long.
         */
        fun parseOrNull(input: String): Money? {
            val cleaned = input.trim()
                .replace(" ", "")
                .replace("\u00A0", "")
                .replace("_", "")
            if (cleaned.isEmpty()) return null

            val isNegative = cleaned.startsWith('-') || cleaned.startsWith('−') || cleaned.startsWith('–')
            val unsigned = when {
                isNegative || cleaned.startsWith('+') -> cleaned.drop(1)
                else -> cleaned
            }
            if (unsigned.isEmpty()) return null

            val normalized = unsigned.replace(',', '.')
            val parts = normalized.split('.')
            if (parts.size > 2) return null

            val majorStr = parts[0]
            val minorStr = parts.getOrNull(1).orEmpty()

            if (majorStr.isEmpty() && minorStr.isEmpty()) return null
            if (!majorStr.all { it in '0'..'9' } || !minorStr.all { it in '0'..'9' }) return null
            if (minorStr.length > 2) return null

            val major = if (majorStr.isEmpty()) 0L else majorStr.toLongOrNull() ?: return null
            val minor = when (minorStr.length) {
                0 -> 0L
                1 -> minorStr.toLong() * 10
                2 -> minorStr.toLong()
                else -> return null
            }

            if (major > (MAX_INPUT_MINOR_UNITS - minor) / MINOR_FACTOR) return null
            val totalMinor = major * MINOR_FACTOR + minor
            return Money(if (isNegative) -totalMinor else totalMinor)
        }
    }
}

@PublishedApi
internal fun saturatingAdd(a: Long, b: Long): Long = when {
    b > 0L && a > Long.MAX_VALUE - b -> Long.MAX_VALUE
    b < 0L && a < Long.MIN_VALUE - b -> Long.MIN_VALUE
    else -> a + b
}

private fun saturatingSubtract(a: Long, b: Long): Long = when {
    b < 0L && a > Long.MAX_VALUE + b -> Long.MAX_VALUE
    b > 0L && a < Long.MIN_VALUE + b -> Long.MIN_VALUE
    else -> a - b
}

inline fun <T> Iterable<T>.sumOfMoney(selector: (T) -> Money): Money {
    var sum = 0L
    for (element in this) {
        sum = saturatingAdd(sum, selector(element).minorUnits)
    }
    return Money(sum)
}