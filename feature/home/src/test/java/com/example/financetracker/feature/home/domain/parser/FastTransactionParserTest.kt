package com.example.financetracker.feature.home.domain.parser

import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.feature.home.domain.parser.extractor.KeywordExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * Регрессионные и функциональные юнит-тесты оркестратора быстрого ввода [FastTransactionParser].
 * Проверяют корректность работы конвейера экстракторов/матчеров, защиту от коллизий даты и суммы,
 * обработку опечаток, словесных числительных, неявных доходов и обучения словаря.
 */
class FastTransactionParserTest {

    @Test
    fun explicitIncomeRetainsCategoryEvidence() {
        for ((phrase, expected) in listOf("подарили 5000" to "cat_gifts_inc", "получил 5000" to null, "аванс 5000" to "cat_salary")) {
            val draft = FastTransactionParser.parse(phrase, fullDefaultCategories, testAccounts)
            assertEquals(phrase, TransactionType.INCOME, draft.type)
            assertEquals(phrase, expected, draft.categoryId)
        }
    }

    @Test
    fun transferMarkerMustBeAWholeWord() {
        val expense = FastTransactionParser.parse("переводчик 1500", fullDefaultCategories, testAccounts)
        assertEquals(TransactionType.EXPENSE, expense.type)
        assertNull(expense.targetAccountId)
        val transfer = FastTransactionParser.parse("перевёл 1500 с тинькофф на сбер", fullDefaultCategories, testAccounts)
        assertEquals(TransactionType.TRANSFER, transfer.type)
        assertEquals("acc_tbank", transfer.accountId)
        assertEquals("acc_sber", transfer.targetAccountId)
    }

    @Test
    fun repairPhraseIsKeptInNote() {
        val draft = FastTransactionParser.parse("ремонт авто 3000", fullDefaultCategories, testAccounts)
        assertEquals("cat_auto", draft.categoryId)
        assertEquals("Ремонт авто", draft.note)
    }

    private val testAccounts = listOf(
        Account(id = "acc_tbank", name = "Тинькофф", balance = Money.ofMajor(10000), type = AccountType.CARD, isDefault = true),
        Account(id = "acc_sber", name = "Сбербанк", balance = Money.ofMajor(5000), type = AccountType.CARD),
        Account(id = "acc_sovkom", name = "Совкомбанк", balance = Money.ofMajor(2000), type = AccountType.CARD),
        Account(id = "acc_cash", name = "Наличные", balance = Money.ofMajor(1500), type = AccountType.CASH)
    )

    private val fullBankAccounts = testAccounts + listOf(
        Account(id = "acc_alfa", name = "Альфа-Банк", balance = Money.ofMajor(12000), type = AccountType.CARD),
        Account(id = "acc_vtb", name = "ВТБ", balance = Money.ofMajor(8000), type = AccountType.CARD),
        Account(id = "acc_ozon", name = "Ozon Банк", balance = Money.ofMajor(3000), type = AccountType.CARD),
        Account(id = "acc_yandex", name = "Яндекс Пэй", balance = Money.ofMajor(4000), type = AccountType.CARD),
        Account(id = "acc_raif", name = "Райффайзен", balance = Money.ofMajor(7000), type = AccountType.CARD),
        Account(id = "acc_gpb", name = "Газпромбанк", balance = Money.ofMajor(9000), type = AccountType.CARD),
        Account(id = "acc_savings", name = "Копилка", balance = Money.ofMajor(50000), type = AccountType.SAVINGS),
        Account(id = "acc_broker", name = "Брокерский счёт", balance = Money.ofMajor(120000), type = AccountType.INVESTMENT),
    )

    private val testCategories = listOf(
        Category(id = "cat_food", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_food"),
        Category(id = "cat_transport", name = "Транспорт", type = CategoryType.EXPENSE, iconRes = "ic_transport"),
        Category(id = "cat_auto", name = "Авто", type = CategoryType.EXPENSE, iconRes = "ic_auto"),
        Category(id = "cat_cafe", name = "Кафе", type = CategoryType.EXPENSE, iconRes = "ic_cafe"),
        Category(id = "cat_sport", name = "Спорт", type = CategoryType.EXPENSE, iconRes = "ic_sport"),
        Category(id = "cat_salary", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_salary"),
        Category(id = "cat_freelance", name = "Фриланс", type = CategoryType.INCOME, iconRes = "ic_freelance")
    )

    private val fullDefaultCategories = listOf(
        Category(id = "cat_food", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries"),
        Category(id = "cat_cafe", name = "Кафе и рестораны", type = CategoryType.EXPENSE, iconRes = "ic_category_cafe"),
        Category(id = "cat_transport", name = "Транспорт", type = CategoryType.EXPENSE, iconRes = "ic_category_transport"),
        Category(id = "cat_housing", name = "Жильё", type = CategoryType.EXPENSE, iconRes = "ic_category_housing"),
        Category(id = "cat_internet", name = "Связь и интернет", type = CategoryType.EXPENSE, iconRes = "ic_category_internet"),
        Category(id = "cat_health", name = "Здоровье", type = CategoryType.EXPENSE, iconRes = "ic_category_health"),
        Category(id = "cat_entertainment", name = "Развлечения", type = CategoryType.EXPENSE, iconRes = "ic_category_entertainment"),
        Category(id = "cat_shopping", name = "Покупки", type = CategoryType.EXPENSE, iconRes = "ic_category_shopping"),
        Category(id = "cat_subscriptions", name = "Подписки", type = CategoryType.EXPENSE, iconRes = "ic_category_subscriptions"),
        Category(id = "cat_services", name = "Услуги", type = CategoryType.EXPENSE, iconRes = "ic_category_bills"),
        Category(id = "cat_sport", name = "Спорт", type = CategoryType.EXPENSE, iconRes = "ic_category_sport"),
        Category(id = "cat_beauty", name = "Красота и уход", type = CategoryType.EXPENSE, iconRes = "ic_category_beauty"),
        Category(id = "cat_auto", name = "Авто", type = CategoryType.EXPENSE, iconRes = "ic_category_car"),
        Category(id = "cat_travel", name = "Путешествия", type = CategoryType.EXPENSE, iconRes = "ic_category_travel"),
        Category(id = "cat_gifts", name = "Подарки", type = CategoryType.EXPENSE, iconRes = "ic_category_gifts"),
        Category(id = "cat_other_exp", name = "Другое", type = CategoryType.EXPENSE, iconRes = "ic_category_other"),
        Category(id = "cat_salary", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary"),
        Category(id = "cat_bonus", name = "Премия", type = CategoryType.INCOME, iconRes = "ic_category_bonus"),
        Category(id = "cat_freelance", name = "Фриланс", type = CategoryType.INCOME, iconRes = "ic_category_freelance"),
        Category(id = "cat_investments", name = "Инвестиции", type = CategoryType.INCOME, iconRes = "ic_category_investments"),
        Category(id = "cat_percent", name = "Проценты", type = CategoryType.INCOME, iconRes = "ic_category_percent"),
        Category(id = "cat_cashback", name = "Кешбэк", type = CategoryType.INCOME, iconRes = "ic_category_cashback"),
        Category(id = "cat_gifts_inc", name = "Подарки", type = CategoryType.INCOME, iconRes = "ic_category_gifts"),
        Category(id = "cat_other_inc", name = "Другое", type = CategoryType.INCOME, iconRes = "ic_category_other"),
    )

    /**
     * Проверяет, что числа календарной даты (например, «24» из «24 октября») поглощаются DateExtractor
     * и не путаются с суммой операции.
     */
    @Test
    fun `date number is not confused with transaction amount`() {
        val draft = FastTransactionParser.parse(
            text = "24 октября продукты 1500",
            categories = testCategories,
            accounts = testAccounts,
            defaultAccountId = "acc_tbank"
        )

        assertEquals(Money.ofMajor(1500), draft.amount)
        assertEquals("cat_food", draft.categoryId)
        assertEquals("", draft.note)
        assertNotNull(draft.date)

        val cal = Calendar.getInstance().apply { timeInMillis = draft.date!! }
        assertEquals(24, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.OCTOBER, cal.get(Calendar.MONTH))
    }

    /**
     * Проверяет, что синонимы и названия заведений сохраняются в заметке, а имя категории очищается из текста.
     */
    @Test
    fun `synonym and merchant words are preserved in note while direct category name is removed`() {
        val taxiDraft = FastTransactionParser.parse(
            text = "Такси вчера 500 с карты",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals("cat_transport", taxiDraft.categoryId)
        assertEquals(Money.ofMajor(500), taxiDraft.amount)
        assertEquals("Такси", taxiDraft.note)
        assertNotNull(taxiDraft.date)

        val directDraft = FastTransactionParser.parse(
            text = "Транспорт 500",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals("cat_transport", directDraft.categoryId)
        assertEquals(Money.ofMajor(500), directDraft.amount)
        assertEquals("", directDraft.note)
    }

    /**
     * Проверяет сохранение полного состава покупки и магазина в заметке при списании в супермаркетах.
     */
    @Test
    fun `grocery phrase retains merchant and items in note`() {
        val draft = FastTransactionParser.parse(
            text = "Пятёрочка сыр и кофе 1200",
            categories = testCategories,
            accounts = testAccounts
        )

        assertEquals("cat_food", draft.categoryId)
        assertEquals(Money.ofMajor(1200), draft.amount)
        assertEquals("Пятёрочка сыр и кофе", draft.note)
    }

    /**
     * Проверяет распознавание категорий и счетов при наличии опечаток с помощью Fuzzy-сопоставления Дамерау-Левенштейна.
     */
    @Test
    fun `typos in category and bank names are resolved by fuzzy matching`() {
        val draft = FastTransactionParser.parse(
            text = "прадукты 800 с савкомбанка",
            categories = testCategories,
            accounts = testAccounts
        )

        assertEquals("cat_food", draft.categoryId)
        assertEquals("acc_sovkom", draft.accountId)
        assertEquals(Money.ofMajor(800), draft.amount)
    }

    /**
     * Проверяет сопоставление банковского сленга («совка» -> Совкомбанк) и поглощение предлогов («с»).
     */
    @Test
    fun `bank slang resolves correctly and consumes prepositions`() {
        val draft = FastTransactionParser.parse(
            text = "кофе 300 с совка",
            categories = testCategories,
            accounts = testAccounts
        )

        assertEquals("acc_sovkom", draft.accountId)
        assertEquals("cat_cafe", draft.categoryId)
        assertEquals(Money.ofMajor(300), draft.amount)
        assertEquals("Кофе", draft.note)
    }

    /**
     * Проверяет корректность разбора разделителей тысяч («20.000») и словесных числительных («полторы тысячи»).
     */
    @Test
    fun `thousand separators and composite word numbers are parsed properly`() {
        val salaryDraft = FastTransactionParser.parse(
            text = "20.000 зарплата на сбер",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals(Money.ofMajor(20000), salaryDraft.amount)
        assertEquals(TransactionType.INCOME, salaryDraft.type)
        assertEquals("cat_salary", salaryDraft.categoryId)
        assertEquals("acc_sber", salaryDraft.accountId)

        val wordsDraft = FastTransactionParser.parse(
            text = "купил наушники за полторы тысячи",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals(Money.ofMajor(1500), wordsDraft.amount)
        assertEquals(TransactionType.EXPENSE, wordsDraft.type)
        assertEquals("Купил наушники", wordsDraft.note)
    }

    /**
     * Проверяет точный парсинг копеек («199.90» -> 19 990 копеек) и суффикса «к» («1.5к» -> 1 500 ₽).
     */
    @Test
    fun `fractional amount and thousand suffix are parsed to correct money`() {
        val coffeeDraft = FastTransactionParser.parse(
            text = "Кофе 199.90",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals(Money(19_990L), coffeeDraft.amount)
        assertEquals("cat_cafe", coffeeDraft.categoryId)

        val salaryDraft = FastTransactionParser.parse(
            text = "Зарплата 1.5к",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals(Money.ofMajor(1500), salaryDraft.amount)
        assertEquals("cat_salary", salaryDraft.categoryId)
    }

    /**
     * Проверяет извлечение относительных дат («в прошлую пятницу») и числового формата («24.10»).
     */
    @Test
    fun `numeric date and weekday formats are supported`() {
        val numericDateDraft = FastTransactionParser.parse(
            text = "24.10 такси 2500",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals(Money.ofMajor(2500), numericDateDraft.amount)
        assertEquals("cat_transport", numericDateDraft.categoryId)
        assertEquals("Такси", numericDateDraft.note)
        val cal = Calendar.getInstance().apply { timeInMillis = numericDateDraft.date!! }
        assertEquals(24, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.OCTOBER, cal.get(Calendar.MONTH))

        val weekdayDraft = FastTransactionParser.parse(
            text = "в прошлую пятницу кино 800",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals(Money.ofMajor(800), weekdayDraft.amount)
        assertEquals("Кино", weekdayDraft.note)
        assertNotNull(weekdayDraft.date)
    }

    /**
     * Проверяет, что бензин автоматически определяется в категорию «Авто».
     */
    @Test
    fun `auto category matches gasoline`() {
        val draft = FastTransactionParser.parse(
            text = "бензин 2500",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals(Money.ofMajor(2500), draft.amount)
        assertEquals("cat_auto", draft.categoryId)
        assertEquals("Бензин", draft.note)
    }

    /**
     * Проверяет автоматическое переключение типа операции на INCOME при совпадении с исторической категорией доходов.
     */
    @Test
    fun `custom income category switches transaction type automatically`() {
        val draft = FastTransactionParser.parse(
            text = "фриланс 15000",
            categories = testCategories,
            accounts = testAccounts
        )

        assertEquals(TransactionType.INCOME, draft.type)
        assertEquals("cat_freelance", draft.categoryId)
        assertEquals(Money.ofMajor(15000), draft.amount)
        assertEquals("", draft.note)
    }

    /**
     * Проверяет подбор категории через векторный эмбеддинг / синоним («спортзал» -> Спорт).
     */
    @Test
    fun `custom category matches via embedding or synonym`() {
        val draft = FastTransactionParser.parse(
            text = "спортзал 2500",
            categories = testCategories,
            accounts = testAccounts
        )

        assertEquals("cat_sport", draft.categoryId)
        assertEquals(Money.ofMajor(2500), draft.amount)
        assertEquals("Спортзал", draft.note)
    }

    /**
     * Проверяет корректность обработки пустой или пробельной фразы.
     */
    @Test
    fun `empty input returns empty draft`() {
        val draft = FastTransactionParser.parse(
            text = "   ",
            categories = testCategories,
            accounts = testAccounts
        )
        assertNull(draft.amount)
        assertNull(draft.categoryId)
        assertEquals("", draft.note)
    }

    /**
     * Проверяет фильтрацию шумовых слов (глаголы, даты, суммы) экстрактором ключевых слов [KeywordExtractor].
     */
    @Test
    fun `keyword extractor cleanly separates category words from account sources and filters noise`() {
        val result = KeywordExtractor.extractCandidates(
            rawText = "купил вкусную шавуху вчера за 350 с заначки",
            categories = testCategories,
            accounts = testAccounts,
            finalCategory = testCategories.first { it.id == "cat_cafe" },
            finalAccount = testAccounts.first { it.id == "acc_cash" },
            wasCategoryManuallyChanged = true
        )

        // В категорию попала только «шавуха» (стем «шавух») и «вкусн», но не дата, сумма, глагол или счёт
        assertTrue(result.categoryKeywordStems.contains("шавух"))
        assertFalse(result.categoryKeywordStems.contains("купил"))
        assertFalse(result.categoryKeywordStems.contains("вчер"))
        assertFalse(result.categoryKeywordStems.contains("заначк"))

        // В алиас счёта попала только «заначка» после предлога «с»
        assertTrue(result.accountAliasStems.contains("заначк"))
        assertFalse(result.accountAliasStems.contains("шавух"))
    }

    /**
     * Проверяет игнорирование точного совпадения имени категории во избежание дублирования ключевых слов.
     */
    @Test
    fun `keyword extractor skips direct category name to avoid redundant keywords`() {
        val result = KeywordExtractor.extractCandidates(
            rawText = "продукты 1000",
            categories = testCategories,
            accounts = testAccounts,
            finalCategory = testCategories.first { it.id == "cat_food" },
            finalAccount = testAccounts.first()
        )

        assertTrue(result.categoryKeywordStems.isEmpty())
        assertTrue(result.accountAliasStems.isEmpty())
    }

    /**
     * Проверяет приоритет сохраненных пользовательских ключевых слов и алиасов над базовыми правилами.
     */
    @Test
    fun `learned memory overrides defaults and resolves custom user slang`() {
        val householdCat = Category(
            id = "cat_household",
            name = "Бытовая химия",
            type = CategoryType.EXPENSE,
            iconRes = "ic_other"
        )
        val categories = testCategories + householdCat

        val draft = FastTransactionParser.parse(
            text = "мыло 200 из заначки",
            categories = categories,
            accounts = testAccounts,
            learnedCategoryKeywords = mapOf("мыл" to "cat_household"),
            learnedAccountAliases = mapOf("заначк" to "acc_cash")
        )

        assertEquals("cat_household", draft.categoryId)
        assertEquals("acc_cash", draft.accountId)
        assertEquals(Money.ofMajor(200), draft.amount)
        assertEquals("Мыло", draft.note)
    }

    /**
     * Проверяет обучение алиасов счетов при ручной правке пользователя без добавления паразитных слов в категорию.
     */
    @Test
    fun `manual account change learns prepositionless account alias without polluting category`() {
        val kopilka = Account(id = "acc_kopilka", name = "Копилка", balance = Money.ofMajor(5000), type = AccountType.SAVINGS)
        val accounts = testAccounts + kopilka

        val result = KeywordExtractor.extractCandidates(
            rawText = "такси карман",
            categories = testCategories,
            accounts = accounts,
            finalCategory = testCategories.first { it.id == "cat_transport" },
            finalAccount = kopilka,
            wasCategoryManuallyChanged = false,
            wasAccountManuallyChanged = true
        )

        assertTrue(result.accountAliasStems.contains("карман"))
        assertFalse(result.categoryKeywordStems.contains("карман"))
    }

    /**
     * Проверяет все новые дефолтные категории расходов на реалистичных фразах быстрого и голосового ввода.
     */
    @Test
    fun `realistic voice expense phrases map to new 16-category catalog`() {
        val cases = listOf(
            "заказал продукты в яндекс лавке на 1850 с тинька" to "cat_food",
            "зашёл в вкусвилл за сыром и хлебом 640" to "cat_food",
            "яндекс еда бургер и кофе 790 с альфы" to "cat_cafe",
            "яндекс такси до дома 420" to "cat_transport",
            "оплатил интернет и домашний вайфай 750 со сбера" to "cat_internet",
            "заплатил за ипотеку и жкх 35000" to "cat_housing",
            "купил лекарства в аптеке 1320" to "cat_health",
            "сходил в кино 900" to "cat_entertainment",
            "кроссовки на вайлдберриз 4500 с тинька" to "cat_shopping",
            "оплата подписки яндекс плюс 399" to "cat_subscriptions",
            "ремонт обуви в мастерской 1100 наличкой" to "cat_services",
            "абонемент в спортзал на месяц 3500" to "cat_sport",
            "стрижка в барбершопе за 1600 с втб" to "cat_beauty",
            "заправка на лукойле 2800 по карте" to "cat_auto",
            "купил билеты на поезд ржд 6400" to "cat_travel",
            "купил цветы и подарок маме 3000" to "cat_gifts",
        )

        for ((phrase, expectedCategoryId) in cases) {
            val draft = FastTransactionParser.parse(
                text = phrase,
                categories = fullDefaultCategories,
                accounts = fullBankAccounts,
                defaultAccountId = "acc_tbank"
            )
            assertEquals("Expected EXPENSE for '$phrase'", TransactionType.EXPENSE, draft.type)
            assertEquals("Category mismatch for '$phrase'", expectedCategoryId, draft.categoryId)
            assertNotNull("Amount missing for '$phrase'", draft.amount)
        }
    }

    /**
     * Проверяет, что фразы с двумя/тремя словами и падежными окончаниями в PHRASE_SYNONYMS не теряют категорию
     * и что оплата телефона не путается с покупкой телефона.
     */
    @Test
    fun `phrase synonyms disambiguate brand and service collisions`() {
        val phoneTopUp = FastTransactionParser.parse(
            text = "оплата телефона 600 с тинька",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts
        )
        assertEquals("cat_internet", phoneTopUp.categoryId)

        val phoneRepair = FastTransactionParser.parse(
            text = "ремонт телефона 4200",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts
        )
        assertEquals("cat_services", phoneRepair.categoryId)

        val phoneBuy = FastTransactionParser.parse(
            text = "купил новый телефон 45000",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts
        )
        assertEquals("cat_shopping", phoneBuy.categoryId)

        val cosmetics = FastTransactionParser.parse(
            text = "крем и тушь в иль де ботэ 3800",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts
        )
        assertEquals("cat_beauty", cosmetics.categoryId)

        val taxRefund = FastTransactionParser.parse(
            text = "пришел налоговый вычет 13000 на сбер",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts
        )
        assertEquals(TransactionType.INCOME, taxRefund.type)
        assertEquals("cat_cashback", taxRefund.categoryId)
        assertEquals("acc_sber", taxRefund.accountId)
    }

    /**
     * Проверяет распознавание всех категорий доходов и разграничение «подарок (расход)» vs «подарили (доход)».
     */
    @Test
    fun `voice income phrases resolve specific income categories and gifts direction`() {
        val giftExpense = FastTransactionParser.parse(
            text = "подарок коллеге 2000 с альфы",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts
        )
        assertEquals(TransactionType.EXPENSE, giftExpense.type)
        assertEquals("cat_gifts", giftExpense.categoryId)
        assertEquals("acc_alfa", giftExpense.accountId)

        val giftIncome = FastTransactionParser.parse(
            text = "подарили 5000 на др на сбер",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts
        )
        assertEquals(TransactionType.INCOME, giftIncome.type)
        assertEquals("cat_gifts_inc", giftIncome.categoryId)
        assertEquals("acc_sber", giftIncome.accountId)

        val cases = listOf(
            "аванс 45 тысяч на сбер" to ("cat_salary" to "acc_sber"),
            "получил премию 30к на тинькофф" to ("cat_bonus" to "acc_tbank"),
            "фриланс проект 18000" to ("cat_freelance" to "acc_tbank"),
            "дивиденды 4200 на альфу" to ("cat_investments" to "acc_alfa"),
            "начислили проценты по вкладу 2350" to ("cat_percent" to "acc_tbank"),
            "кешбэк 1240 на озон" to ("cat_cashback" to "acc_ozon"),
        )

        for ((phrase, expected) in cases) {
            val draft = FastTransactionParser.parse(
                text = phrase,
                categories = fullDefaultCategories,
                accounts = fullBankAccounts,
                defaultAccountId = "acc_tbank"
            )
            assertEquals("Expected INCOME for '$phrase'", TransactionType.INCOME, draft.type)
            assertEquals("Category mismatch for '$phrase'", expected.first, draft.categoryId)
            assertEquals("Account mismatch for '$phrase'", expected.second, draft.accountId)
        }
    }

    /**
     * Проверяет распознавание банковского сленга, копилок, ИИС и защиту от коллизий с Яндексом и Газпромом.
     */
    @Test
    fun `bank slang and collision guards work across realistic voice inputs`() {
        val cases = listOf(
            "кофе 290 с альфы" to ("acc_alfa" to "cat_cafe"),
            "продукты 1500 с втб" to ("acc_vtb" to "cat_food"),
            "аптека 890 с райфа" to ("acc_raif" to "cat_health"),
            "заправка газпром 2400 с гпб" to ("acc_gpb" to "cat_auto"),
            "покупка с халвы 3200 обувь" to ("acc_sovkom" to "cat_shopping"),
            "оплата с яндекс пэй за такси 510" to ("acc_yandex" to "cat_transport"),
            "доставка продуктов яндекс лавка 1200 с тинька" to ("acc_tbank" to "cat_food"),
            "шаурма 320 наличкой" to ("acc_cash" to "cat_cafe"),
        )

        for ((phrase, expected) in cases) {
            val draft = FastTransactionParser.parse(
                text = phrase,
                categories = fullDefaultCategories,
                accounts = fullBankAccounts,
                defaultAccountId = "acc_tbank"
            )
            assertEquals("Account mismatch for '$phrase'", expected.first, draft.accountId)
            assertEquals("Category mismatch for '$phrase'", expected.second, draft.categoryId)
        }

        val transferToSavings = FastTransactionParser.parse(
            text = "перевёл 5000 в заначку со сбера",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts,
            defaultAccountId = "acc_tbank"
        )
        assertEquals(TransactionType.TRANSFER, transferToSavings.type)
        assertEquals("acc_sber", transferToSavings.accountId)
        assertEquals("acc_savings", transferToSavings.targetAccountId)

        val transferSberToTbank = FastTransactionParser.parse(
            text = "перевод со сбера на тинькофф 3000",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts,
            defaultAccountId = "acc_tbank"
        )
        assertEquals(TransactionType.TRANSFER, transferSberToTbank.type)
        assertEquals("acc_sber", transferSberToTbank.accountId)
        assertEquals("acc_tbank", transferSberToTbank.targetAccountId)

        val brokerTransfer = FastTransactionParser.parse(
            text = "перекинул на иис 10000",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts,
            defaultAccountId = "acc_tbank"
        )
        assertEquals(TransactionType.TRANSFER, brokerTransfer.type)
        assertEquals("acc_tbank", brokerTransfer.accountId)
        assertEquals("acc_broker", brokerTransfer.targetAccountId)

        // Слово «инвестиции» при наличии брокерского счёта не перехватывается счётом, а идёт в категорию дохода
        val investmentsIncome = FastTransactionParser.parse(
            text = "инвестиции 15000",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts,
            defaultAccountId = "acc_tbank"
        )
        assertEquals(TransactionType.INCOME, investmentsIncome.type)
        assertEquals("cat_investments", investmentsIncome.categoryId)
        assertEquals("acc_tbank", investmentsIncome.accountId)
    }

    /**
     * Проверяет сложные слитные голосовые фразы без знаков препинания (с датами, словами вместо цифр и буквой «ё»).
     */
    @Test
    fun `spoken voice sentences without punctuation parse date words amount account and note`() {
        val draft1 = FastTransactionParser.parse(
            text = "вчера в пятёрочке купил молоко хлеб и сыр за полторы тысячи наличкой",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts
        )
        assertEquals(TransactionType.EXPENSE, draft1.type)
        assertEquals("cat_food", draft1.categoryId)
        assertEquals("acc_cash", draft1.accountId)
        assertEquals(Money.ofMajor(1500), draft1.amount)
        assertNotNull(draft1.date)

        val draft2 = FastTransactionParser.parse(
            text = "позавчера стрижка в барбершопе за две тысячи с халвы",
            categories = fullDefaultCategories,
            accounts = fullBankAccounts
        )
        assertEquals(TransactionType.EXPENSE, draft2.type)
        assertEquals("cat_beauty", draft2.categoryId)
        assertEquals("acc_sovkom", draft2.accountId)
        assertEquals(Money.ofMajor(2000), draft2.amount)
        assertNotNull(draft2.date)
    }
}