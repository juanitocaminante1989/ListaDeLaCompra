package com.example.listadelacompra.presentation.lists

import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShoppingListEntryTest {

    private fun entry(pending: Int, checked: Int = 0) = ShoppingListEntry(
        shoppingList = ShoppingList(id = 1, name = "Lista", createdAt = 0),
        itemCount = pending + checked,
        checkedCount = checked,
        pendingItems = List(pending) { ShoppingItem(id = it.toLong(), listId = 1, name = "Item $it", quantity = 1) }
    )

    @Test
    fun `pending sheet opens with more pending items than the preview maximum`() {
        assertTrue(entry(pending = MAX_PENDING_PREVIEW + 1).canOpenPendingSheet)
        assertTrue(entry(pending = 12, checked = 3).canOpenPendingSheet)
    }

    @Test
    fun `pending sheet does not open when the summary already shows every pending item`() {
        assertFalse(entry(pending = 0, checked = 2).canOpenPendingSheet)
        assertFalse(entry(pending = 1).canOpenPendingSheet)
        assertFalse(entry(pending = MAX_PENDING_PREVIEW, checked = 3).canOpenPendingSheet)
    }

    @Test
    fun `preview keeps only the first pending items`() {
        assertEquals(MAX_PENDING_PREVIEW, entry(pending = 8).pendingPreview.size)
    }
}
