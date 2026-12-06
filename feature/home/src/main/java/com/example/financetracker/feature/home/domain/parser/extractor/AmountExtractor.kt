package com.example.financetracker.feature.home.domain.parser.extractor

import com.example.financetracker.core.model.Money

/**
 * Результат извлечения суммы из фразы.
 *
 * @param amount Распознанное числовое значение.
 * @param consumedIndices Индексы токенов (число, валюта, предлог цены «за/на»), поглощённых суммой.
 */
data class ExtractedAmount(
    val amount: Money,
    val consumedIndices: Set<Int>
)

/**
 * Модуль поиска и парсинга суммы операции.
 */
object AmountExtractor {

    private val NUMBER_WORDS = mapOf(
        "ноль" to 0L, "один" to 1L, "одна" to 1L, "два" to 2L, "две" to 2L,
        "три" to 3L, "четыре" to 4L, "пять" to 5L, "шесть" to 6L, "семь" to 7L,
        "восемь" to 8L, "девять" to 9L, "десять" to 10L,
        "двадцать" to 20L, "тридцать" to 30L, "сорок" to 40L, "пятьдесят" to 50L,
        "сто" to 100L, "двести" to 200L, "триста" to 300L, "четыреста" to 400L,
        "пятьсот" to 500L, "шестьсот" to 600L, "семьсот" to 700L, "восемьсот" to 800L,
        "девятьсот" to 900L, "тысяча" to 1000L, "тысячи" to 1000L, "тысяч" to 1000L,
        "полторы" to 1500L
    )

    private val PRICE_PREPOSITIONS = setOf("за", "на", "по")

    fun extract(tokens: List<String>, excludedIndices: Set<Int> = emptySet()): ExtractedAmount? {
        val lowerTokens = tokens.map { it.lowercase().trim() }

        // 1. Поиск составных числительных (полторы тысячи, две тысячи)
        for (i in 0 until lowerTokens.size - 1) {
            if (i in excludedIndices || (i + 1) in excludedIndices) continue
            val first = lowerTokens[i]
            val second = lowerTokens[i + 1]

            if (first == "полторы" && second.startsWith("тысяч")) {
                val consumed = mutableSetOf(i, i + 1)
                attachPreposition(i, lowerTokens, excludedIndices, consumed)
                return ExtractedAmount(Money.ofMajor(1500L), consumed)
            }

            val firstNum = NUMBER_WORDS[first]
            if (firstNum != null && second.startsWith("тысяч")) {
                val consumed = mutableSetOf(i, i + 1)
                attachPreposition(i, lowerTokens, excludedIndices, consumed)
                return ExtractedAmount(Money.ofMajor(firstNum * 1000L), consumed)
            }
        }

        // 2. Поиск чисел с явным указанием валюты или множителя (1500р 1.5к 500₽)
        for (i in lowerTokens.indices) {
            if (i in excludedIndices) continue
            val token = lowerTokens[i]

            // Очищаем символ валюты в конце числа
            val cleanToken = token.replace(Regex(
                """(?<=\d)(?:₽|руб(?:лей|ля)?|р\.?)$""",
                RegexOption.IGNORE_CASE
            ), "")

            val numMatch = Regex(
                """^(\d+(?:[.,]\d+)?)(к|k|тыс(?:яч|ячи)?)?$""",
                RegexOption.IGNORE_CASE
            ).find(cleanToken)
            if (numMatch != null) {
                val rawNumber = numMatch.groupValues[1]
                val hasThousandsSuffix = numMatch.groupValues[2].isNotEmpty()
                val parsed = Money.parseOrNull(rawNumber) ?: continue
                val money = if (hasThousandsSuffix) {
                    if (parsed.minorUnits > Long.MAX_VALUE / 1000L) continue
                    // "1.5" -> 150L * 1000 = 150_000L (1 500 ₽)
                    Money(parsed.minorUnits * 1000L)
                } else {
                    parsed
                }

                val consumed = mutableSetOf(i)
                attachPreposition(i, lowerTokens, excludedIndices, consumed)
                return ExtractedAmount(money, consumed)
            }

            // Одиночные словесные числительные (пятьсот, полторы)
            val wordNum = NUMBER_WORDS[token]
            if (wordNum != null) {
                val consumed = mutableSetOf(i)
                attachPreposition(i, lowerTokens, excludedIndices, consumed)
                return ExtractedAmount(Money.ofMajor(wordNum), consumed)
            }
        }

        return null
    }

    /**
     * Поглощает стоящий перед суммой предлог («за 1500», «на 500»),
     * чтобы он не оставался паразитным мусором в тексте заметки.
     */
    private fun attachPreposition(
        amountIndex: Int,
        tokens: List<String>,
        excludedIndices: Set<Int>,
        consumed: MutableSet<Int>
    ) {
        if (amountIndex > 0 && (amountIndex - 1) !in excludedIndices) {
            if (tokens[amountIndex - 1] in PRICE_PREPOSITIONS) {
                consumed.add(amountIndex - 1)
            }
        }
    }
}