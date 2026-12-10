package com.example.listadelacompra.domain.price

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ShoppingItem
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val DAY = LocalDate(2026, 12, 9)

private fun price(amount: Double, grams: Double? = null) = ItemPrice(amount, grams, DAY)

private fun assertEuros(expected: Double, actual: Double?) = assertEquals(expected, actual!!, 0.0001)

class ListPriceTest {

    @Test
    fun `no price gives no estimate`() {
        assertNull(estimatedPrice(emptyList()))
    }

    @Test
    fun `a single price is the estimate`() {
        assertEuros(5.45, estimatedPrice(listOf(price(5.45, 225.0)))?.packPrice)
    }

    @Test
    fun `when a size repeats only the prices of that size are averaged`() {
        // 225 g in Lidl and Mercadona, 250 g in Dia: the Dia price is left out.
        val estimate = estimatedPrice(listOf(price(5.45, 225.0), price(7.60, 225.0), price(7.80, 250.0)))!!

        assertEuros((5.45 + 7.60) / 2, estimate.packPrice)
        assertEuros((5.45 + 7.60) / 2 * 1000 / 225, estimate.pricePerKilogram)
    }

    @Test
    fun `when no size repeats every price is averaged`() {
        val estimate = estimatedPrice(listOf(price(5.45, 225.0), price(7.80, 250.0), price(9.0, 500.0)))!!

        assertEuros((5.45 + 7.80 + 9.0) / 3, estimate.packPrice)
    }

    @Test
    fun `sizes within 2 percent count as the same size`() {
        val estimate = estimatedPrice(listOf(price(5.0, 224.0), price(6.0, 226.0), price(10.0, 500.0)))!!

        assertEuros(5.5, estimate.packPrice)
    }

    @Test
    fun `the size that repeats most wins, and the smallest on a tie`() {
        val most = estimatedPrice(
            listOf(price(1.0, 100.0), price(3.0, 100.0), price(10.0, 500.0), price(12.0, 500.0), price(14.0, 500.0))
        )!!
        assertEuros(12.0, most.packPrice)

        val tie = estimatedPrice(listOf(price(1.0, 100.0), price(3.0, 100.0), price(10.0, 500.0), price(12.0, 500.0)))!!
        assertEuros(2.0, tie.packPrice)
    }

    @Test
    fun `prices without size are one more size`() {
        val repeated = estimatedPrice(listOf(price(1.0), price(3.0), price(10.0, 500.0)))!!
        assertEuros(2.0, repeated.packPrice)
        assertNull(repeated.pricePerKilogram)

        // A known size wins a tie against no size.
        val tie = estimatedPrice(listOf(price(1.0), price(3.0), price(10.0, 500.0), price(12.0, 500.0)))!!
        assertEuros(11.0, tie.packPrice)
    }

    @Test
    fun `units and packs multiply the pack price`() {
        val estimate = EstimatedPrice(packPrice = 2.5, pricePerKilogram = 10.0)

        assertEuros(7.5, costOf(estimate, 3, ItemUnit.UNITS))
        assertEuros(5.0, costOf(estimate, 2, ItemUnit.PACKS))
    }

    @Test
    fun `grams and kilograms use the price per kilogram, or one pack without size`() {
        val sized = EstimatedPrice(packPrice = 2.5, pricePerKilogram = 10.0)
        assertEuros(5.0, costOf(sized, 500, ItemUnit.GRAMS))
        assertEuros(20.0, costOf(sized, 2, ItemUnit.KILOGRAMS))

        val unsized = EstimatedPrice(packPrice = 2.5)
        assertEuros(2.5, costOf(unsized, 500, ItemUnit.GRAMS))
        assertEuros(2.5, costOf(unsized, 2, ItemUnit.KILOGRAMS))
    }

    @Test
    fun `the total counts pending items with price and leaves out the rest`() {
        val items = listOf(
            Item(id = 1, name = "Arándanos", supermarketPrices = mapOf(1L to price(5.45, 225.0), 2L to price(7.60, 225.0))),
            Item(id = 2, name = "Leche", supermarketPrices = mapOf(1L to price(1.0))),
            Item(id = 3, name = "Pan"),
            Item(id = 4, name = "Huevos", supermarketPrices = mapOf(1L to price(3.0)))
        )
        val list = listOf(
            ShoppingItem(id = 1, listId = 1, name = "Arándanos", quantity = 1),
            ShoppingItem(id = 2, listId = 1, name = "Leche", quantity = 6),
            ShoppingItem(id = 3, listId = 1, name = "Pan", quantity = 1),
            ShoppingItem(id = 4, listId = 1, name = "Huevos", quantity = 1, isChecked = true)
        )

        val total = pendingTotal(list, items)

        assertEuros(6.525 + 6.0, total.total)
        assertEquals(2, total.pricedCount)
        assertEquals(1, total.unpricedCount)
    }

    @Test
    fun `prices are shown cheapest pack first, then by supermarket name`() {
        val names = mapOf(1L to "Mercadona", 2L to "Dia", 3L to "Lidl")
        val prices = mapOf(1L to price(7.60, 225.0), 2L to price(7.80, 250.0), 3L to price(7.60, 225.0))

        assertEquals(listOf("Lidl", "Mercadona", "Dia"), orderedPrices(prices, names).map { it.supermarketName })
    }

    @Test
    fun `the filtered supermarkets come first and unknown supermarkets are left out`() {
        val names = mapOf(1L to "Mercadona", 2L to "Dia")
        val prices = mapOf(1L to price(1.0), 2L to price(3.0), 9L to price(0.5))

        val ordered = orderedPrices(prices, names, preferred = setOf(2L))

        assertEquals(listOf(2L, 1L), ordered.map { it.supermarketId })
    }
}
