package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.backup.BackupData
import com.example.listadelacompra.data.backup.BackupItem
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.domain.model.ItemUnit
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackupMapperTest {

    @Test
    fun `entities survive a round trip through the backup`() {
        val item = ItemEntity(id = 4, name = "Leche", unit = ItemUnit.KILOGRAMS, categoryId = 2, createdAt = 3_000L)
        val listItem = ListItemEntity(listId = 1, itemId = 4, quantity = 3, isChecked = true)
        val purchase = PurchaseEntity(id = 7, itemId = 4, listId = null, purchasedAt = 1_000L)

        assertEquals(item, item.toBackup().toEntity(fallbackCreatedAt = 9_000L))
        assertEquals(listItem, listItem.toBackup().toEntity())
        assertEquals(purchase, purchase.toBackup().toEntity())
    }

    @Test
    fun `an unknown unit is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            BackupItem(id = 1, name = "Pan", unit = "BARRELS").toEntity(fallbackCreatedAt = 0L)
        }
    }

    @Test
    fun `an item without creation date gets the fallback one`() {
        val entity = BackupItem(id = 1, name = "Pan", unit = "UNITS").toEntity(fallbackCreatedAt = 5_000L)

        assertEquals(5_000L, entity.createdAt)
    }

    @Test
    fun `missing tables are read as empty`() {
        val data = Json.decodeFromString(BackupData.serializer(), """{"version":1,"exportedAt":5}""")

        assertEquals(BackupData(exportedAt = 5), data)
    }
}
