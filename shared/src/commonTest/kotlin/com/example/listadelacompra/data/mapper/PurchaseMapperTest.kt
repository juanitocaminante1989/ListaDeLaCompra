package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.domain.model.Purchase
import kotlin.test.Test
import kotlin.test.assertEquals

class PurchaseMapperTest {

    @Test
    fun `toDomain keeps every field, including a deleted list`() {
        val entity = PurchaseEntity(id = 3, itemId = 9, listId = null, purchasedAt = 1_000L)

        assertEquals(Purchase(id = 3, itemId = 9, listId = null, purchasedAt = 1_000L), entity.toDomain())
    }
}
