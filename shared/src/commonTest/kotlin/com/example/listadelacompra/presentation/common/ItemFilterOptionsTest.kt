package com.example.listadelacompra.presentation.common

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Supermarket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private data class Thing(val name: String, val categoryId: Long? = null, val supermarketIds: Set<Long> = emptySet())

class ItemFilterOptionsTest {

    private val fruit = Category(id = 1, name = "Fruta")
    private val dairy = Category(id = 2, name = "Lácteos")
    private val unused = Category(id = 3, name = "Limpieza")
    private val mercadona = Supermarket(id = 10, name = "Mercadona")
    private val lidl = Supermarket(id = 11, name = "Lidl")

    private val apple = Thing("Manzana", categoryId = 1, supermarketIds = setOf(10))
    private val milk = Thing("Leche", categoryId = 2, supermarketIds = setOf(10, 11))
    private val bread = Thing("Pan")
    // Points to a category and a supermarket that were deleted.
    private val orphan = Thing("Huevos", categoryId = 99, supermarketIds = setOf(98))

    private fun options(vararg things: Thing) = ItemFilterOptions(
        things.toList(),
        categories = listOf(fruit, dairy, unused),
        supermarkets = listOf(mercadona, lidl),
        categoryIdOf = { it.categoryId },
        supermarketIdsOf = { it.supermarketIds }
    )

    @Test
    fun `only the categories and supermarkets with items are offered, in the given order`() {
        val options = options(milk, apple)

        assertEquals(listOf(fruit, dairy), options.filterCategories)
        assertEquals(listOf(mercadona, lidl), options.filterSupermarkets)
        assertFalse(options.hasUncategorized)
        assertFalse(options.hasWithoutSupermarket)
    }

    @Test
    fun `a deleted category or supermarket counts as none`() {
        val options = options(orphan)

        assertNull(options.validCategoryId(orphan))
        assertTrue(options.filterCategories.isEmpty())
        assertTrue(options.hasUncategorized)
        assertTrue(options.hasWithoutSupermarket)
        assertTrue(options.matches(orphan, setOf(CategoryFilter.Uncategorized), setOf(SupermarketFilter.NoSupermarket)))
    }

    @Test
    fun `selected options without items are dropped`() {
        val options = options(apple)

        assertEquals(
            setOf<CategoryFilter>(CategoryFilter.Of(1)),
            options.availableCategories(setOf(CategoryFilter.Of(1), CategoryFilter.Of(2), CategoryFilter.Uncategorized))
        )
        assertEquals(
            setOf<SupermarketFilter>(SupermarketFilter.Of(10)),
            options.availableSupermarkets(setOf(SupermarketFilter.Of(10), SupermarketFilter.Of(11), SupermarketFilter.NoSupermarket))
        )
    }

    @Test
    fun `nothing selected lets every item pass`() {
        val options = options(apple, milk, bread)

        assertTrue(listOf(apple, milk, bread).all { options.matches(it, emptySet(), emptySet()) })
    }

    @Test
    fun `an item passes if its category is one of the selected`() {
        val options = options(apple, milk, bread)
        val selected = setOf(CategoryFilter.Of(1), CategoryFilter.Uncategorized)

        assertEquals(listOf(apple, bread), listOf(apple, milk, bread).filter { options.matches(it, selected, emptySet()) })
    }

    @Test
    fun `an item in several supermarkets passes if any of them is selected`() {
        val options = options(apple, milk, bread)

        assertEquals(listOf(milk), listOf(apple, milk, bread).filter { options.matches(it, emptySet(), setOf(SupermarketFilter.Of(11))) })
        assertEquals(listOf(bread), listOf(apple, milk, bread).filter { options.matches(it, emptySet(), setOf(SupermarketFilter.NoSupermarket)) })
    }

    @Test
    fun `category and supermarket selections must both match`() {
        val options = options(apple, milk, bread)

        assertEquals(
            listOf(milk),
            listOf(apple, milk, bread).filter { options.matches(it, setOf(CategoryFilter.Of(2)), setOf(SupermarketFilter.Of(10))) }
        )
    }
}
