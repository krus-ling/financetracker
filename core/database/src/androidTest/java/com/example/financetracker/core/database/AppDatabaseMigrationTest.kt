package com.example.financetracker.core.database

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Инструментальный тест миграций [AppDatabase] с версии 11 до актуальной версии
 * без destructive fallback — проверяет конвертацию сумм в копейки и сохранность данных.
 */
@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {

    private var migratedDb: AppDatabase? = null

    @After
    fun tearDown() {
        migratedDb?.close()
        migratedDb = null
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(TEST_DB_NAME)
    }

    @Test
    fun migrateFrom11ToLatest_preservesDataAndConvertsMoneyToMinorUnits() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbFile = context.getDatabasePath(TEST_DB_NAME)
        dbFile.parentFile?.mkdirs()
        context.deleteDatabase(TEST_DB_NAME)

        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqliteDb ->
            sqliteDb.execSQL(
                """
                CREATE TABLE `accounts` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `balance` REAL NOT NULL,
                    `currency` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `colorHex` TEXT NOT NULL,
                    `isDefault` INTEGER NOT NULL,
                    `isDeleted` INTEGER NOT NULL,
                    `deletedAt` INTEGER
                )
                """.trimIndent(),
            )
            sqliteDb.execSQL(
                """
                CREATE TABLE `categories` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `iconRes` TEXT NOT NULL,
                    `budgetLimit` REAL,
                    `isSystem` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            sqliteDb.execSQL(
                """
                CREATE TABLE `transactions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `accountId` INTEGER,
                    `targetAccountId` INTEGER,
                    `categoryId` INTEGER,
                    `amount` REAL NOT NULL,
                    `type` TEXT NOT NULL,
                    `dateTime` INTEGER NOT NULL,
                    `note` TEXT,
                    `isDeleted` INTEGER NOT NULL,
                    `deletedAt` INTEGER,
                    `accountNameSnapshot` TEXT,
                    `targetAccountNameSnapshot` TEXT,
                    FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`targetAccountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            sqliteDb.execSQL("CREATE INDEX `index_transactions_accountId` ON `transactions` (`accountId`)")
            sqliteDb.execSQL("CREATE INDEX `index_transactions_categoryId` ON `transactions` (`categoryId`)")
            sqliteDb.execSQL("CREATE INDEX `index_transactions_targetAccountId` ON `transactions` (`targetAccountId`)")
            sqliteDb.execSQL(
                """
                CREATE TABLE `category_keywords` (
                    `keywordStem` TEXT NOT NULL,
                    `categoryId` INTEGER NOT NULL,
                    `usageCount` INTEGER NOT NULL,
                    `lastUsedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`keywordStem`, `categoryId`),
                    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            sqliteDb.execSQL("CREATE INDEX `index_category_keywords_categoryId` ON `category_keywords` (`categoryId`)")
            sqliteDb.execSQL("CREATE INDEX `index_category_keywords_keywordStem` ON `category_keywords` (`keywordStem`)")
            sqliteDb.execSQL(
                """
                CREATE TABLE `account_aliases` (
                    `aliasStem` TEXT NOT NULL,
                    `accountId` INTEGER NOT NULL,
                    `usageCount` INTEGER NOT NULL,
                    `lastUsedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`aliasStem`, `accountId`),
                    FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            sqliteDb.execSQL("CREATE INDEX `index_account_aliases_accountId` ON `account_aliases` (`accountId`)")
            sqliteDb.execSQL("CREATE INDEX `index_account_aliases_aliasStem` ON `account_aliases` (`aliasStem`)")

            sqliteDb.execSQL(
                "INSERT INTO `accounts` (`id`, `name`, `balance`, `currency`, `type`, `colorHex`, `isDefault`, `isDeleted`, `deletedAt`) " +
                    "VALUES (1, 'Основная карта', 5000.25, 'RUB', 'CARD', '#126352', 1, 0, NULL)",
            )
            sqliteDb.execSQL(
                "INSERT INTO `categories` (`id`, `name`, `type`, `iconRes`, `budgetLimit`, `isSystem`) " +
                    "VALUES (1, 'Продукты', 'EXPENSE', 'ic_category_groceries', 1000.50, 1)",
            )
            sqliteDb.execSQL(
                "INSERT INTO `transactions` (`id`, `accountId`, `targetAccountId`, `categoryId`, `amount`, `type`, `dateTime`, `note`, `isDeleted`, `deletedAt`, `accountNameSnapshot`, `targetAccountNameSnapshot`) " +
                    "VALUES (1, 1, NULL, 1, 123.45, 'EXPENSE', 1735000000000, 'Тест миграции', 0, NULL, NULL, NULL)",
            )
            sqliteDb.version = 11
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB_NAME)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(connection: SQLiteConnection) {
                    super.onOpen(connection)
                    connection.execSQL("PRAGMA foreign_keys = ON;")
                }
            })
            .build()
        migratedDb = db

        val accounts = db.accountDao().getAllAccounts().first()
        assertEquals(1, accounts.size)
        assertEquals(500025L, accounts.first().balance)
        assertNull(accounts.first().iconRes)

        val categories = db.categoryDao().getAllCategories().first()
        assertEquals(1, categories.size)
        assertEquals(100050L, categories.first().budgetLimit)
        assertFalse(categories.first().isHidden)

        val transactions = db.transactionDao().getRecentTransaction(limit = 10).first()
        assertEquals(1, transactions.size)
        assertEquals(12345L, transactions.first().amount)
        assertNull(transactions.first().categoryNameSnapshot)
        assertNull(transactions.first().categoryIconResSnapshot)

        val fkCursor = db.openHelper.writableDatabase.query("PRAGMA foreign_keys;")
        fkCursor.use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }

        val indexCursor = db.openHelper.writableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_transactions_isDeleted_dateTime'",
        )
        indexCursor.use { cursor ->
            assertEquals(1, cursor.count)
        }
    }

    private companion object {
        const val TEST_DB_NAME = "migration_test_v11_to_latest.db"
    }
}
