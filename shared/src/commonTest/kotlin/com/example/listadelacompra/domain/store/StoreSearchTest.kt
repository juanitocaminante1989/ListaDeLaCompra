package com.example.listadelacompra.domain.store

import com.example.listadelacompra.domain.model.StoreChain
import com.example.listadelacompra.domain.model.StoreProduct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StoreSearchTest {

    private val chains = listOf(StoreChain("dia", "Dia"), StoreChain("mercadona", "Mercadona"), StoreChain("lidl", "Lidl"))

    private fun product(id: String, name: String, barcode: String? = null, brand: String? = null) =
        StoreProduct(id = id, chain = "mercadona", name = name, brand = brand, barcode = barcode)

    @Test
    fun `a supermarket is the chain called like it`() {
        assertEquals("dia", chainOf("Día", chains)?.key)
        assertEquals("mercadona", chainOf("Mercadona Online", chains)?.key)
        assertNull(chainOf("Media Markt", chains))
        assertNull(chainOf("Eroski", chains))
    }

    @Test
    fun `products have every word of the query, ignoring accents, those starting like it first`() {
        val products = listOf(
            product("1", "Postre de yogur natural con fresa"),
            product("2", "Yogur natural Hacendado pack 6"),
            product("3", "Leche entera"),
            product("4", "Yogures naturales")
        )

        val found = searchStoreProducts(products, "yógur natural", barcode = null)

        assertEquals(listOf("4", "2", "1"), found.map { it.id })
    }

    @Test
    fun `the product with the item's barcode comes first, even with another name`() {
        val products = listOf(product("1", "Yogur natural"), product("2", "Natural 0%", barcode = "8480000202215"))

        assertEquals(listOf("2", "1"), searchStoreProducts(products, "yogur", barcode = "8480000202215").map { it.id })
        assertEquals(listOf("2"), searchStoreProducts(products, " ", barcode = "8480000202215").map { it.id })
    }

    @Test
    fun `the brand counts as part of the name`() {
        val products = listOf(product("1", "Leche semidesnatada", brand = "Central Lechera Asturiana"), product("2", "Leche entera"))

        assertEquals(listOf("1"), searchStoreProducts(products, "leche asturiana", barcode = null).map { it.id })
    }
}
