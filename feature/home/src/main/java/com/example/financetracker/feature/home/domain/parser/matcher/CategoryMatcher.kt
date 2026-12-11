package com.example.financetracker.feature.home.domain.parser.matcher

import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.feature.home.domain.parser.RussianStemmer
import com.example.financetracker.feature.home.domain.parser.ai.TextEmbedder
import com.example.financetracker.feature.home.util.DamerauLevenshtein

/**
 * Результат сопоставления категории.
 *
 * @param category Найденная категория (или null).
 * @param isDirectNameMatch true, если категория совпала дословно со своим именем.
 * @param matchedTokenIndices Индексы токенов, по которым найдена категория.
 */
data class MatchedCategory(
    val category: Category?,
    val isDirectNameMatch: Boolean,
    val matchedTokenIndices: Set<Int>
)

/**
 * Глубина сопоставления категории в [CategoryMatcher.match].
 */
enum class CategoryMatchStage {
    /** Точное имя категории, адаптивная память, опечатки имён и устойчивые фразы. */
    PHRASES,

    /** Плюс словари одиночных синонимов и мерчантов (без векторного эмбеддера). */
    SYNONYMS,

    /** Полный конвейер, включая On-Device векторный эмбеддер. */
    EMBEDDER
}

/**
 * Распознавание категории с фиксацией флага isDirectNameMatch.
 * Если категория названа дословно («Транспорт») -> isDirectNameMatch = true (слово исключается из заметки).
 * Если категория подобрана через синоним («Такси»), мерчант («Пятёрочка») или AI («абонемент») -> isDirectNameMatch = false (слово сохраняется в заметку).
 * 4 уровня поиска: Стемминг -> Levenshtein -> База мерчантов -> TextEmbedder.
 */
object CategoryMatcher {

    private val STOP_WORDS = setOf(
        "в", "на", "с", "со", "к", "ко", "по", "для", "от", "до",
        "из", "за", "и", "а", "рублей", "рубля", "рубль", "руб", "р"
    )

    private val PHRASE_SYNONYMS = mapOf(
        "продукт" to listOf(
            "яндекс лавк", "красн бел", "доставк продукт", "сбер маркет"
        ),
        "кафе" to listOf(
            "яндекс ед", "вкусно точка", "бургер кинг", "доставк ед", "бизнес ланч"
        ),
        "транспорт" to listOf(
            "яндекс такс", "яндекс го", "яндекс драйв", "обществен транспорт"
        ),
        "авто" to listOf(
            "яндекс заправк", "замен масл", "моторн масл", "ремонт авто",
            "ремонт машин", "мойка машин", "мойка авто"
        ),
        "жиль" to listOf(
            "бытов хим", "товар дом", "оплат квартир", "съем квартир", "ремонт квартир"
        ),
        "связ" to listOf(
            "домашн интернет", "мобильн связ", "оплат телефон", "дом ру", "т мобайл", "тинькофф мобайл"
        ),
        "покупк" to listOf(
            "яндекс маркет", "детск мир", "м видео", "снежн королев"
        ),
        "подписк" to listOf(
            "яндекс плюс", "яндекс музык", "яндекс диск", "сбер прайм",
            "гугл диск", "телеграм премиум", "ютуб премиум", "apple music", "vk music"
        ),
        "услуг" to listOf(
            "почт росс", "ремонт телефон", "ремонт обув", "ремонт техник"
        ),
        "красот" to listOf(
            "золот яблок", "рив гош", "де бот", "магнит косметик", "салон красот", "барбер шоп"
        ),
        "путешеств" to listOf(
            "уральск авиалин", "билет самолет", "билет поезд", "жд билет"
        ),
        "развлеч" to listOf(
            "билет кино", "билеты кино", "билет театр", "билет концерт"
        ),
        "подарк" to listOf(
            "ден рожден", "днем рожден", "на др"
        ),
        "процент" to listOf(
            "процент вклад", "накопительн счет"
        ),
        "инвестиц" to listOf(
            "тинькофф инвестиц", "альфа инвестиц", "продаж акц"
        ),
        "кешбэк" to listOf(
            "налогов вычет", "возврат товар"
        )
    )

    private val CATEGORY_SYNONYMS = mapOf(
        "продукт" to listOf(
            "пятерочк", "магнит", "перекрест", "вкусвилл", "ашан", "лента", "ленту", "ленте",
            "монетк", "дикси", "верный", "верном", "чижик", "кб", "киб", "бристол", "окей",
            "глобус", "спар", "spar", "самокат", "лавка", "лавке", "лавку", "купер", "сбермаркет",
            "супермаркет", "продуктов", "рынок", "рынке", "рынка", "гастроном", "бакале", "магазин",
            "хлеб", "хлеба", "молок", "сыр", "сыра", "мясо", "мяса", "куриц", "рыба", "рыбу",
            "яйца", "яиц", "овощ", "фрукт", "колбас", "творог", "йогурт", "масло", "масла",
            "круп", "макарон", "вода", "воды", "пиво", "пива", "вино", "вина", "алкогол",
            "шоколад", "сладост", "печень", "выпечк", "булочн", "пекарн", "торт", "торта",
            "еда", "еду", "еды"
        ),
        "кафе" to listOf(
            "кофе", "кофейн", "латте", "капучино", "раф", "эспрессо", "американо", "матча", "какао",
            "чай", "чая", "ресторан", "бистро", "столов", "фудкорт", "обед", "обеда", "завтрак",
            "ужин", "ланч", "перекус", "фастфуд", "макдак", "макдоналдс", "вкусно", "бургер",
            "кфс", "kfc", "ростикс", "rostics", "додо", "пицц", "суши", "роллы", "ролл", "вок",
            "шаурм", "шаверм", "донер", "хинкал", "хачапур", "пельмен", "блины", "блинн",
            "теремок", "шоколадниц", "старбакс", "деливери", "бар", "баре", "бару",
            "паб", "пабе", "кальян", "коктейл"
        ),
        "транспорт" to listOf(
            "такси", "убер", "uber", "ситимобил", "метро", "автобус", "трамва", "троллейбус",
            "маршрутк", "электричк", "мцд", "мцк", "пригород", "проезд", "тройк", "екарт",
            "подорожник", "стрелк", "каршеринг", "делимобил", "ситидрайв", "belkacar",
            "вуш", "whoosh", "юрент", "urent", "кикшеринг", "электросамокат", "велосипед", "вокзал"
        ),
        "авто" to listOf(
            "бензин", "дизел", "солярк", "топлив", "заправк", "азс", "лукойл", "газпромнефт",
            "газпром", "роснефт", "татнефт", "башнефт", "тебойл", "мойка", "мойку", "мойке",
            "автомойк", "детейлинг", "парковк", "паркинг", "стоянк", "шиномонтаж", "резин",
            "шины", "шин", "диски", "автосервис", "запчаст", "автозапчаст", "осаго", "каско",
            "техосмотр", "штраф", "гибдд", "платк", "транспондер", "незамерзайк", "омывайк",
            "аккумулятор", "эвакуатор", "автокредит", "машин"
        ),
        "жиль" to listOf(
            "аренд", "съем", "квартир", "ипотек", "жкх", "коммуналк", "коммунальн", "квартплат",
            "капремонт", "домофон", "электричеств", "электроэнерг", "свет", "водоканал",
            "водоснабжен", "отоплен", "газоснабжен", "тсж", "ук", "мебел", "диван", "шкаф",
            "стол", "стул", "кроват", "матрас", "подушк", "одеял", "шторы", "штор", "посуд",
            "порошок", "леруа", "лемана", "hoff", "хофф", "икеа", "ikea", "obi", "оби",
            "петрович", "стройматериал", "обои", "ламинат", "сантехник", "электрик"
        ),
        "связ" to listOf(
            "интернет", "вайфай", "wifi", "роутер", "модем", "мобильн", "симка", "симку", "симки",
            "тариф", "сотов", "мтс", "mts", "мегафон", "билайн", "теле2", "tele2", "т2",
            "йота", "yota", "ростелеком", "домру", "планет", "мгтс", "сбермобайл"
        ),
        "здоров" to listOf(
            "аптек", "лекарств", "таблетк", "витамин", "бады", "бад", "врач", "врачу", "врача",
            "доктор", "клиник", "больниц", "поликлиник", "анализ", "инвитро", "гемотест",
            "хеликс", "ситилаб", "стоматолог", "зубы", "зуб", "зуба", "брекет", "окулист",
            "очки", "очков", "линзы", "линз", "оптик", "узи", "мрт", "кт", "рентген",
            "массаж", "психолог", "психотерапевт", "терапевт", "хирург", "дерматолог",
            "дмс", "страховк", "прививк", "медосмотр", "справк"
        ),
        "развлеч" to listOf(
            "кино", "кинотеатр", "фильм", "концерт", "фестивал", "театр", "музей", "выставк",
            "цирк", "зоопарк", "аквапарк", "боулинг", "бильярд", "караоке", "квест", "клуб",
            "стендап", "шоу", "игры", "игра", "игру", "steam", "стим", "playstation", "psn",
            "xbox", "донат", "настолк", "книги", "книга", "книгу", "книжн", "литрес",
            "комикс", "хобби", "аттракцион", "каток", "коньк", "лыжи", "сноуборд"
        ),
        "покупк" to listOf(
            "озон", "озоне", "осона", "ozon", "вайлдберриз", "вайлдбериз", "wildberries",
            "вб", "wb", "маркетплейс", "алиэкспресс", "aliexpress", "алик", "ламод", "lamoda",
            "авито", "avito", "мегамаркет", "ситилинк", "днс", "dns", "мвидео", "эльдорадо",
            "технопарк", "restore", "одежд", "обув", "кроссовк", "ботинк", "кеды", "туфл",
            "куртк", "пуховик", "пальто", "джинс", "брюк", "штаны", "футболк", "рубашк",
            "свитер", "толстовк", "худи", "кофт", "плать", "юбк", "костюм", "носки", "носков",
            "белье", "шапк", "шарф", "перчатк", "сумк", "рюкзак", "кошелек", "часы", "украшен",
            "телефон", "смартфон", "айфон", "iphone", "самсунг", "samsung", "ноутбук", "компьютер",
            "монитор", "клавиатур", "мышк", "наушник", "планшет", "зарядк", "кабел", "чехол",
            "гаджет", "техник", "электроник", "шопинг", "тц", "канцеляр", "инструмент",
            "зоомагазин", "корм", "корма", "наполнител", "кошк", "собак"
        ),
        "подписк" to listOf(
            "подпис", "прайм", "spotify", "спотифай", "netflix", "нетфликс", "youtube", "ютуб",
            "премиум", "telegram", "телеграм", "кинопоиск", "иви", "ivi", "окко", "okko",
            "wink", "винк", "icloud", "айклауд", "облак", "dropbox", "pcloud", "vpn", "впн",
            "прокси", "chatgpt", "чатгпт", "openai", "gemini", "claude", "midjourney",
            "нейросет", "copilot", "github", "jetbrains", "adobe", "figma", "notion", "букмейт"
        ),
        "услуг" to listOf(
            "госпошлин", "пошлин", "налог", "фнс", "нотариус", "юрист", "адвокат", "бухгалтер",
            "химчистк", "прачечн", "ателье", "пошив", "ремонт", "мастер", "почта", "почту",
            "почте", "сдэк", "сдек", "cdek", "боксберри", "boxberry", "курьер", "комисси",
            "обслуживан", "репетитор", "курсы", "курса", "обучен", "учеба", "учебу", "автошкол",
            "фотосесси", "печать", "ксерокоп", "типограф", "дубликат", "клининг", "уборк", "грузчик"
        ),
        "спорт" to listOf(
            "зал", "зале", "зала", "качалк", "фитнес", "абонемент", "бассейн", "тренировк",
            "тренер", "волейбол", "футбол", "баскетбол", "теннис", "бокс", "единоборств",
            "йога", "йогу", "йоги", "пилатес", "марафон", "секци", "спортзал", "спортпит",
            "протеин", "креатин", "коллаген", "гейнер", "спортмастер", "декатлон", "инвентар",
            "гантел", "скакалк", "корт", "манеж", "стадион"
        ),
        "красот" to listOf(
            "парикмахер", "стрижк", "барбершоп", "барбер", "маникюр", "педикюр", "ногти", "ногтей",
            "брови", "бровей", "ресниц", "эпиляц", "депиляц", "шугаринг", "косметолог", "салон",
            "спа", "spa", "косметик", "парфюм", "духи", "духов", "крем", "крема", "кремы",
            "шампун", "гель", "дезодорант", "бритв", "летуаль", "подружк", "макияж",
            "помад", "тушь", "солярий", "баня", "баню", "саун"
        ),
        "путешеств" to listOf(
            "отпуск", "путевк", "тур", "тура", "туру", "турагентств", "отель", "отеле", "отеля",
            "гостиниц", "хостел", "апартамент", "бронь", "бронирован", "авиабилет", "авиа",
            "самолет", "перелет", "рейс", "аэропорт", "аэрофлот", "побед", "s7", "авиасейлс",
            "aviasales", "островок", "суточно", "ржд", "поезд", "купе", "плацкарт", "сапсан",
            "ласточк", "виза", "визу", "визы", "загран", "чемодан", "экскурси", "роуминг", "курорт"
        ),
        "подарк" to listOf(
            "подарок", "подарк", "подарили", "цветы", "цветов", "букет", "розы", "роз",
            "открытк", "сувенир", "праздник", "др", "юбилей", "свадьб", "поздравлен",
            "благотворительн", "пожертвован", "чаевые", "стипенд", "алимент", "пособи",
            "выигрыш", "приз", "лотере"
        ),
        "зарплат" to listOf(
            "зп", "аванс", "оклад", "получк", "зарплат", "отпускн", "больничн"
        ),
        "прем" to listOf(
            "преми", "бонус", "надбавк", "тринадцат", "вознагражден", "kpi"
        ),
        "фриланс" to listOf(
            "фриланс", "подработк", "заказ", "проект", "халтур", "гонорар",
            "шабашк", "калым", "самозанят"
        ),
        "инвестиц" to listOf(
            "инвестиц", "дивиденд", "купон", "акци", "облигац", "брокер",
            "фонд", "etf", "крипт", "usdt", "биткоин", "btc", "бкс", "финам"
        ),
        "процент" to listOf(
            "процент", "вклад", "депозит", "накопительн", "капитализац"
        ),
        "кешбэк" to listOf(
            "кешбэк", "кэшбэк", "кешбек", "кэшбек", "кэш", "кеш",
            "балл", "спасибо", "возврат", "рефанд", "refund", "вычет"
        )
    )

    fun match(
        tokens: List<String>,
        categories: List<Category>,
        operationType: TransactionType,
        textEmbedder: TextEmbedder,
        learnedKeywords: Map<String, String> = emptyMap(),
        excludedIndices: Set<Int> = emptySet(),
        maxStage: CategoryMatchStage = CategoryMatchStage.EMBEDDER
    ): MatchedCategory {
        val lowerTokens = tokens.map(::normalize)

        // Фильтруем категории по типу операции (расход или доход)
        val candidateCategories = categories.filter { cat ->
            when (operationType) {
                TransactionType.INCOME -> cat.type == CategoryType.INCOME
                TransactionType.EXPENSE -> cat.type == CategoryType.EXPENSE
                TransactionType.TRANSFER -> true
            }
        }

        // Уровень 3а. Двусловные бренды и устойчивые фразы
        for (i in 0 until lowerTokens.lastIndex) {
            if (i in excludedIndices || (i + 1) in excludedIndices) continue
            val w1 = lowerTokens[i]
            val w2 = lowerTokens[i + 1]

            val matched = PHRASE_SYNONYMS.entries.firstNotNullOfOrNull { (root, phrases) ->
                if (phrases.any { phrase -> matchesPhrase(w1, w2, phrase) }) {
                    findCategoryByRoot(candidateCategories, root)
                } else {
                    null
                }
            }

            if (matched != null) {
                return MatchedCategory(matched, isDirectNameMatch = false, setOf(i, i + 1))
            }
        }

        // 1. Уровень 1. Прямое совпадение по стеммингу с названием категории (дословное)
        for (i in lowerTokens.indices) {
            if (i in excludedIndices) continue
            val token = lowerTokens[i]
            if (token in STOP_WORDS) continue
            val tokenStem = RussianStemmer.stem(token)

            val matched = candidateCategories.firstOrNull { cat ->
                cat.name.split(" ").any { word ->
                    val normalizedWord = normalize(word)
                    val catStem = RussianStemmer.stem(normalizedWord)
                    catStem.length > 2 && (tokenStem == catStem || token == normalizedWord)
                }
            }

            if (matched != null) {
                return MatchedCategory(matched, isDirectNameMatch = true, setOf(i))
            }
        }

        // 2. Уровень 2. Адаптивная память пользователя
        if (learnedKeywords.isNotEmpty()) {
            for (i in lowerTokens.indices) {
                if (i in excludedIndices) continue
                val token = lowerTokens[i]
                if (token in STOP_WORDS || token.length <= 2) continue
                val tokenStem = RussianStemmer.stem(token)

                val learnedCatId = learnedKeywords[token] ?: learnedKeywords[tokenStem]
                if (learnedCatId != null) {
                    val matched = candidateCategories.firstOrNull { it.id == learnedCatId }
                    if (matched != null) {
                        val isDirect = matched.name.split(" ").any { word ->
                            RussianStemmer.stem(normalize(word)) == tokenStem
                        }
                        return MatchedCategory(matched, isDirectNameMatch = isDirect, setOf(i))
                    }
                }
            }
        }

        // Уровень 2.5. Нечёткий поиск по названиям категорий (опечатки)
        for (i in lowerTokens.indices) {
            if (i in excludedIndices) continue
            val token = lowerTokens[i]
            if (token in STOP_WORDS || token.length <= 3) continue

            val matched = candidateCategories.firstOrNull { cat ->
                cat.name.split(" ").any { word ->
                    DamerauLevenshtein.isSimilar(token, normalize(word))
                }
            }

            if (matched != null) {
                return MatchedCategory(matched, isDirectNameMatch = true, setOf(i))
            }
        }

        if (maxStage == CategoryMatchStage.PHRASES) {
            return MatchedCategory(null, isDirectNameMatch = false, emptySet())
        }

        // Уровень 3б. Словарь синонимов и мерчантов: сначала точные/префиксные совпадения по всем токенам,
        // затем нечёткий поиск опечаток (защита от ложных срабатываний вроде «поезд» -> «проезд»)
        findSynonymMatch(lowerTokens, candidateCategories, excludedIndices, allowFuzzy = false)?.let {
            return it
        }
        findSynonymMatch(lowerTokens, candidateCategories, excludedIndices, allowFuzzy = true)?.let {
            return it
        }

        // Уровень 4. On-Device векторный эмбеддер
        if (maxStage == CategoryMatchStage.EMBEDDER) {
            for (i in tokens.indices) {
                if (i in excludedIndices) continue
                val rawToken = tokens[i].trim()
                val lowerToken = lowerTokens[i]
                if (lowerToken in STOP_WORDS || lowerToken.length <= 3) continue
                val bestCategory = textEmbedder.findBestMatch(
                    token = rawToken,
                    candidates = candidateCategories,
                    labelSelector = { it.name },
                    minSimilarity = textEmbedder.minCategorySimilarity
                )
                if (bestCategory != null) {
                    return MatchedCategory(bestCategory, isDirectNameMatch = false, setOf(i))
                }
            }
        }

        return MatchedCategory(null, isDirectNameMatch = false, emptySet())
    }

    private fun findSynonymMatch(
        lowerTokens: List<String>,
        candidateCategories: List<Category>,
        excludedIndices: Set<Int>,
        allowFuzzy: Boolean,
    ): MatchedCategory? {
        for (i in lowerTokens.indices) {
            if (i in excludedIndices) continue
            val token = lowerTokens[i]
            if (token in STOP_WORDS) continue

            val matched = CATEGORY_SYNONYMS.entries.firstNotNullOfOrNull { (root, synonyms) ->
                val isHit = synonyms.any { syn ->
                    if (allowFuzzy) matchesSynonymFuzzy(token, syn) else matchesSynonymExact(token, syn)
                }
                if (isHit) findCategoryByRoot(candidateCategories, root) else null
            }

            if (matched != null) {
                return MatchedCategory(matched, isDirectNameMatch = false, setOf(i))
            }
        }
        return null
    }

    private fun matchesPhrase(w1: String, w2: String, phraseTemplate: String): Boolean {
        val parts = phraseTemplate.split(' ')
        return parts.size == 2 && w1.startsWith(parts[0]) && w2.startsWith(parts[1])
    }

    private fun normalize(text: String): String =
        text.lowercase().replace('ё', 'е').trim()

    private fun findCategoryByRoot(
        candidateCategories: List<Category>,
        root: String
    ): Category? = candidateCategories.firstOrNull { cat ->
        cat.name.split(" ").any { word ->
            val normalizedWord = normalize(word)
            RussianStemmer.stem(normalizedWord).startsWith(root) || normalizedWord.startsWith(root)
        }
    }

    private fun matchesSynonymExact(token: String, syn: String): Boolean =
        token == syn || (syn.length >= 5 && token.startsWith(syn))

    private fun matchesSynonymFuzzy(token: String, syn: String): Boolean =
        syn.length >= 5 && token.length >= 5 && DamerauLevenshtein.isSimilar(token, syn)
}