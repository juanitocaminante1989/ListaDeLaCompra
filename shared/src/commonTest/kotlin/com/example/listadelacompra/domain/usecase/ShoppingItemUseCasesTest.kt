package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.usecase.fakes.DirectTransactionRunner
import com.example.listadelacompra.domain.usecase.fakes.FakeClock
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.ListEntry
import com.example.listadelacompra.domain.usecase.item.AddShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.SetAllShoppingItemsCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.ToggleShoppingItemCheckedUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LIST = 1L
private const val OTHER_LIST = 2L
private const val NOW = 1_000L

class AddShoppingItemUseCaseTest {

    private val store = InMemoryItems()
    private val addShoppingItem = AddShoppingItemUseCase(store, store, DirectTransactionRunner)

    @Test
    fun `typing the name of an item not in the list reuses it`() = runTest {
        val milk = store.addItem("Leche")
        store.putInList(OTHER_LIST, milk)

        addShoppingItem(LIST, itemId = null, name = " leche ", quantity = 2, unit = ItemUnit.KILOGRAMS, categoryId = 5)

        assertEquals(1, store.items.size)
        assertEquals(ListEntry(quantity = 2), store.lists.getValue(LIST)[milk])
        // The item takes what was typed.
        assertEquals("leche", store.item(milk).name)
        assertEquals(ItemUnit.KILOGRAMS, store.item(milk).unit)
        assertEquals(5L, store.item(milk).categoryId)
    }

    @Test
    fun `an item with that name already in the list is not reused, a new one is created`() = runTest {
        val milk = store.addItem("Leche")
        store.putInList(LIST, milk, quantity = 3)

        addShoppingItem(LIST, itemId = null, name = "Leche", quantity = 1, unit = ItemUnit.UNITS, categoryId = null)

        assertEquals(2, store.items.size)
        assertEquals(ListEntry(quantity = 3), store.lists.getValue(LIST)[milk])
        assertEquals(setOf(milk, milk + 1), store.lists.getValue(LIST).keys)
    }

    @Test
    fun `the picked item is used even if another one has the typed name`() = runTest {
        val milk = store.addItem("Leche")
        val oatMilk = store.addItem("Leche de avena")

        addShoppingItem(LIST, itemId = oatMilk, name = "Leche", quantity = 1, unit = ItemUnit.UNITS, categoryId = null)

        assertEquals(setOf(oatMilk), store.lists.getValue(LIST).keys)
        assertEquals("Leche", store.item(oatMilk).name)
        assertEquals("Leche", store.item(milk).name)
    }

    @Test
    fun `without a matching item a new one is created`() = runTest {
        addShoppingItem(LIST, itemId = null, name = "Pan", quantity = 4, unit = ItemUnit.UNITS, categoryId = null)

        val bread = store.items.single()
        assertEquals("Pan", bread.name)
        assertEquals(ListEntry(quantity = 4), store.lists.getValue(LIST)[bread.id])
    }
}

class ToggleShoppingItemCheckedUseCaseTest {

    private val store = InMemoryItems()
    private val toggle = ToggleShoppingItemCheckedUseCase(store, store, DirectTransactionRunner, FakeClock(NOW))

    @Test
    fun `marking an item as bought records a purchase`() = runTest {
        val bread = store.addItem("Pan")
        store.putInList(LIST, bread)

        toggle(LIST, bread, isChecked = true)

        assertTrue(store.lists.getValue(LIST).getValue(bread).isChecked)
        assertEquals(listOf(Triple(bread, LIST as Long?, NOW)), store.purchases.map { Triple(it.itemId, it.listId, it.purchasedAt) })
    }

    @Test
    fun `marking an already bought item again records nothing`() = runTest {
        val bread = store.addItem("Pan")
        store.putInList(LIST, bread, isChecked = true)

        toggle(LIST, bread, isChecked = true)

        assertTrue(store.purchases.isEmpty())
    }

    @Test
    fun `unmarking keeps the purchases`() = runTest {
        val bread = store.addItem("Pan")
        store.putInList(LIST, bread)
        toggle(LIST, bread, isChecked = true)

        toggle(LIST, bread, isChecked = false)

        assertEquals(false, store.lists.getValue(LIST).getValue(bread).isChecked)
        assertEquals(1, store.purchases.size)
    }

    @Test
    fun `an item not in the list records nothing`() = runTest {
        val bread = store.addItem("Pan")

        toggle(LIST, bread, isChecked = true)

        assertTrue(store.purchases.isEmpty())
    }

    @Test
    fun `an item bought in another list records nothing when marked here`() = runTest {
        val mince = store.addItem("Carne picada")
        store.putInList(OTHER_LIST, mince, isChecked = true)
        store.putInList(LIST, mince)

        toggle(LIST, mince, isChecked = true)

        assertTrue(store.purchases.isEmpty())
        assertTrue(store.lists.getValue(LIST).getValue(mince).isChecked)
    }

    @Test
    fun `unmarking an item unmarks it in every list`() = runTest {
        val mince = store.addItem("Carne picada")
        store.putInList(OTHER_LIST, mince, isChecked = true)
        store.putInList(LIST, mince)

        toggle(LIST, mince, isChecked = false)

        assertEquals(false, store.lists.getValue(OTHER_LIST).getValue(mince).isChecked)
    }
}

class SetAllShoppingItemsCheckedUseCaseTest {

    private val store = InMemoryItems()
    private val setAll = SetAllShoppingItemsCheckedUseCase(store, store, DirectTransactionRunner, FakeClock(NOW))

    @Test
    fun `marking all records a purchase only of the items not bought yet`() = runTest {
        val bread = store.addItem("Pan")
        val milk = store.addItem("Leche")
        store.putInList(LIST, bread)
        store.putInList(LIST, milk, isChecked = true)
        store.putInList(OTHER_LIST, store.addItem("Huevos"))

        setAll(LIST, isChecked = true)

        assertEquals(listOf(bread), store.purchases.map { it.itemId })
        assertTrue(store.lists.getValue(LIST).values.all { it.isChecked })
        assertEquals(false, store.lists.getValue(OTHER_LIST).values.single().isChecked)
    }

    @Test
    fun `unmarking all records nothing`() = runTest {
        val bread = store.addItem("Pan")
        store.putInList(LIST, bread, isChecked = true)

        setAll(LIST, isChecked = false)

        assertTrue(store.purchases.isEmpty())
        assertEquals(false, store.lists.getValue(LIST).getValue(bread).isChecked)
    }

    @Test
    fun `marking all records nothing for the items bought in another list`() = runTest {
        val mince = store.addItem("Carne picada")
        store.putInList(OTHER_LIST, mince, isChecked = true)
        store.putInList(LIST, mince)

        setAll(LIST, isChecked = true)

        assertTrue(store.purchases.isEmpty())
    }

    @Test
    fun `unmarking all unmarks those items in every list`() = runTest {
        val mince = store.addItem("Carne picada")
        val eggs = store.addItem("Huevos")
        store.putInList(LIST, mince, isChecked = true)
        store.putInList(OTHER_LIST, mince, isChecked = true)
        store.putInList(OTHER_LIST, eggs, isChecked = true)

        setAll(LIST, isChecked = false)

        assertEquals(false, store.lists.getValue(OTHER_LIST).getValue(mince).isChecked)
        assertTrue(store.lists.getValue(OTHER_LIST).getValue(eggs).isChecked)
    }
}

class GetShoppingItemsUseCaseTest {

    private val store = InMemoryItems()
    private val getShoppingItems = GetShoppingItemsUseCase(store)

    @Test
    fun `an item bought in another list comes bought`() = runTest {
        val mince = store.addItem("Carne picada")
        val eggs = store.addItem("Huevos")
        store.putInList(OTHER_LIST, mince, isChecked = true)
        store.putInList(LIST, mince)
        store.putInList(LIST, eggs)

        val items = getShoppingItems(LIST).first().associate { it.id to it.isChecked }

        assertEquals(mapOf(mince to true, eggs to false), items)
    }
}
