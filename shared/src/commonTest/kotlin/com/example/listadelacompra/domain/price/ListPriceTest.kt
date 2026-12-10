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
        assertEuros(5.45, estimatedPrice(listOf(price(5.45, 225.0))))
    }

    @Test
    fun `every price is averaged whatever its size`() {
        assertEuros((5.45 + 7.60 + 7.80) / 3, estimatedPrice(listOf(price(5.45, 225.0), price(7.60, 225.0), price(7.80, 250.0))))
        assertEuros((1.0 + 3.0 + 10.0) / 3, estimatedPrice(listOf(price(1.0), price(3.0), price(10.0, 500.0))))
    }

    @Test
    fun `the total is the sum of the mean price of each item`() {
        val items = listOf(
            Item(id = 1, name = "A", supermarketPrices = mapOf(1L to price(3.0))),
            Item(id = 2, name = "B", supermarketPrices = mapOf(1L to price(2.0), 2L to price(5.0))),
            Item(id = 3, name = "C", supermarketPrices = mapOf(1L to price(1.0), 2L to price(3.0), 3L to price(4.0)))
        )
        val shopping = items.map { ShoppingItem(id = it.id, listId = 1, name = it.name, quantity = 1) }

        assertEuros(3.0 + 7.0 / 2 + 8.0 / 3, pendingTotal(shopping, items).total)
    }

    @Test
    fun `the quantity and the unit do not change the total`() {
        val items = listOf(Item(id = 1, name = "A", supermarketPrices = mapOf(1L to price(2.0), 2L to price(4.0))))
        fun total(quantity: Int, unit: ItemUnit) =
            pendingTotal(listOf(ShoppingItem(id = 1, listId = 1, name = "A", quantity = quantity, unit = unit)), items).total

        assertEuros(3.0, total(1, ItemUnit.UNITS))
        assertEuros(3.0, total(5, ItemUnit.PACKS))
        assertEuros(3.0, total(500, ItemUnit.GRAMS))
        assertEuros(3.0, total(2, ItemUnit.KILOGRAMS))
    }
}
