package com.example.financetracker.feature.home.data.ai

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.feature.home.domain.parser.FastTransactionParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.system.measureTimeMillis

@RunWith(AndroidJUnit4::class)
class OnDeviceBertEmbedderTest {

    @Test
    fun rubertMiniRetrieverMatchesCategoriesAndRejectsNoise() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val embedder = OnDeviceBertEmbedder(context)
        val warmUpMs = measureTimeMillis { embedder.warmUp() }

        val categories = listOf("Питомцы", "Ремонт", "Спорт", "Здоровье", "Продукты", "Транспорт")
        val expectedMatches = mapOf(
            "корм" to "Питомцы",
            "перфоратор" to "Ремонт",
            "таблетки" to "Здоровье",
            "метро" to "Транспорт",
            "тренировка" to "Спорт",
            "ветеринар" to "Питомцы"
        )
        val noiseQueries = listOf("встреча", "купил", "наушники")

        val catVectors = categories.associateWith { embedder.embedCaseInvariant(it) }

        val inferenceMs = measureTimeMillis {
            for ((query, expected) in expectedMatches) {
                val qVec = embedder.embed(query)
                assertEquals(312, qVec.size)
                val scores = categories.map { cat ->
                    cat to embedder.cosineSimilarity(qVec, catVectors[cat]!!)
                }.sortedByDescending { it.second }
                println("MINI_RETRIEVER '$query' -> ${scores.joinToString { "${it.first}=${"%.3f".format(it.second)}" }}")

                val matched = embedder.findBestMatch(
                    token = query,
                    candidates = categories,
                    labelSelector = { it },
                    minSimilarity = embedder.minCategorySimilarity
                )
                assertEquals("Query '$query' mismatch", expected, matched)
            }

            for (noise in noiseQueries) {
                val qVec = embedder.embed(noise)
                val scores = categories.map { cat ->
                    cat to embedder.cosineSimilarity(qVec, catVectors[cat]!!)
                }.sortedByDescending { it.second }
                println("MINI_RETRIEVER noise '$noise' -> ${scores.joinToString { "${it.first}=${"%.3f".format(it.second)}" }}")

                val matched = embedder.findBestMatch(
                    token = noise,
                    candidates = categories,
                    labelSelector = { it },
                    minSimilarity = embedder.minCategorySimilarity
                )
                assertNull("Noise '$noise' should not match category", matched)
            }
        }
        println("MINI_RETRIEVER warmUp=${warmUpMs}ms, total inference (9 queries)=${inferenceMs}ms")
        embedder.close()
    }

    @Test
    fun fastTransactionParserWithRealBertResolvesVoiceInputsAndAccounts() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val embedder = OnDeviceBertEmbedder(context)
        embedder.warmUp()

        val categories = listOf(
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
            Category(id = "cat_salary", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary"),
            Category(id = "cat_bonus", name = "Премия", type = CategoryType.INCOME, iconRes = "ic_category_bonus"),
            Category(id = "cat_investments", name = "Инвестиции", type = CategoryType.INCOME, iconRes = "ic_category_investments"),
        )
        val accounts = listOf(
            Account(id = "acc_tbank", name = "Тинькофф", balance = Money.ofMajor(10000), type = AccountType.CARD, isDefault = true),
            Account(id = "acc_sber", name = "Сбербанк", balance = Money.ofMajor(8000), type = AccountType.CARD),
            Account(id = "acc_alfa", name = "Альфа-Банк", balance = Money.ofMajor(6000), type = AccountType.CARD),
            Account(id = "acc_yandex", name = "Яндекс Пэй", balance = Money.ofMajor(4000), type = AccountType.CARD),
            Account(id = "acc_cash", name = "Наличные", balance = Money.ofMajor(2000), type = AccountType.CASH),
            Account(id = "acc_savings", name = "Заначка на отпуск", balance = Money.ofMajor(25000), type = AccountType.SAVINGS),
        )

        val voiceCases = listOf(
            "заплатил за яндекс еду 640 с альфы" to Triple("cat_cafe", "acc_alfa", TransactionType.EXPENSE),
            "оплата с яндекс пэй за кофе 290" to Triple("cat_cafe", "acc_yandex", TransactionType.EXPENSE),
            "вчера заправился на газпроме на 2500 с тинька" to Triple("cat_auto", "acc_tbank", TransactionType.EXPENSE),
            "подписка яндекс плюс 399" to Triple("cat_subscriptions", "acc_tbank", TransactionType.EXPENSE),
            "пришла премия 25000 на сбер" to Triple("cat_bonus", "acc_sber", TransactionType.INCOME),
            "дивиденды 3400" to Triple("cat_investments", "acc_tbank", TransactionType.INCOME),
            "перевёл 5000 в заначку со сбера" to Triple(null, "acc_sber", TransactionType.TRANSFER),
        )

        for ((phrase, expected) in voiceCases) {
            val draft = FastTransactionParser.parse(
                text = phrase,
                categories = categories,
                accounts = accounts,
                defaultAccountId = "acc_tbank",
                textEmbedder = embedder
            )
            println("VOICE_BERT '$phrase' -> type=${draft.type}, cat=${draft.categoryId}, acc=${draft.accountId}, targetAcc=${draft.targetAccountId}, amt=${draft.amount}, note='${draft.note}'")
            assertEquals("Type mismatch for '$phrase'", expected.third, draft.type)
            assertEquals("Account mismatch for '$phrase'", expected.second, draft.accountId)
            if (draft.type == TransactionType.TRANSFER) {
                assertEquals("Target account mismatch for '$phrase'", "acc_savings", draft.targetAccountId)
            }
            if (expected.first != null) {
                assertEquals("Category mismatch for '$phrase'", expected.first, draft.categoryId)
            }
            assertTrue("Amount missing for '$phrase'", draft.amount != null && draft.amount!!.isPositive)
        }

        // Проверяем семантический fallback BERT (слова вне жёсткого словаря, включая букву «ё»)
        val semanticQueries = mapOf(
            "прививка от гриппа 1800" to "cat_health",
            "счёт за свет 1400" to "cat_housing",
            "покупка пылесоса 15000" to "cat_shopping",
        )
        for ((phrase, expectedCat) in semanticQueries) {
            val draft = FastTransactionParser.parse(
                text = phrase,
                categories = categories,
                accounts = accounts,
                defaultAccountId = "acc_tbank",
                textEmbedder = embedder
            )
            println("BERT_SEMANTIC '$phrase' -> cat=${draft.categoryId}, note='${draft.note}'")
            assertEquals("Semantic category mismatch for '$phrase'", expectedCat, draft.categoryId)
        }

        embedder.close()
    }
}