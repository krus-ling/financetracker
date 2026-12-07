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

    private val testAccounts = listOf(
        Account(id = "acc_tbank", name = "Тинькофф", balance = Money.ofMajor(10000), type = AccountType.CARD, isDefault = true),
        Account(id = "acc_sber", name = "Сбербанк", balance = Money.ofMajor(5000), type = AccountType.CARD),
        Account(id = "acc_sovkom", name = "Совкомбанк", balance = Money.ofMajor(2000), type = AccountType.CARD),
        Account(id = "acc_cash", name = "Наличные", balance = Money.ofMajor(1500), type = AccountType.CASH)
    )

    private val testCategories = listOf(
        Category(id = "cat_food", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_food"),
        Category(id = "cat_transport", name = "Транспорт", type = CategoryType.EXPENSE, iconRes = "ic_transport"),
        Category(id = "cat_cafe", name = "Кафе", type = CategoryType.EXPENSE, iconRes = "ic_cafe"),
        Category(id = "cat_sport", name = "Спорт", type = CategoryType.EXPENSE, iconRes = "ic_sport"),
        Category(id = "cat_salary", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_salary"),
        Category(id = "cat_freelance", name = "Фриланс", type = CategoryType.INCOME, iconRes = "ic_freelance")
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
            text = "24.10 бензин 2500",
            categories = testCategories,
            accounts = testAccounts
        )
        assertEquals(Money.ofMajor(2500), numericDateDraft.amount)
        assertEquals("cat_transport", numericDateDraft.categoryId)
        assertEquals("Бензин", numericDateDraft.note)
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
}
