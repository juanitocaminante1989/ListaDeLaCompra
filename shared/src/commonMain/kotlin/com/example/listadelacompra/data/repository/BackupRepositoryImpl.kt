package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.backup.BackupData
import com.example.listadelacompra.data.local.dao.BackupDao
import com.example.listadelacompra.data.local.dao.BackupTables
import com.example.listadelacompra.data.mapper.toBackup
import com.example.listadelacompra.data.mapper.toEntity
import com.example.listadelacompra.domain.repository.BackupRepository
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/** JSON backups over [BackupDao]: the file format is [BackupData], independent of the Room entities. */
class BackupRepositoryImpl(
    private val dao: BackupDao,
    private val clock: Clock
) : BackupRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    override suspend fun exportData(): String {
        val tables = dao.getAll()
        val data = BackupData(
            exportedAt = clock.now().toEpochMilliseconds(),
            lists = tables.lists.map { it.toBackup() },
            categories = tables.categories.map { it.toBackup() },
            items = tables.items.map { it.toBackup() },
            listItems = tables.listItems.map { it.toBackup() },
            supermarkets = tables.supermarkets.map { it.toBackup() },
            supermarketItems = tables.supermarketItems.map { it.toBackup() },
            purchases = tables.purchases.map { it.toBackup() },
            recipes = tables.recipes.map { it.toBackup() },
            recipeIngredients = tables.recipeIngredients.map { it.toBackup() },
            recipeLists = tables.recipeLists.map { it.toBackup() },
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
        recipeLists = recipeLists.map { it.toEntity() },
        mealPlan = mealPlan.map { it.toEntity() },
        recurringMeals = recurringMeals.map { it.toEntity() },
        recurringMealSkips = recurringMealSkips.map { it.toEntity() }
    )

    private fun parse(content: String): BackupData {
        val data = json.decodeFromString(BackupData.serializer(), content)
        require(data.version <= BackupData.CURRENT_VERSION) { "Unsupported backup version ${data.version}" }
        return data
    }
}
