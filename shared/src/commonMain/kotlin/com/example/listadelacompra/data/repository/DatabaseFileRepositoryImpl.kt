package com.example.listadelacompra.data.repository

import androidx.room.Transactor
import androidx.room.execSQL
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.example.listadelacompra.data.local.AppDatabase
import com.example.listadelacompra.data.local.deleteFile
import com.example.listadelacompra.data.local.temporaryFilePath
import com.example.listadelacompra.domain.repository.DatabaseFileRepository

/** SQLite file export (`VACUUM INTO`) and import (`ATTACH` and copy) over the open [AppDatabase]. */
class DatabaseFileRepositoryImpl(
    private val database: AppDatabase
) : DatabaseFileRepository {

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

    internal companion object {
        private const val IMPORTED = "imported"

        /** Every table with user data, each after the ones it points to (checked by `DatabaseFileTablesTest`). */
        internal val TABLES = listOf(
            "shopping_lists",
            "categories",
            "products",
            "list_items",
            "supermarkets",
            "supermarket_items",
            "purchases",
            "recipes",
            "recipe_ingredients",
            "recipe_lists",
            "meal_plan",
            "meal_plan_recurring",
            "meal_plan_recurring_skips"
        )
    }
}
