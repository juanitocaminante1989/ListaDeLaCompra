package com.example.listadelacompra.presentation.purchases

import com.example.listadelacompra.domain.usecase.fakes.InMemoryCategories
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.InMemoryShoppingLists
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.DeleteItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.DeletePurchaseUseCase
import com.example.listadelacompra.domain.usecase.item.GetAllPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class PurchaseRecordsViewModelTest {

    private val items = InMemoryItems()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.recordsViewModel(): PurchaseRecordsViewModel {
        val viewModel = PurchaseRecordsViewModel(GetItemsUseCase(items), GetAllPurchasesUseCase(items))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun TestScope.itemViewModel(itemId: Long): ItemPurchasesViewModel {
        val viewModel = ItemPurchasesViewModel(
            itemId = itemId,
            getItems = GetItemsUseCase(items),
            getCategories = GetCategoriesUseCase(InMemoryCategories()),
            getShoppingLists = GetShoppingListsUseCase(InMemoryShoppingLists()),
            getItemPurchases = GetItemPurchasesUseCase(items),
            deletePurchase = DeletePurchaseUseCase(items),
            deleteItemPurchases = DeleteItemPurchasesUseCase(items)
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `only items with records are listed, by name, with their count and last purchase`() = runTest {
        val milk = items.addItem("leche")
        items.addItem("Sal")
        val apple = items.addItem("Manzana")
        items.addPurchase(milk, listId = 1, purchasedAt = 100)
        items.addPurchase(milk, listId = 1, purchasedAt = 300)
        items.addPurchase(apple, listId = 1, purchasedAt = 200)

        val listed = recordsViewModel().uiState.value.items

        assertEquals(
            listOf(ItemPurchasesSummary(milk, "leche", 2, 300), ItemPurchasesSummary(apple, "Manzana", 1, 200)),
            listed
        )
    }

    @Test
    fun `records are ordered by name either way or by how many purchases, ties by name`() = runTest {
        val counts = mapOf("leche" to 2, "Arroz" to 1, "Sal" to 3, "huevos" to 2)
        counts.forEach { (name, count) ->
            val id = items.addItem(name)
            repeat(count) { items.addPurchase(id, listId = 1, purchasedAt = it * 100L) }
        }
        val viewModel = recordsViewModel()
        fun names() = viewModel.uiState.value.items.map { it.name }

        assertEquals(listOf("Arroz", "huevos", "leche", "Sal"), names())

        viewModel.onSortChange(PurchaseRecordsSort.NAME_DESCENDING)
        assertEquals(listOf("Sal", "leche", "huevos", "Arroz"), names())

        viewModel.onSortChange(PurchaseRecordsSort.MOST_PURCHASES)
        assertEquals(listOf("Sal", "huevos", "leche", "Arroz"), names())

        viewModel.onSortChange(PurchaseRecordsSort.FEWEST_PURCHASES)
        assertEquals(listOf("Arroz", "huevos", "leche", "Sal"), names())
        assertEquals(PurchaseRecordsSort.FEWEST_PURCHASES, viewModel.uiState.value.sort)
    }

    @Test
    fun `records of an item are deleted one by one or all at once`() = runTest {
        val milk = items.addItem("Leche")
        val apple = items.addItem("Manzana")
        repeat(3) { items.addPurchase(milk, listId = 1, purchasedAt = it * 100L) }
        items.addPurchase(apple, listId = 1, purchasedAt = 50)
        val viewModel = itemViewModel(milk)

        viewModel.onDeletePurchase(viewModel.uiState.value.purchases.first().id)
        assertEquals(2, viewModel.uiState.value.purchases.size)

        viewModel.onDeleteAll()
        assertEquals(emptyList(), viewModel.uiState.value.purchases)
        // Other items keep theirs.
        assertEquals(listOf(apple), items.purchases.map { it.itemId })
    }
}
