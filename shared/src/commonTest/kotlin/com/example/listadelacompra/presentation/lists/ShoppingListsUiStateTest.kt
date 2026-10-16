package com.example.listadelacompra.presentation.lists

import com.example.listadelacompra.domain.model.ShoppingList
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
    fun `nothing is featured when every list is bought or empty`() {
        val state = ShoppingListsUiState(listOf(entry(1, pending = 0, checked = 2), entry(2, pending = 0)))

        assertNull(state.featured)
        assertEquals(2, state.others.size)
    }

    @Test
    fun `pending items are added up across lists`() {
        val state = ShoppingListsUiState(listOf(entry(1, pending = 3), entry(2, pending = 0, checked = 1), entry(3, pending = 5)))

        assertEquals(8, state.pendingTotal)
        assertEquals(2, state.listsWithPending)
    }
}
