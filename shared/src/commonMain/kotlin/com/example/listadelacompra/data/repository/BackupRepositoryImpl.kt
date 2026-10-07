package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.backup.BackupData
import com.example.listadelacompra.data.local.dao.BackupDao
import com.example.listadelacompra.data.mapper.toBackup
import com.example.listadelacompra.data.mapper.toEntity
import com.example.listadelacompra.domain.repository.BackupRepository
import kotlinx.serialization.json.Json
import kotlin.time.Clock

class BackupRepositoryImpl(
    private val dao: BackupDao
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
        val data = json.decodeFromString(BackupData.serializer(), content)
        require(data.version <= BackupData.CURRENT_VERSION) { "Unsupported backup version ${data.version}" }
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
}
