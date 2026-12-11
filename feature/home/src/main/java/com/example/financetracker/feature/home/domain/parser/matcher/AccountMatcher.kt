package com.example.financetracker.feature.home.domain.parser.matcher

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.feature.home.domain.parser.RussianStemmer
import com.example.financetracker.feature.home.domain.parser.ai.TextEmbedder
import com.example.financetracker.feature.home.util.DamerauLevenshtein

/**
 * Результат сопоставления счёта (и целевого счёта для переводов).
 *
 * @param accountId Идентификатор счёта списания/поступления (или дефолтный).
 * @param consumedIndices Индексы токенов фразы, идентифицировавших счета (включая предлоги «с/из/в/на»).
 * @param targetAccountId Идентификатор счёта зачисления при переводе (`TRANSFER`), иначе `null`.
 */
data class MatchedAccount(
    val accountId: String?,
    val consumedIndices: Set<Int>,
    val targetAccountId: String? = null
)

/**
 * Распознавание счёта с поддержкой:
 *
 * 1. сленга популярных банков и правила `BANK_SLANG_RULES` без коллизий с категориями;
 * 2. двусловных сочетаний («яндекс пэй», «яндекс банк»);
 * 3. копилок и инвестиций (`SAVINGS_SLANG`, `INVESTMENT_SLANG`);
 * 4. прямого стемминга пользовательских названий счетов;
 * 5. нечёткого поиска опечаток через DamerauLevenshtein («савкомбанк» -> «Совкомбанк»);
 * 6. семантических эмбеддингов через TextEmbedder («акции» -> счёт «Инвестиции»);
 * 7. поглощения предлогов источника («с тинька», «из копилки»), чтобы они не попадали в заметку.
 */
object AccountMatcher {

    private val SOURCE_PREPOSITIONS = setOf("с", "со", "из")
    private val TARGET_PREPOSITIONS = setOf("в", "во", "на")
    private val ACCOUNT_PREPOSITIONS = SOURCE_PREPOSITIONS + TARGET_PREPOSITIONS

    private val CASH_EXACT = setOf("нал", "нала", "налом", "кэш", "кэша", "кэшем", "кеш")
    private val CARD_WORDS = setOf("карта", "карты", "карте", "карту", "картой", "карточка", "карточки", "карточкой")
    private val YANDEX_PAY_SUFFIXES = setOf("пэй", "пей", "банк")
    private val YANDEX_SERVICE_NEXT_PREFIXES = setOf(
        "ед", "лавк", "такс", "го", "драйв", "заправ", "маркет", "плюс", "музык", "диск"
    )
    private val SAVINGS_SLANG = setOf("копилк", "сейф", "заначк", "резерв", "копилка", "сбережен")
    private val INVESTMENT_SLANG = setOf("брокер", "брокерск", "иис")

    private data class BankSlangRule(
        val slangPrefixes: Set<String>,
        val accountNameMarkers: Set<String>
    )

    private val BANK_SLANG_RULES = listOf(
        BankSlangRule(setOf("тиньк", "тинек", "тбанк", "т-банк"), setOf("тиньк", "т-банк", "т банк")),
        BankSlangRule(setOf("сбер"), setOf("сбер")),
        BankSlangRule(setOf("альф"), setOf("альф")),
        BankSlangRule(setOf("совок", "совк", "халв"), setOf("совком", "халв")),
        BankSlangRule(setOf("втб"), setOf("втб")),
        BankSlangRule(setOf("озон"), setOf("озон", "ozon")),
        BankSlangRule(setOf("райф", "райфик"), setOf("райф")),
        BankSlangRule(setOf("гпб", "газпромбанк"), setOf("газпром", "гпб")),
        BankSlangRule(setOf("псб", "промсвяз"), setOf("псб", "промсвяз")),
        BankSlangRule(setOf("рсхб", "россельхоз"), setOf("рсхб", "россельхоз")),
        BankSlangRule(setOf("уралсиб"), setOf("уралсиб")),
        BankSlangRule(setOf("юмани", "юmoney", "ymoney"), setOf("юмани", "юmoney")),
        BankSlangRule(setOf("япэй", "япей", "яндекспэй", "яндексбанк"), setOf("яндекс", "япэй")),
        BankSlangRule(setOf("почтабанк"), setOf("почта"))
    )

    private data class AccountHit(
        val accountId: String,
        val consumedIndices: Set<Int>,
        val preposition: String?
    )

    fun match(
        tokens: List<String>,
        accounts: List<Account>,
        defaultAccountId: String?,
        textEmbedder: TextEmbedder,
        learnedAliases: Map<String, String> = emptyMap(),
        excludedIndices: Set<Int> = emptySet(),
        operationType: TransactionType = TransactionType.EXPENSE,
    ): MatchedAccount {
        val lowerTokens = tokens.map { it.lowercase().replace('ё', 'е').trim() }

        val firstHit = findNextAccountHit(
            tokens = tokens,
            lowerTokens = lowerTokens,
            accounts = accounts,
            textEmbedder = textEmbedder,
            learnedAliases = learnedAliases,
            excludedIndices = excludedIndices
        ) ?: return MatchedAccount(defaultAccountId, emptySet())

        if (operationType != TransactionType.TRANSFER) {
            return MatchedAccount(firstHit.accountId, firstHit.consumedIndices)
        }

        // Для переводов ищем второй счёт среди оставшихся токенов («со сбера в заначку» и наоборот)
        val remainingAccounts = accounts.filter { it.id != firstHit.accountId }
        val secondHit = findNextAccountHit(
            tokens = tokens,
            lowerTokens = lowerTokens,
            accounts = remainingAccounts,
            textEmbedder = textEmbedder,
            learnedAliases = learnedAliases,
            excludedIndices = excludedIndices + firstHit.consumedIndices
        )

        if (secondHit == null) {
            return if (firstHit.preposition in TARGET_PREPOSITIONS &&
                defaultAccountId != null &&
                defaultAccountId != firstHit.accountId
            ) {
                MatchedAccount(
                    accountId = defaultAccountId,
                    consumedIndices = firstHit.consumedIndices,
                    targetAccountId = firstHit.accountId
                )
            } else {
                MatchedAccount(firstHit.accountId, firstHit.consumedIndices)
            }
        }

        val isReversed = (firstHit.preposition in TARGET_PREPOSITIONS && secondHit.preposition !in TARGET_PREPOSITIONS) ||
            (secondHit.preposition in SOURCE_PREPOSITIONS && firstHit.preposition !in SOURCE_PREPOSITIONS)

        val (sourceHit, targetHit) = if (isReversed) secondHit to firstHit else firstHit to secondHit
        return MatchedAccount(
            accountId = sourceHit.accountId,
            consumedIndices = firstHit.consumedIndices + secondHit.consumedIndices,
            targetAccountId = targetHit.accountId
        )
    }

    private fun findNextAccountHit(
        tokens: List<String>,
        lowerTokens: List<String>,
        accounts: List<Account>,
        textEmbedder: TextEmbedder,
        learnedAliases: Map<String, String>,
        excludedIndices: Set<Int>,
    ): AccountHit? {
        if (accounts.isEmpty()) return null

        // 0. Адаптивная память пользователя
        if (learnedAliases.isNotEmpty()) {
            for (i in lowerTokens.indices) {
                if (i in excludedIndices) continue
                val token = lowerTokens[i]
                val tokenStem = RussianStemmer.stem(token)

                val learnedAccountId = learnedAliases[token] ?: learnedAliases[tokenStem]
                if (learnedAccountId != null) {
                    val matched = accounts.firstOrNull { it.id == learnedAccountId }
                    if (matched != null) {
                        return buildHit(matched.id, setOf(i), i, lowerTokens, excludedIndices)
                    }
                }
            }
        }

        // 1. Двусловные выражения (например "яндекс пэй", "яндекс банк")
        for (i in 0 until lowerTokens.lastIndex) {
            if (i in excludedIndices || (i + 1) in excludedIndices) continue
            val w1 = lowerTokens[i]
            val w2 = lowerTokens[i + 1]
            if (w1 == "яндекс" && w2 in YANDEX_PAY_SUFFIXES) {
                val matched = accounts.firstOrNull { acc ->
                    val accName = acc.name.lowercase()
                    accName.contains("яндекс") || accName.contains("япэй") || accName.contains("япей")
                }
                if (matched != null) {
                    return buildHit(matched.id, setOf(i, i + 1), i, lowerTokens, excludedIndices)
                }
            }
        }

        // 2. Поиск по сленгу банков, наличных, копилок и инвестиций
        for (i in lowerTokens.indices) {
            if (i in excludedIndices) continue
            val token = lowerTokens[i]

            var matched: Account? = BANK_SLANG_RULES.firstNotNullOfOrNull { rule ->
                if (rule.slangPrefixes.any { token.startsWith(it) }) {
                    accounts.firstOrNull { acc ->
                        val accName = acc.name.lowercase()
                        rule.accountNameMarkers.any { marker -> accName.contains(marker) }
                    }
                } else null
            }

            if (matched == null) {
                matched = when {
                    token in CASH_EXACT || token.startsWith("налич") || token.startsWith("бумажн") -> accounts.firstOrNull {
                        it.type == AccountType.CASH || it.name.lowercase().contains("налич")
                    }
                    token in CARD_WORDS -> accounts.firstOrNull {
                        it.type == AccountType.CARD && it.isDefault
                    } ?: accounts.firstOrNull { it.type == AccountType.CARD }
                    SAVINGS_SLANG.any { token.startsWith(it) } -> accounts.firstOrNull {
                        it.type == AccountType.SAVINGS ||
                            SAVINGS_SLANG.any { slang -> it.name.lowercase().contains(slang) }
                    }
                    INVESTMENT_SLANG.any { token.startsWith(it) } -> accounts.firstOrNull {
                        it.type == AccountType.INVESTMENT ||
                            INVESTMENT_SLANG.any { slang -> it.name.lowercase().contains(slang) }
                    }
                    else -> null
                }
            }

            if (matched != null) {
                return buildHit(matched.id, setOf(i), i, lowerTokens, excludedIndices)
            }
        }

        // 3. Прямое совпадение или стемминг имени счета
        for (i in lowerTokens.indices) {
            if (i in excludedIndices || isYandexCategoryContext(lowerTokens, i)) continue
            val token = lowerTokens[i]
            val tokenStem = RussianStemmer.stem(token)

            val matched = accounts.firstOrNull { acc ->
                acc.name.split(" ").any { word ->
                    val accWordStem = RussianStemmer.stem(word)
                    accWordStem.length > 2 && (tokenStem == accWordStem || token.equals(word, ignoreCase = true))
                }
            }

            if (matched != null) {
                return buildHit(matched.id, setOf(i), i, lowerTokens, excludedIndices)
            }
        }

        // 4. Нечеткий поиск (опечатки через Levenshtein)
        for (i in lowerTokens.indices) {
            if (i in excludedIndices || isYandexCategoryContext(lowerTokens, i)) continue
            val token = lowerTokens[i]
            if (token.length <= 3) continue

            val matched = accounts.firstOrNull { acc ->
                acc.name.split(" ").any { word ->
                    DamerauLevenshtein.isSimilar(token, word)
                }
            }

            if (matched != null) {
                return buildHit(matched.id, setOf(i), i, lowerTokens, excludedIndices)
            }
        }

        // 5. Семантический AI-поиск (TextEmbedder)
        for (i in tokens.indices) {
            if (i in excludedIndices || isYandexCategoryContext(lowerTokens, i)) continue
            val rawToken = tokens[i].trim()
            val lowerToken = lowerTokens[i]
            if (lowerToken.length <= 3) continue
            val bestAccount = textEmbedder.findBestMatch(
                token = rawToken,
                candidates = accounts,
                labelSelector = { it.name },
                minSimilarity = textEmbedder.minAccountSimilarity
            )
            if (bestAccount != null) {
                return buildHit(bestAccount.id, setOf(i), i, lowerTokens, excludedIndices)
            }
        }

        return null
    }

    private fun buildHit(
        accountId: String,
        accountIndices: Set<Int>,
        firstAccountTokenIndex: Int,
        lowerTokens: List<String>,
        excludedIndices: Set<Int>,
    ): AccountHit {
        val consumed = accountIndices.toMutableSet()
        val prep = findAttachedPreposition(firstAccountTokenIndex, lowerTokens, excludedIndices)
        if (prep != null) {
            consumed.add(firstAccountTokenIndex - 1)
        }
        return AccountHit(accountId, consumed, prep)
    }

    /**
     * Защищает слово «яндекс» от перехвата в счёт «Яндекс Пэй»,
     * когда оно является частью сервиса категории («яндекс плюс», «яндекс еда», «яндекс лавка»).
     */
    private fun isYandexCategoryContext(lowerTokens: List<String>, index: Int): Boolean {
        if (lowerTokens[index] != "яндекс") return false
        val next = lowerTokens.getOrNull(index + 1) ?: return false
        return YANDEX_SERVICE_NEXT_PREFIXES.any { next.startsWith(it) }
    }

    /**
     * Возвращает предлог перед именем счёта («с», «со», «из», «в», «во», «на»),
     * если он стоит непосредственно перед токеном и ещё не поглощён ранее.
     */
    private fun findAttachedPreposition(
        accountIndex: Int,
        tokens: List<String>,
        excludedIndices: Set<Int>,
    ): String? {
        if (accountIndex > 0 && (accountIndex - 1) !in excludedIndices) {
            val prev = tokens[accountIndex - 1]
            if (prev in ACCOUNT_PREPOSITIONS) return prev
        }
        return null
    }
}