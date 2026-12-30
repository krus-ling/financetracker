package com.example.financetracker.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Проверяет непрерывность цепочки миграций [AppDatabase] и наличие экспортированной JSON-схемы Room.
 *
 * Аннотация `@Database` имеет `BINARY`-retention и недоступна через reflection в рантайме,
 * поэтому актуальная версия проверяется по последнему файлу `schemas/<db>/<version>.json`.
 */
class AppDatabaseSchemaTest {

    @Test
    fun appDatabase_hasExportedSchemaAndContiguousMigrations() {
        val schemaDir = File("schemas/${AppDatabase::class.java.name}")
        assertTrue(
            "Директория схем Room не найдена (проверьте exportSchema = true): ${schemaDir.absolutePath}",
            schemaDir.isDirectory,
        )

        val latestVersion = schemaDir.listFiles()
            ?.mapNotNull { file ->
                file.name.takeIf { it.endsWith(".json") }?.removeSuffix(".json")?.toIntOrNull()
            }
            ?.maxOrNull()
        assertNotNull("Не найдено ни одного JSON-файла схемы в ${schemaDir.absolutePath}", latestVersion)

        val maxMigrationEnd = AppDatabase.ALL_MIGRATIONS.maxOf { it.endVersion }
        assertEquals(
            "Последняя миграция должна вести к актуальной экспортированной версии схемы",
            maxMigrationEnd,
            latestVersion,
        )

        val transitions = AppDatabase.ALL_MIGRATIONS.associateBy { it.startVersion }
        var version = MIN_SUPPORTED_VERSION
        while (version < latestVersion!!) {
            val migration = transitions[version]
            assertNotNull("Отсутствует миграция с версии $version", migration)
            assertEquals(
                "Непрерывная цепочка миграций нарушена на версии $version",
                version + 1,
                migration!!.endVersion,
            )
            version++
        }
        assertEquals(latestVersion, version)
    }

    @Test
    fun appDatabase_latestSchemaContainsAllTables() {
        val schemaDir = File("schemas/${AppDatabase::class.java.name}")
        val latestFile = schemaDir.listFiles()
            ?.filter { it.name.endsWith(".json") }
            ?.maxByOrNull { it.name.removeSuffix(".json").toIntOrNull() ?: -1 }
        assertNotNull("Файл схемы Room не найден в ${schemaDir.absolutePath}", latestFile)

        val schemaContent = latestFile!!.readText(Charsets.UTF_8)
        listOf(
            "\"tableName\": \"accounts\"",
            "\"tableName\": \"categories\"",
            "\"tableName\": \"transactions\"",
            "\"tableName\": \"category_keywords\"",
            "\"tableName\": \"account_aliases\"",
            "\"name\": \"index_transactions_isDeleted_dateTime\"",
        ).forEach { expectedEntry ->
            assertTrue(
                "В схеме ${latestFile.name} не найдена запись $expectedEntry",
                schemaContent.contains(expectedEntry),
            )
        }
    }

    private companion object {
        const val MIN_SUPPORTED_VERSION = 7
    }
}
