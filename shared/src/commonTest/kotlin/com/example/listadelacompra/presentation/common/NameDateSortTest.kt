package com.example.listadelacompra.presentation.common

import com.example.listadelacompra.domain.model.ShoppingList
import kotlin.test.Test
import kotlin.test.assertEquals

class NameDateSortTest {

    private val lists = listOf(
        ShoppingList(id = 1, name = "semana", createdAt = 200),
        ShoppingList(id = 2, name = "Barbacoa", createdAt = 100),
        ShoppingList(id = 3, name = "Navidad", createdAt = 200)
    )

    private fun sorted(sort: NameDateSort) =
        lists.sortedWith(sort.comparator({ it.name }, { it.createdAt }, { it.id })).map { it.id }

    @Test
    fun `by name ignores case`() {
        assertEquals(listOf(2L, 3L, 1L), sorted(NameDateSort.NAME_ASCENDING))
        assertEquals(listOf(1L, 3L, 2L), sorted(NameDateSort.NAME_DESCENDING))
    }

    @Test
    fun `by date, things created at the same time follow their ids`() {
        assertEquals(listOf(2L, 1L, 3L), sorted(NameDateSort.OLDEST_FIRST))
        assertEquals(listOf(3L, 1L, 2L), sorted(NameDateSort.NEWEST_FIRST))
    }
}
