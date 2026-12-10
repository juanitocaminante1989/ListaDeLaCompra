package com.example.listadelacompra.presentation.lists

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShoppingListsUiStateTest {

    private fun entry(id: Long, pending: Int, checked: Int = 0) = ShoppingListEntry(
        shoppingList = ShoppingList(id = id, name = "Lista $id", createdAt = 0),
        itemCount = pending + checked,
        checkedCount = checked
    )

    @Test
    fun `the first list with something to buy is featured and the rest follow in order`() {
        val done = entry(1, pending = 0, checked = 3)
        val weekly = entry(2, pending = 4, checked = 1)
        val party = entry(3, pending = 2)
        val state = ShoppingListsUiState(listOf(done, weekly, party))

        assertEquals(weekly, state.featured)
        assertEquals(listOf(done, party), state.others)
    }

    @Test
    fun `lists with everything bought go apart from those still to buy, keeping their order`() {
        val doneA = entry(1, pending = 0, checked = 2)
        val weekly = entry(2, pending = 3)
        val empty = entry(3, pending = 0)
        val doneB = entry(4, pending = 0, checked = 1)
        val party = entry(5, pending = 1)
        val state = ShoppingListsUiState(listOf(doneA, weekly, empty, doneB, party))

        assertEquals(weekly, state.featured)
        assertEquals(listOf(empty, party), state.inProgress)
        assertEquals(listOf(doneA, doneB), state.completed)
    }

    @Test
    fun `nothing is featured when every list is bought or empty`() {
        val state = ShoppingListsUiState(listOf(entry(1, pending = 0, checked = 2), entry(2, pending = 0)))

        assertNull(state.featured)
        assertEquals(2, state.others.size)
    }

    @Test
    fun `pending items are added up across lists, counting once an item in several lists`() {
        val lists = (1L..3L).map { ShoppingList(id = it, name = "Lista $it", createdAt = 0) }
        val items = listOf(
            ShoppingItem(id = 10, listId = 1, name = "Leche", quantity = 1),
            ShoppingItem(id = 11, listId = 1, name = "Pan", quantity = 1),
            ShoppingItem(id = 12, listId = 2, name = "Sal", quantity = 1, isChecked = true),
            ShoppingItem(id = 10, listId = 3, name = "Leche", quantity = 2),
            ShoppingItem(id = 13, listId = 3, name = "Huevos", quantity = 6)
        )
        val state = ShoppingListsUiState(shoppingListEntries(lists, items))

        assertEquals(3, state.pendingTotal)
        assertEquals(2, state.listsWithPending)
    }

    @Test
    fun `an item bought in one list counts as bought in every list it is in`() {
        val lists = listOf(ShoppingList(id = 1, name = "Lista 1", createdAt = 0), ShoppingList(id = 2, name = "Lista 2", createdAt = 0))
        val items = listOf(
            ShoppingItem(id = 10, listId = 1, name = "Carne picada", quantity = 1, isChecked = true),
            ShoppingItem(id = 10, listId = 2, name = "Carne picada", quantity = 1),
            ShoppingItem(id = 11, listId = 2, name = "Tomate", quantity = 2)
        )

        val (first, second) = shoppingListEntries(lists, items)

        assertEquals(1, first.checkedCount)
        assertEquals(2, second.itemCount)
        assertEquals(1, second.checkedCount)
        assertEquals(listOf(11L), second.pendingItems.map { it.id })
    }

    @Test
    fun `the pinned list is featured even with nothing to buy`() {
        val weekly = entry(1, pending = 4)
        val pinned = entry(2, pending = 0, checked = 2).copy(isPinned = true)
        val state = ShoppingListsUiState(listOf(weekly, pinned))

        assertEquals(pinned, state.featured)
        assertEquals(listOf(weekly), state.others)
    }

    @Test
    fun `only the pinned list is marked as pinned`() {
        val lists = listOf(ShoppingList(id = 1, name = "Lista 1", createdAt = 0), ShoppingList(id = 2, name = "Lista 2", createdAt = 0))

        val entries = shoppingListEntries(lists, emptyList(), pinnedListId = 2)

        assertEquals(listOf(false, true), entries.map { it.isPinned })
    }

    @Test
    fun `each list adds up the cost of its pending items only, leaving out those without price`() {
        val lists = listOf(ShoppingList(id = 1, name = "Lista 1", createdAt = 0))
        val items = listOf(
            ShoppingItem(id = 10, listId = 1, name = "Leche", quantity = 2),
            ShoppingItem(id = 11, listId = 1, name = "Pan", quantity = 1, isChecked = true),
            ShoppingItem(id = 12, listId = 1, name = "Sal", quantity = 1)
        )
        val date = LocalDate(2026, 1, 1)
        val catalog = listOf(
            Item(id = 10, name = "Leche", supermarketPrices = mapOf(1L to ItemPrice(amount = 1.5, date = date))),
            Item(id = 11, name = "Pan", supermarketPrices = mapOf(1L to ItemPrice(amount = 9.0, date = date))),
            Item(id = 12, name = "Sal")
        )

        val cost = shoppingListEntries(lists, items, catalog = catalog).single().pendingCost

        assertEquals(1.5, cost.total)
        assertEquals(1, cost.pricedCount)
        assertEquals(1, cost.unpricedCount)
    }
}
