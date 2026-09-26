package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ShoppingItemEntity
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Test

class ShoppingItemMapperTest {

    @Test
    fun `entity toDomain maps all fields`() {
        val entity = ShoppingItemEntity(
            id = 1,
            listId = 10,
            name = "Tomates",
            quantity = 5,
            unit = ItemUnit.KILOGRAMS,
            isChecked = true,
            categoryId = 7
        )

        val domain = entity.toDomain()

        assertEquals(1L, domain.id)
        assertEquals(10L, domain.listId)
        assertEquals("Tomates", domain.name)
        assertEquals(5, domain.quantity)
        assertEquals(ItemUnit.KILOGRAMS, domain.unit)
        assertEquals(true, domain.isChecked)
        assertEquals(7L, domain.categoryId)
    }

    @Test
    fun `domain toEntity maps all fields`() {
        val domain = ShoppingItem(id = 2, listId = 20, name = "Pan", quantity = 1, unit = ItemUnit.PACKS, isChecked = false, categoryId = 3)

        val entity = domain.toEntity()

        assertEquals(2L, entity.id)
        assertEquals(20L, entity.listId)
        assertEquals("Pan", entity.name)
        assertEquals(1, entity.quantity)
        assertEquals(ItemUnit.PACKS, entity.unit)
        assertEquals(false, entity.isChecked)
        assertEquals(3L, entity.categoryId)
    }
}
