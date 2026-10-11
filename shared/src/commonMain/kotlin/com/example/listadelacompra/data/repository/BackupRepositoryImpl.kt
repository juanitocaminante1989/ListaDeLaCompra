package com.example.listadelacompra.data.repository

import androidx.room.Transactor
import androidx.room.execSQL
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.example.listadelacompra.data.backup.BackupData
import com.example.listadelacompra.data.local.AppDatabase
import com.example.listadelacompra.data.local.dao.BackupDao
import com.example.listadelacompra.data.local.dao.BackupTables
import com.example.listadelacompra.data.local.deleteFile
import com.example.listadelacompra.data.local.temporaryFilePath
import com.example.listadelacompra.data.mapper.toBackup
import com.example.listadelacompra.data.mapper.toEntity
import com.example.listadelacompra.domain.repository.BackupRepository
import kotlinx.serialization.json.Json
import kotlin.time.Clock

class BackupRepositoryImpl(
    private val dao: BackupDao,
    private val database: AppDatabase
) : BackupRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    override suspend fun exportData(): String {
        val tables = dao.getAll()
        val data = BackupData(
            exportedAt = Clock.System.now().toEpochMilliseconds(),
            lists = tables.lists.map { it.toBackup() },
            categories = tables.categories.map { it.toBackup() },
            items = tables.items.map { it.toBackup() },
            listItems = tables.listItems.map { it.toBackup() },
            supermarkets = tables.supermarkets.map { it.toBackup() },
            supermarketItems = tables.supermarketItems.map { it.toBackup() },
            purchases = tables.purchases.map { it.toBackup() },
            recipes = tables.recipes.map { it.toBackup() },
            recipeIngredients = tables.recipeIngredients.map { it.toBackup() },
            mealPlan = tables.mealPlan.map { it.toBackup() },
            recurringMeals = tables.recurringMeals.map { it.toBackup() },
            recurringMealSkips = tables.recurringMealSkips.map { it.toBackup() }
        )
        return json.encodeToString(BackupData.serializer(), data)
    }

    override suspend fun importData(content: String) {
        dao.replaceAll(parse(content).toTables())
    }

    override suspend fun importDataIfEmpty(content: String): Boolean =
        dao.insertAllIfEmpty(parse(content).toTables())

    private fun BackupData.toTables() = BackupTables(
        lists = lists.map { it.toEntity() },
        categories = categories.map { it.toEntity() },
        // Older files have no creation date for items; they existed at least when the file was exported.
        items = items.map { it.toEntity(fallbackCreatedAt = exportedAt) },
        listItems = listItems.map { it.toEntity() },
        supermarkets = supermarkets.map { it.toEntity() },
        supermarketItems = supermarketItems.map { it.toEntity() },
        purchases = purchases.map { it.toEntity() },
        recipes = recipes.map { it.toEntity() },
        recipeIngredients = recipeIngredients.map { it.toEntity() },
        mealPlan = mealPlan.map { it.toEntity() },
        recurringMeals = recurringMeals.map { it.toEntity() },
        recurringMealSkips = recurringMealSkips.map { it.toEntity() }
    )

    private fun parse(content: String): BackupData {
        val data = json.decodeFromString(BackupData.serializer(), content)
        require(data.version <= BackupData.CURRENT_VERSION) { "Unsupported backup version ${data.version}" }
        return data
    }

    override suspend fun exportDatabase(fileName: String): String {
        val path = temporaryFilePath(fileName)
        // VACUUM INTO needs a new file, and writes a consistent copy that includes what is still in the WAL.
        deleteFile(path)
        database.useWriterConnection { connection ->
            connection.usePrepared("VACUUM INTO ?") { statement ->
                statement.bindText(1, path)
                statement.step()
            }
        }
        return path
    }

    override suspend fun importDatabase(path: String) {
        try {
            database.useWriterConnection { connection ->
                // ATTACH can't run inside a transaction, so it wraps it.
                connection.usePrepared("ATTACH DATABASE ? AS $IMPORTED") { statement ->
                    statement.bindText(1, path)
                    statement.step()
                }
                try {
                    val version = connection.userVersion("main")
                    val importedVersion = connection.userVersion(IMPORTED)
                    require(importedVersion == version) { "Database version $importedVersion, expected $version" }
                    connection.immediateTransaction {
                        // Children first when deleting, parents first when inserting, as in BackupDao.replaceAll.
                        TABLES.asReversed().forEach { execSQL("DELETE FROM main.`$it`") }
                        TABLES.forEach { table ->
                            // By name, so a column order changed in another tool doesn't matter.
                            val columns = usePrepared("PRAGMA main.table_info(`$table`)") { statement ->
                                buildList { while (statement.step()) add("`${statement.getText(1)}`") }
                            }.joinToString()
                            execSQL("INSERT INTO main.`$table` ($columns) SELECT $columns FROM $IMPORTED.`$table`")
                        }
                    }
                } finally {
                    connection.execSQL("DETACH DATABASE $IMPORTED")
                }
            }
        } finally {
            deleteFile(path)
        }
        // The rows were written with plain SQL, so the open screens are told to reload them.
        database.invalidationTracker.refreshAsync()
    }

    private suspend fun Transactor.userVersion(schema: String): Int =
        usePrepared("PRAGMA $schema.user_version") { statement ->
            statement.step()
            statement.getInt(0)
        }

    private companion object {
        const val IMPORTED = "imported"

        /** Every table with user data, each after the ones it points to. */
        val TABLES = listOf(
            "shopping_lists",
            "categories",
            "items",
            "list_items",
            "supermarkets",
            "supermarket_items",
            "purchases",
            "recipes",
            "recipe_ingredients",
            "meal_plan",
            "meal_plan_recurring",
            "meal_plan_recurring_skips"
        )
    }
}
