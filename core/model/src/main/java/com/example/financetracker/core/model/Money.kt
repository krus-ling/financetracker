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

    operator fun plus(other: Money): Money = Money(minorUnits + other.minorUnits)
    operator fun minus(other: Money): Money = Money(minorUnits - other.minorUnits)
    operator fun unaryMinus(): Money = Money(-minorUnits)

    fun abs(): Money = Money(abs(minorUnits))

    override fun compareTo(other: Money): Int = minorUnits.compareTo(other.minorUnits)

    companion object {
        const val MINOR_FACTOR: Long = 100L
        val ZERO: Money = Money(0L)

        fun ofMajor(major: Long): Money = Money(major * MINOR_FACTOR)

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

            if (major > (Long.MAX_VALUE - minor) / MINOR_FACTOR) return null
            val totalMinor = major * MINOR_FACTOR + minor
            return Money(if (isNegative) -totalMinor else totalMinor)
        }
    }
}

inline fun <T> Iterable<T>.sumOfMoney(selector: (T) -> Money): Money {
    var sum = 0L
    for (element in this) {
        sum += selector(element).minorUnits
    }
    return Money(sum)
}