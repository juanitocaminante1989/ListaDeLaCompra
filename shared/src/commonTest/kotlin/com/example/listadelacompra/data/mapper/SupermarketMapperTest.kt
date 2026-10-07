package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.SupermarketEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class SupermarketMapperTest {

    @Test
    fun `supermarket entity toDomain maps all fields and its items`() {
        val entity = SupermarketEntity(id = 4, name = "Mercado")

        val domain = entity.toDomain(setOf(1L, 2L))

        assertEquals(4L, domain.id)
        assertEquals("Mercado", domain.name)
        assertEquals(setOf(1L, 2L), domain.itemIds)
    }

    @Test
    fun `item entity toDomain keeps its supermarkets`() {
        val entity = ItemEntity(id = 2, name = "Pan", createdAt = 0L)

        val domain = entity.toDomain(listIds = emptySet(), supermarketIds = setOf(4L))

        assertEquals(setOf(4L), domain.supermarketIds)
    }
}
