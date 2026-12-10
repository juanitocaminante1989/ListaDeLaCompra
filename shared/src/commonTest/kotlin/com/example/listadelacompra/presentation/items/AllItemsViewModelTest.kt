package com.example.listadelacompra.presentation.items

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.fakes.InMemoryReminderSettings
import com.example.listadelacompra.domain.usecase.fakes.InMemoryCategories
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.InMemoryShoppingLists
import com.example.listadelacompra.domain.usecase.fakes.InMemorySupermarkets
import com.example.listadelacompra.domain.usecase.item.CreateItemUseCase
import com.example.listadelacompra.domain.usecase.item.DeleteItemUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.SetItemListsUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.presentation.common.CategoryFilter
import com.example.listadelacompra.presentation.common.SupermarketFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import com.example.listadelacompra.presentation.common.NameDateSort
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AllItemsViewModelTest {

    private val items = InMemoryItems()
    private val lists = InMemoryShoppingLists()
    private val categories = InMemoryCategories()
    private val supermarkets = InMemorySupermarkets()

    private val fruit = Category(id = 1, name = "Fruta")
    private val dairy = Category(id = 2, name = "Lácteos")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        categories.categories.value = listOf(fruit, dairy)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): AllItemsViewModel {
        val viewModel = AllItemsViewModel(
            getItems = GetItemsUseCase(items),
            getShoppingLists = GetShoppingListsUseCase(lists),
            getCategories = GetCategoriesUseCase(categories),
            getSupermarkets = GetSupermarketsUseCase(supermarkets),
            createItem = CreateItemUseCase(items),
            deleteItem = DeleteItemUseCase(items, InMemoryReminderSettings()),
            setItemLists = SetItemListsUseCase(items)
        )
        // The state is only computed while observed, as by the screen.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val AllItemsViewModel.names get() = uiState.value.entries.map { it.item.name }

    @Test
    fun `category and supermarket filters narrow the items`() = runTest {
        supermarkets.createSupermarket("Mercadona", emptySet())
        items.addItem("Manzana", categoryId = 1, supermarketIds = setOf(1))
        items.addItem("Leche", categoryId = 2, supermarketIds = setOf(1))
        items.addItem("Pan")
        val viewModel = viewModel()

        viewModel.toggleCategoryFilter(CategoryFilter.Of(1))
        assertEquals(listOf("Manzana"), viewModel.names)

        viewModel.clearCategoryFilter()
        viewModel.toggleSupermarketFilter(SupermarketFilter.NoSupermarket)
        assertEquals(listOf("Pan"), viewModel.names)
        assertEquals(listOf(fruit, dairy), viewModel.uiState.value.filterCategories)
    }

    @Test
    fun `each category counts its items, whatever the filters`() = runTest {
        items.addItem("Manzana", categoryId = 1)
        items.addItem("Pera", categoryId = 1)
        items.addItem("Pan")
        val viewModel = viewModel()

        viewModel.toggleCategoryFilter(CategoryFilter.Of(1))

        assertEquals(mapOf(1L to 2, null to 1), viewModel.uiState.value.categoryCounts)
    }

    @Test
    fun `an item can be added to a list without leaving its other lists`() = runTest {
        val weekly = lists.createShoppingList("Semanal")
        val party = lists.createShoppingList("Fiesta")
        val apple = items.addItem("Manzana")
        items.putInList(weekly, apple)
        val viewModel = viewModel()

        viewModel.addToList(viewModel.uiState.value.entries.single().item, party)

        assertEquals(setOf(weekly, party), viewModel.uiState.value.entries.single().item.listIds)
    }

    @Test
    fun `a selected category left without items is forgotten, not just hidden`() = runTest {
        items.addItem("Manzana", categoryId = 1)
        val milk = items.addItem("Leche", categoryId = 2)
        val viewModel = viewModel()
        viewModel.toggleCategoryFilter(CategoryFilter.Of(2))

        viewModel.delete(milk)
        assertTrue(viewModel.uiState.value.categoryFilter.isEmpty())
        assertEquals(listOf("Manzana"), viewModel.names)

        // A new item of that category doesn't bring the old selection back.
        items.addItem("Yogur", categoryId = 2)
        assertEquals(listOf("Manzana", "Yogur"), viewModel.names)
    }

    @Test
    fun `the list filter falls back to every item when its list is left empty`() = runTest {
        lists.lists.value = listOf(ShoppingList(id = 1, name = "Semana", createdAt = 0))
        val apple = items.addItem("Manzana")
        items.addItem("Pan")
        items.putInList(1, apple)
        val viewModel = viewModel()

        viewModel.onListFilterChange(ListFilter.Of(1))
        assertEquals(listOf("Manzana"), viewModel.names)

        items.removeShoppingItem(1, apple)
        assertEquals(ListFilter.All, viewModel.uiState.value.listFilter)
        assertEquals(listOf("Manzana", "Pan"), viewModel.names)
    }

    @Test
    fun `items can be sorted by name or by when they were created`() = runTest {
        items.addItem("Pan", createdAt = 2)
        items.addItem("arroz", createdAt = 3)
        items.addItem("Manzana", createdAt = 1)
        val viewModel = viewModel()

        assertEquals(listOf("arroz", "Manzana", "Pan"), viewModel.names)
        viewModel.onSortChange(NameDateSort.NEWEST_FIRST)
        assertEquals(listOf("arroz", "Pan", "Manzana"), viewModel.names)
    }

    @Test
    fun `each item shows its prices cheapest first, and the filtered supermarket first`() = runTest {
        val day = LocalDate(2026, 12, 10)
        supermarkets.createSupermarket("Mercadona", emptySet())
        supermarkets.createSupermarket("Lidl", emptySet())
        val berries = items.addItem("Arándanos", supermarketIds = setOf(1, 2))
        items.setItemPrice(berries, 1, ItemPrice(7.60, 225.0, day))
        items.setItemPrice(berries, 2, ItemPrice(5.45, 225.0, day))
        items.addItem("Pan")
        val viewModel = viewModel()

        val prices = { name: String -> viewModel.uiState.value.entries.single { it.item.name == name }.prices }
        assertEquals(listOf("Lidl", "Mercadona"), prices("Arándanos").map { it.supermarketName })
        assertTrue(prices("Pan").isEmpty())

        viewModel.toggleSupermarketFilter(SupermarketFilter.Of(1))
        assertEquals(listOf("Mercadona", "Lidl"), prices("Arándanos").map { it.supermarketName })
    }
}
