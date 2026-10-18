package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.repository.NutritionRepository
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.nutrition.LinkItemNutritionUseCase
import com.example.listadelacompra.domain.usecase.nutrition.SearchNutritionProductsUseCase
import com.example.listadelacompra.domain.usecase.nutrition.UnlinkItemNutritionUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val MERCADONA = 1L
private const val CARREFOUR = 2L
private val MILK = NutritionProduct("8410297110986", "Leche semi", "Central Lechera Asturiana", NutritionFacts(energyKcal = 45.0))

/** Open Food Facts answering from memory; [failing] makes every call throw, as without network. */
private class FakeNutritionRepository(
    val searchResults: List<NutritionProduct> = emptyList(),
    val products: Map<String, NutritionProduct> = emptyMap(),
    val failing: Boolean = false
) : NutritionRepository {
    val queries = mutableListOf<String>()

    override suspend fun searchProducts(query: String): List<NutritionProduct> {
        if (failing) error("No network")
        queries += query
        return searchResults
    }

    override suspend fun getProduct(code: String): NutritionProduct? {
        if (failing) error("No network")
        return products[code]
    }
}

class SearchNutritionProductsUseCaseTest {

    @Test
    fun `products without any value are left out`() = runTest {
        val empty = NutritionProduct("1", "Sin datos")
        val repository = FakeNutritionRepository(searchResults = listOf(empty, MILK))

        assertEquals(listOf(MILK), SearchNutritionProductsUseCase(repository)("  leche "))
        assertEquals(listOf("leche"), repository.queries)
    }

    @Test
    fun `a blank query doesn't search`() = runTest {
        val repository = FakeNutritionRepository(searchResults = listOf(MILK))

        assertTrue(SearchNutritionProductsUseCase(repository)("   ").isEmpty())
        assertTrue(repository.queries.isEmpty())
    }
}

class LinkItemNutritionUseCaseTest {

    private val store = InMemoryItems()

    @Test
    fun `the values are read again from the product page`() = runTest {
        val milk = store.addItem("Leche")
        val fresh = MILK.copy(nutrition = NutritionFacts(energyKcal = 46.0, proteins = 3.1))

        LinkItemNutritionUseCase(store, FakeNutritionRepository(products = mapOf(MILK.code to fresh)))(milk, null, MILK)

        assertEquals(fresh, store.item(milk).nutrition)
    }

    @Test
    fun `without network the chosen search result is kept`() = runTest {
        val milk = store.addItem("Leche")

        LinkItemNutritionUseCase(store, FakeNutritionRepository(failing = true))(milk, null, MILK)

        assertEquals(MILK, store.item(milk).nutrition)
    }

    @Test
    fun `a product page without values doesn't replace the search result`() = runTest {
        val milk = store.addItem("Leche")
        val bare = MILK.copy(nutrition = NutritionFacts())

        LinkItemNutritionUseCase(store, FakeNutritionRepository(products = mapOf(MILK.code to bare)))(milk, null, MILK)

        assertEquals(MILK, store.item(milk).nutrition)
    }

    @Test
    fun `each supermarket of the item keeps its own product`() = runTest {
        val milk = store.addItem("Leche", supermarketIds = setOf(MERCADONA, CARREFOUR))
        val hacendado = NutritionProduct("42767480", "Leche semidesnatada", "Hacendado", NutritionFacts(energyKcal = 46.0))
        val link = LinkItemNutritionUseCase(store, FakeNutritionRepository())

        link(milk, MERCADONA, hacendado)
        link(milk, CARREFOUR, MILK)

        assertEquals(mapOf(MERCADONA to hacendado, CARREFOUR to MILK), store.item(milk).supermarketNutrition)
        assertNull(store.item(milk).nutrition)
    }

    @Test
    fun `a supermarket where the item isn't sold gets no product`() = runTest {
        val milk = store.addItem("Leche", supermarketIds = setOf(MERCADONA))

        LinkItemNutritionUseCase(store, FakeNutritionRepository())(milk, CARREFOUR, MILK)

        assertTrue(store.item(milk).supermarketNutrition.isEmpty())
    }

    @Test
    fun `unlinking in a supermarket leaves the others`() = runTest {
        val milk = store.addItem("Leche", supermarketIds = setOf(MERCADONA, CARREFOUR))
        store.setItemNutrition(milk, MERCADONA, MILK)
        store.setItemNutrition(milk, CARREFOUR, MILK)

        UnlinkItemNutritionUseCase(store)(milk, MERCADONA)

        assertEquals(mapOf(CARREFOUR to MILK), store.item(milk).supermarketNutrition)
    }

    @Test
    fun `unlinking forgets the product`() = runTest {
        val milk = store.addItem("Leche")
        store.setItemNutrition(milk, null, MILK)

        UnlinkItemNutritionUseCase(store)(milk, null)

        assertNull(store.item(milk).nutrition)
    }
}
