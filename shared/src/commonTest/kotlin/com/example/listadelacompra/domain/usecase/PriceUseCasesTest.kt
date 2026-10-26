package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.model.StorePrice
import com.example.listadelacompra.domain.repository.PriceRepository
import com.example.listadelacompra.domain.usecase.fakes.FakeClock
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.price.SearchPriceProductsUseCase
import com.example.listadelacompra.domain.usecase.price.SearchSupermarketPricesUseCase
import com.example.listadelacompra.domain.usecase.price.SetItemPriceUseCase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PriceUseCasesTest {

    private val items = InMemoryItems()

    private fun price(store: String, day: Int) = StorePrice(ItemPrice(1.0, null, LocalDate(2026, 1, day)), store)

    @Test
    fun `prices of the supermarket's shops come apart from the rest, the latest first`() = runTest {
        val prices = object : PriceRepository {
            override suspend fun getPrices(code: String) =
                listOf(price("Lidl", 3), price("Dia & go", 1), price("Mercadona", 5), price("DIA", 4))
            override suspend fun searchProducts(query: String) = emptyList<PriceProduct>()
        }

        val result = SearchSupermarketPricesUseCase(prices)("8480000000000", "Día")

        assertEquals(listOf(price("DIA", 4), price("Dia & go", 1)), result.inSupermarket)
        assertEquals(listOf(price("Mercadona", 5), price("Lidl", 3)), result.elsewhere)
    }

    @Test
    fun `a typed price is dated today and kept only where the item is sold`() = runTest {
        val mince = items.addItem("Carne picada", supermarketIds = setOf(1))
        // 2026-10-24 at noon UTC.
        val setPrice = SetItemPriceUseCase(items, FakeClock(1_792_843_200_000))

        setPrice.typed(mince, 1, 3.49, 500.0)
        setPrice.typed(mince, 2, 3.29, 500.0)

        assertEquals(mapOf(1L to ItemPrice(3.49, 500.0, LocalDate(2026, 10, 24))), items.item(mince).supermarketPrices)
    }

    @Test
    fun `a price that isn't above zero is ignored, and so is a size that isn't`() = runTest {
        val mince = items.addItem("Carne picada", supermarketIds = setOf(1))
        val setPrice = SetItemPriceUseCase(items, FakeClock())

        setPrice.typed(mince, 1, 0.0, 500.0)
        assertTrue(items.item(mince).supermarketPrices.isEmpty())

        setPrice.typed(mince, 1, 2.0, 0.0)
        assertNull(items.item(mince).supermarketPrices.getValue(1).grams)

        setPrice(mince, 1, null)
        assertTrue(items.item(mince).supermarketPrices.isEmpty())
    }

    @Test
    fun `products are searched by the name trimmed, and a blank one searches nothing`() = runTest {
        val queries = mutableListOf<String>()
        val prices = object : PriceRepository {
            override suspend fun getPrices(code: String) = emptyList<StorePrice>()
            override suspend fun searchProducts(query: String): List<PriceProduct> {
                queries += query
                return listOf(PriceProduct("1", query))
            }
        }
        val search = SearchPriceProductsUseCase(prices)

        assertEquals(listOf(PriceProduct("1", "carne picada")), search("  carne picada "))
        assertEquals(emptyList(), search("   "))
        assertEquals(listOf("carne picada"), queries)
    }
}
