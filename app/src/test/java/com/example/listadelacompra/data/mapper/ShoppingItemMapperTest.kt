package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ShoppingItemRow
import com.example.listadelacompra.domain.model.ItemUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class ShoppingItemMapperTest {

    @Test
    fun `row toDomain maps all fields`() {
        val row = ShoppingItemRow(
            id = 1,
            listId = 10,
            name = "Tomates",
            quantity = 5,
            unit = ItemUnit.KILOGRAMS,
            isChecked = true,
            categoryId = 7
        )

        val domain = row.toDomain()

        assertEquals(1L, domain.id)
        assertEquals(10L, domain.listId)
        assertEquals("Tomates", domain.name)
        assertEquals(5, domain.quantity)
        assertEquals(ItemUnit.KILOGRAMS, domain.unit)
        assertEquals(true, domain.isChecked)
        assertEquals(7L, domain.categoryId)
    }

    @Test
    fun `item entity toDomain maps all fields and its lists`() {
        val entity = ItemEntity(id = 2, name = "Pan", unit = ItemUnit.PACKS, categoryId = 3)

        val domain = entity.toDomain(setOf(20L, 21L))

        assertEquals(2L, domain.id)
        assertEquals("Pan", domain.name)
        assertEquals(ItemUnit.PACKS, domain.unit)
        assertEquals(3L, domain.categoryId)
        assertEquals(setOf(20L, 21L), domain.listIds)
    }
}
