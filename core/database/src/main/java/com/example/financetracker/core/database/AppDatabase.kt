package com.example.financetracker.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.example.financetracker.core.database.converters.DatabaseConverters
import com.example.financetracker.core.database.dao.AccountDao
import com.example.financetracker.core.database.dao.CategoryDao
import com.example.financetracker.core.database.dao.KeywordDao
import com.example.financetracker.core.database.dao.TransactionDao
import com.example.financetracker.core.database.entity.AccountAliasEntity
import com.example.financetracker.core.database.entity.AccountEntity
import com.example.financetracker.core.database.entity.CategoryEntity
import com.example.financetracker.core.database.entity.CategoryKeywordEntity
import com.example.financetracker.core.database.entity.TransactionEntity

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        CategoryKeywordEntity::class,
        AccountAliasEntity::class,
    ],
    version = 16,
    exportSchema = true
)
@TypeConverters(DatabaseConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun keywordDao(): KeywordDao

    companion object {
        private const val DATABASE_NAME = "finance_tracker.db"

        /**
         * Миграция с версии 7 на версию 8:
         * Добавляет колонку `type` в таблицу счетов `accounts` со значением по умолчанию 'CARD'.
         * Все существующие счета и операции сохраняются.
         */
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE accounts ADD COLUMN type TEXT NOT NULL DEFAULT 'CARD';")
            }
        }

        /**
         * Миграция с версии 8 на версию 9:
         * Создаёт таблицы самообучения `category_keywords` и `account_aliases`
         * с каскадным удалением и индексами для быстрого поиска.
         */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                 CREATE TABLE IF NOT EXISTS `category_keywords` (
                     `keywordStem` TEXT NOT NULL,
                     `categoryId` INTEGER NOT NULL,
                     `usageCount` INTEGER NOT NULL,
                     `lastUsedAt` INTEGER NOT NULL,
                     PRIMARY KEY(`keywordStem`, `categoryId`),
                     FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                 );
                 """.trimIndent()
                )
                connection.execSQL("CREATE INDEX IF NOT EXISTS `index_category_keywords_categoryId` ON `category_keywords` (`categoryId`);")
                connection.execSQL("CREATE INDEX IF NOT EXISTS `index_category_keywords_keywordStem` ON `category_keywords` (`keywordStem`);")

                connection.execSQL(
                    """
                 CREATE TABLE IF NOT EXISTS `account_aliases` (
                     `aliasStem` TEXT NOT NULL,
                     `accountId` INTEGER NOT NULL,
                     `usageCount` INTEGER NOT NULL,
                     `lastUsedAt` INTEGER NOT NULL,
                     PRIMARY KEY(`aliasStem`, `accountId`),
                     FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                 );
                 """.trimIndent()
                )
                connection.execSQL("CREATE INDEX IF NOT EXISTS `index_account_aliases_accountId` ON `account_aliases` (`accountId`);")
                connection.execSQL("CREATE INDEX IF NOT EXISTS `index_account_aliases_aliasStem` ON `account_aliases` (`aliasStem`);")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE transactions ADD COLUMN deletedAt INTEGER DEFAULT NULL;"
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE transactions ADD COLUMN accountNameSnapshot TEXT DEFAULT NULL;"
                )
                connection.execSQL(
                    "ALTER TABLE transactions ADD COLUMN targetAccountNameSnapshot TEXT DEFAULT NULL;"
                )
            }
        }

        /**
         * Миграция с версии 11 на 12:
         * Переводит денежные колонки (accounts.balance, categories.budgetLimit, transactions.amount)
         * из REAL (рубли в Double) в Integer (копейки в Long) через пересоздание таблиц SQLite.
         */
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(connection: SQLiteConnection) {
                // 1. accounts: balance REAL -> INTEGER
                connection.execSQL(
                    """
                    CREATE TABLE `accounts_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `balance` INTEGER NOT NULL,
                        `currency` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `colorHex` TEXT NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        `deletedAt` INTEGER
                    )
                    """.trimIndent()
                )
                connection.execSQL(
                    """
                    INSERT INTO `accounts_new` (
                        `id`, `name`, `balance`, `currency`, `type`, `colorHex`, `isDefault`, `isDeleted`, `deletedAt`
                    )
                    SELECT
                        `id`, `name`, CAST(ROUND(`balance` * 100.0) AS INTEGER), `currency`, `type`, `colorHex`, `isDefault`, `isDeleted`, `deletedAt`
                    FROM `accounts`
                    """.trimIndent()
                )
                connection.execSQL("DROP TABLE `accounts`")
                connection.execSQL("ALTER TABLE `accounts_new` RENAME TO `accounts`")

                // 2. categories: budgetLimit REAL -> INTEGER (NULL сохраняется)
                connection.execSQL(
                    """
                    CREATE TABLE `categories_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `iconRes` TEXT NOT NULL,
                        `budgetLimit` INTEGER,
                        `isSystem` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                connection.execSQL(
                    """
                    INSERT INTO `categories_new` (
                        `id`, `name`, `type`, `iconRes`, `budgetLimit`, `isSystem`
                    )
                    SELECT
                        `id`, `name`, `type`, `iconRes`,
                        CASE WHEN `budgetLimit` IS NULL THEN NULL ELSE CAST(ROUND(`budgetLimit` * 100.0) AS INTEGER) END,
                        `isSystem`
                    FROM `categories`
                    """.trimIndent()
                )
                connection.execSQL("DROP TABLE `categories`")
                connection.execSQL("ALTER TABLE `categories_new` RENAME TO `categories`")

                // 3. transactions: amount REAL -> INTEGER + сохранение всех FK и индексов
                connection.execSQL(
                    """
                    CREATE TABLE `transactions_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `accountId` INTEGER,
                        `targetAccountId` INTEGER,
                        `categoryId` INTEGER,
                        `amount` INTEGER NOT NULL,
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
                    """.trimIndent()
                )
                connection.execSQL(
                    """
                    INSERT INTO `transactions_new` (
                        `id`, `accountId`, `targetAccountId`, `categoryId`, `amount`, `type`, `dateTime`, `note`, `isDeleted`, `deletedAt`, `accountNameSnapshot`, `targetAccountNameSnapshot`
                    )
                    SELECT
                        `id`, `accountId`, `targetAccountId`, `categoryId`,
                        CAST(ROUND(`amount` * 100.0) AS INTEGER),
                        `type`, `dateTime`, `note`, `isDeleted`, `deletedAt`, `accountNameSnapshot`, `targetAccountNameSnapshot`
                    FROM `transactions`
                    """.trimIndent()
                )
                connection.execSQL("DROP TABLE `transactions`")
                connection.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
                connection.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
                connection.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)")
                connection.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_targetAccountId` ON `transactions` (`targetAccountId`)")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE accounts ADD COLUMN iconRes TEXT DEFAULT NULL;"
                )
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE transactions ADD COLUMN categoryNameSnapshot TEXT DEFAULT NULL;"
                )
                connection.execSQL(
                    "ALTER TABLE transactions ADD COLUMN categoryIconResSnapshot TEXT DEFAULT NULL;"
                )
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE categories ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0;"
                )
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_transactions_isDeleted_dateTime` ON `transactions` (`isDeleted`, `dateTime`)"
                )
            }
        }

        internal val ALL_MIGRATIONS = arrayOf(
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
        )

        fun buildDatabase(context: Context): AppDatabase {

            val callback = object : Callback() {

                override fun onOpen(connection: SQLiteConnection) {
                    super.onOpen(connection)
                    // Включаем поддержку внешних ключей в SQLite, чтобы работал каскадный onDelete (CASCADE)
                    connection.execSQL("PRAGMA foreign_keys = ON;")
                }
            }

            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(*ALL_MIGRATIONS)
                .addCallback(callback)
                .build()
        }
    }
}
