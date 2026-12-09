package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.StoreLink
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.usecase.fakes.DirectTransactionRunner
import com.example.listadelacompra.domain.usecase.fakes.FakeClock
import com.example.listadelacompra.domain.usecase.fakes.FakeStoreCatalog
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.price.SetItemPriceUseCase
import com.example.listadelacompra.domain.usecase.store.LinkStoreProductUseCase
import com.example.listadelacompra.domain.usecase.store.RefreshStoreProductsUseCase
import com.example.listadelacompra.domain.usecase.store.UnlinkStoreProductUseCase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StoreUseCasesTest {

    private val items = InMemoryItems()
    private val catalog = FakeStoreCatalog()
    private val link = LinkStoreProductUseCase(items, DirectTransactionRunner)
    private val refresh = RefreshStoreProductsUseCase(items, catalog)

    private val monday = LocalDate(2026, 12, 7)
    private val tuesday = LocalDate(2026, 12, 8)

    private fun yogurt(price: Double = 1.05, day: LocalDate = monday, kcal: Double? = 39.0, barcode: String? = "8480000202215") = StoreProduct(
        id = "mercadona_20221",
        chain = "mercadona",
        name = "Yogur natural Hacendado",
        brand = "Hacendado",
        barcode = barcode,
        price = ItemPrice(price, 750.0, day),
        nutrition = NutritionFacts(energyKcal = kcal, proteins = 4.8)
    )

    @Test
    fun `linking takes the price and nutrition values, which then come from the product`() = runTest {
        val item = items.addItem("Yogur", supermarketIds = setOf(MERCADONA))

        link(item, MERCADONA, yogurt())

        val linked = items.item(item)
        assertEquals(ItemPrice(1.05, 750.0, monday), linked.supermarketPrices[MERCADONA])
        assertEquals(39.0, linked.supermarketNutrition[MERCADONA]?.nutrition?.energyKcal)
        assertEquals("8480000202215", linked.supermarketNutrition[MERCADONA]?.code)
        assertEquals(StoreLink("mercadona", "mercadona_20221", "Yogur natural Hacendado", true, true), linked.supermarketStoreLinks[MERCADONA])
    }

    @Test
    fun `nothing is linked in a supermarket where the item isn't sold`() = runTest {
        val item = items.addItem("Yogur", supermarketIds = setOf(MERCADONA))

        link(item, DIA, yogurt())

        assertTrue(items.item(item).supermarketStoreLinks.isEmpty())
    }

    @Test
    fun `refreshing brings the price and nutrition values up to the last copy`() = runTest {
        val item = items.addItem("Yogur", supermarketIds = setOf(MERCADONA))
        link(item, MERCADONA, yogurt())
        catalog.products = mapOf("mercadona" to listOf(yogurt(price = 1.10, day = tuesday, kcal = 41.0)))

        refresh(listOf(item))

        assertEquals(ItemPrice(1.10, 750.0, tuesday), items.item(item).supermarketPrices[MERCADONA])
        assertEquals(41.0, items.item(item).supermarketNutrition[MERCADONA]?.nutrition?.energyKcal)
    }

    @Test
    fun `a price typed by hand is never overwritten`() = runTest {
        val item = items.addItem("Yogur", supermarketIds = setOf(MERCADONA))
        link(item, MERCADONA, yogurt())
        // 2026-10-24 at noon UTC.
        SetItemPriceUseCase(items, FakeClock(1_792_843_200_000)).typed(item, MERCADONA, 0.99, null)
        catalog.products = mapOf("mercadona" to listOf(yogurt(price = 1.10, day = tuesday, kcal = 41.0)))

        refresh(listOf(item))

        assertEquals(ItemPrice(0.99, null, LocalDate(2026, 10, 24)), items.item(item).supermarketPrices[MERCADONA])
        assertFalse(items.item(item).supermarketStoreLinks.getValue(MERCADONA).priceFromStore)
        // The nutrition values still came from the product, so they do change.
        assertEquals(41.0, items.item(item).supermarketNutrition[MERCADONA]?.nutrition?.energyKcal)
    }

    @Test
    fun `a product chosen on Open Food Facts is never overwritten`() = runTest {
        val item = items.addItem("Yogur", supermarketIds = setOf(MERCADONA))
        link(item, MERCADONA, yogurt())
        val chosen = NutritionProduct("8480000202215", "Yogur", nutrition = NutritionFacts(energyKcal = 38.0, fiber = 0.1))
        items.setItemNutrition(item, MERCADONA, chosen)
        catalog.products = mapOf("mercadona" to listOf(yogurt(kcal = 41.0)))

        refresh(listOf(item))

        assertEquals(chosen, items.item(item).supermarketNutrition[MERCADONA])
    }

    @Test
    fun `the fibre the item had for the same product is kept, since EasyCompra never gives it`() = runTest {
        val item = items.addItem("Yogur", supermarketIds = setOf(MERCADONA))
        items.setItemNutrition(item, MERCADONA, NutritionProduct("8480000202215", "Yogur", nutrition = NutritionFacts(fiber = 0.2)))

        link(item, MERCADONA, yogurt())

        assertEquals(0.2, items.item(item).supermarketNutrition[MERCADONA]?.nutrition?.fiber)
    }

    @Test
    fun `without connection, or once the product is gone, what was saved stays`() = runTest {
        val item = items.addItem("Yogur", supermarketIds = setOf(MERCADONA))
        link(item, MERCADONA, yogurt())

        catalog.failing = true
        refresh(listOf(item))
        assertEquals(1.05, items.item(item).supermarketPrices[MERCADONA]?.amount)

        catalog.failing = false
        catalog.products = mapOf("mercadona" to emptyList())
        refresh(listOf(item))
        assertEquals(1.05, items.item(item).supermarketPrices[MERCADONA]?.amount)
    }

    @Test
    fun `only the items asked for and linked ones read the catalog`() = runTest {
        val linked = items.addItem("Yogur", supermarketIds = setOf(MERCADONA))
        val other = items.addItem("Pan", supermarketIds = setOf(MERCADONA))
        link(linked, MERCADONA, yogurt())
        catalog.products = mapOf("mercadona" to listOf(yogurt(price = 1.10)))

        refresh(listOf(other))

        assertEquals(0, catalog.reads)
        assertEquals(1.05, items.item(linked).supermarketPrices[MERCADONA]?.amount)
    }

    @Test
    fun `unlinking keeps the price and product, which stop being refreshed`() = runTest {
        val item = items.addItem("Yogur", supermarketIds = setOf(MERCADONA))
        link(item, MERCADONA, yogurt())

        UnlinkStoreProductUseCase(items)(item, MERCADONA)
        catalog.products = mapOf("mercadona" to listOf(yogurt(price = 1.10)))
        refresh(listOf(item))

        assertTrue(items.item(item).supermarketStoreLinks.isEmpty())
        assertEquals(1.05, items.item(item).supermarketPrices[MERCADONA]?.amount)
    }

    @Test
    fun `a product without barcode isn't used to look up Open Prices`() = runTest {
        val item = items.addItem("Yogur", supermarketIds = setOf(DIA))
        items.setItemNutrition(item, null, NutritionProduct("8480017000000", "Yogur"))

        link(item, DIA, yogurt(barcode = null).copy(id = "dia_310847", chain = "dia"))

        assertEquals("dia_310847", items.item(item).supermarketNutrition[DIA]?.code)
        assertEquals("8480017000000", items.item(item).productCodeIn(DIA))
        assertNull(items.addItem("Pan", supermarketIds = setOf(DIA)).let { items.item(it).productCodeIn(DIA) })
    }

    private companion object {
        const val MERCADONA = 1L
        const val DIA = 2L
    }
}
