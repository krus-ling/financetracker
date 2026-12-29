package com.example.financetracker.core.database

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.financetracker.core.database.preferences.SeedPreferences
import com.example.financetracker.core.database.repository.CategoryRepositoryImpl
import com.example.financetracker.core.database.repository.FastInputHistoryRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartCategoriesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun freshAndUpgradedSportHaveSameStyleAndKeepIdentity() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val preferences = SeedPreferences(context)
            val dao = db.categoryDao()
            val repository = CategoryRepositoryImpl(
                appDatabase = db,
                categoryDao = dao,
                transactionDao = db.transactionDao(),
                seedPreferences = preferences,
            )
            repository.checkAndSeedDefaultCategories()
            val catalog = dao.getAllCategoriesList()
            assertEquals(24, catalog.size)
            val sport = catalog.single { it.name == "Спорт" }
            assertEquals("ic_category_sport", sport.iconRes)

            for (style in listOf("ic_category_sport|0F5C4A|FFFFFF", "custom")) {
                dao.updateCategory(sport.copy(iconRes = style))
                preferences.setSeedVersion(3)
                repository.checkAndSeedDefaultCategories()
                repository.checkAndSeedDefaultCategories()
                val expected = if (style == "custom") style else sport.iconRes
                assertEquals(sport.copy(iconRes = expected), dao.getCategoryById(sport.id))
                assertEquals(24, dao.getCount())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun historyKeepsSixRecentDistinctPhrases() = runBlocking {
        val history = FastInputHistoryRepositoryImpl(context)
        history.clearHistory()
        try {
            for (index in 1..7) history.addPhrase("кофе $index")
            history.addPhrase(" КОФЕ 2 ")
            assertEquals(
                listOf("КОФЕ 2", "кофе 7", "кофе 6", "кофе 5", "кофе 4", "кофе 3"),
                history.observeRecentPhrases().first()
            )
        } finally {
            history.clearHistory()
        }
        assertTrue(history.observeRecentPhrases().first().isEmpty())
    }
}
