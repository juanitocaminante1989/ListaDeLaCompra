package com.example.listadelacompra.presentation.categories

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.usecase.category.CreateCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.DeleteCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.category.RenameCategoryUseCase
import com.example.listadelacompra.domain.usecase.fakes.InMemoryCategories
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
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
class CategoriesViewModelTest {

    private val items = InMemoryItems()
    private val categories = InMemoryCategories()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        categories.categories.value = listOf(Category(id = 1, name = "Fruta"), Category(id = 2, name = "Lácteos"))
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): CategoriesViewModel {
        val viewModel = CategoriesViewModel(
            getCategories = GetCategoriesUseCase(categories),
            getItems = GetItemsUseCase(items),
            createCategory = CreateCategoryUseCase(categories),
            renameCategory = RenameCategoryUseCase(categories),
            deleteCategory = DeleteCategoryUseCase(categories)
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `each category lists its items by name and the fullest one sets the scale`() = runTest {
        items.addItem("Pera", categoryId = 1)
        items.addItem("manzana", categoryId = 1)
        items.addItem("Leche", categoryId = 2)
        val viewModel = viewModel()

        val fruit = viewModel.uiState.value.entries.first { it.category.id == 1L }
        assertEquals(listOf("manzana", "Pera"), fruit.itemNames)
        assertEquals(2, viewModel.uiState.value.maxItemCount)
    }
}
