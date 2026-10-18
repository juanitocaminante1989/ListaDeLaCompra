package com.example.listadelacompra.presentation.supermarkets

import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.fakes.InMemoryCategories
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.InMemorySupermarkets
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.CreateSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.DeleteSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.UpdateSupermarketUseCase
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
class SupermarketsViewModelTest {

    private val items = InMemoryItems()
    private val categories = InMemoryCategories()
    private val supermarkets = InMemorySupermarkets()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): SupermarketsViewModel {
        val viewModel = SupermarketsViewModel(
            getSupermarkets = GetSupermarketsUseCase(supermarkets),
            getItems = GetItemsUseCase(items),
            getCategories = GetCategoriesUseCase(categories),
            createSupermarket = CreateSupermarketUseCase(supermarkets),
            updateSupermarket = UpdateSupermarketUseCase(supermarkets),
            deleteSupermarket = DeleteSupermarketUseCase(supermarkets)
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val SupermarketsViewModel.shown get() = uiState.value.storeItems.map { it.item.name }

    @Test
    fun `the first supermarket is shown until another one is picked`() = runTest {
        val apple = items.addItem("Manzana")
        items.addItem("Leche")
        supermarkets.createSupermarket("Frutería", setOf(apple))
        val market = supermarkets.createSupermarket("Súper", emptySet())
        val viewModel = viewModel()

        assertEquals("Frutería", viewModel.uiState.value.selected?.name)
        assertEquals(listOf("Manzana"), viewModel.shown)

        viewModel.select(market)
        assertEquals(emptyList(), viewModel.shown)
        viewModel.showAdded(false)
        assertEquals(listOf("Leche", "Manzana"), viewModel.shown)
    }

    @Test
    fun `toggling an item adds it to the selected supermarket or takes it out`() = runTest {
        val apple = items.addItem("Manzana")
        supermarkets.createSupermarket("Frutería", emptySet())
        val viewModel = viewModel()

        viewModel.toggleItem(apple)
        assertEquals(1, viewModel.uiState.value.addedCount)

        viewModel.toggleItem(apple)
        assertEquals(0, viewModel.uiState.value.addedCount)
        assertEquals(1, viewModel.uiState.value.notAddedCount)
    }

    @Test
    fun `items are grouped by category, by name, with those without category last`() = runTest {
        val fruit = categories.createCategory("Fruta")
        val dairy = categories.createCategory("Lácteos")
        val ids = setOf(
            items.addItem("Pera", categoryId = fruit),
            items.addItem("Sal"),
            items.addItem("Manzana", categoryId = fruit),
            items.addItem("Yogur", categoryId = dairy)
        )
        supermarkets.createSupermarket("Súper", ids)
        val viewModel = viewModel()

        val groups = viewModel.uiState.value.storeGroups.map { (category, storeItems) -> category to storeItems.map { it.item.name } }
        assertEquals(
            listOf("Fruta" to listOf("Manzana", "Pera"), "Lácteos" to listOf("Yogur"), null to listOf("Sal")),
            groups
        )
    }

    @Test
    fun `renaming a supermarket keeps the items it sells`() = runTest {
        val apple = items.addItem("Manzana")
        val store = supermarkets.createSupermarket("Fruteria", setOf(apple))
        val viewModel = viewModel()

        viewModel.rename(store, "Frutería")

        val selected = viewModel.uiState.value.selected
        assertEquals("Frutería", selected?.name)
        assertEquals(setOf(apple), selected?.itemIds)
    }
}
