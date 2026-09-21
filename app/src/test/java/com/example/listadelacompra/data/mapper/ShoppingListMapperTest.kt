package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.domain.model.ShoppingList
import org.junit.Assert.assertEquals
import org.junit.Test

class ShoppingListMapperTest {

    @Test
    fun `entity toDomain maps all fields`() {
        val entity = ShoppingListEntity(id = 1, name = "Supermercado", createdAt = 1000L)

        val domain = entity.toDomain()

        assertEquals(1L, domain.id)
        assertEquals("Supermercado", domain.name)
        assertEquals(1000L, domain.createdAt)
    }

    @Test
    fun `domain toEntity maps all fields`() {
        val domain = ShoppingList(id = 2, name = "Farmacia", createdAt = 2000L)

        val entity = domain.toEntity()

        assertEquals(2L, entity.id)
        assertEquals("Farmacia", entity.name)
        assertEquals(2000L, entity.createdAt)
    }
}
