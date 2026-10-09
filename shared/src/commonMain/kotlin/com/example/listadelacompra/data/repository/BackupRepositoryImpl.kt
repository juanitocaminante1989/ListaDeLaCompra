package com.example.listadelacompra.data.repository

import androidx.room.Transactor
import androidx.room.execSQL
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.example.listadelacompra.data.backup.BackupData
import com.example.listadelacompra.data.local.AppDatabase
import com.example.listadelacompra.data.local.dao.BackupDao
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
        val data = BackupData(
            exportedAt = Clock.System.now().toEpochMilliseconds(),
            lists = dao.getLists().map { it.toBackup() },
            categories = dao.getCategories().map { it.toBackup() },
            items = dao.getItems().map { it.toBackup() },
            listItems = dao.getListItems().map { it.toBackup() },
            supermarkets = dao.getSupermarkets().map { it.toBackup() },
            supermarketItems = dao.getSupermarketItems().map { it.toBackup() },
            purchases = dao.getPurchases().map { it.toBackup() }
        )
        return json.encodeToString(BackupData.serializer(), data)
    }

    override suspend fun importData(content: String) {
        val data = parse(content)
        dao.replaceAll(
            lists = data.lists.map { it.toEntity() },
            categories = data.categories.map { it.toEntity() },
            // Older files have no creation date for items; they existed at least when the file was exported.
            items = data.items.map { it.toEntity(fallbackCreatedAt = data.exportedAt) },
            listItems = data.listItems.map { it.toEntity() },
            supermarkets = data.supermarkets.map { it.toEntity() },
            supermarketItems = data.supermarketItems.map { it.toEntity() },
            purchases = data.purchases.map { it.toEntity() }
        )
    }

    override suspend fun importDataIfEmpty(content: String): Boolean {
        val data = parse(content)
        return dao.insertAllIfEmpty(
            lists = data.lists.map { it.toEntity() },
            categories = data.categories.map { it.toEntity() },
            items = data.items.map { it.toEntity(fallbackCreatedAt = data.exportedAt) },
            listItems = data.listItems.map { it.toEntity() },
            supermarkets = data.supermarkets.map { it.toEntity() },
            supermarketItems = data.supermarketItems.map { it.toEntity() },
            purchases = data.purchases.map { it.toEntity() }
        )
    }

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
            "purchases"
        )
    }
}
