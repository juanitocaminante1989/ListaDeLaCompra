package com.example.listadelacompra.presentation.detail

import com.example.listadelacompra.data.repository.SharedContentRepositoryImpl
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.usecase.category.CreateCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.fakes.InMemoryReminderSettings
import com.example.listadelacompra.domain.usecase.fakes.DirectTransactionRunner
import com.example.listadelacompra.domain.usecase.fakes.FakeClock
import com.example.listadelacompra.domain.usecase.fakes.InMemoryAppearance
import com.example.listadelacompra.domain.usecase.fakes.InMemoryCategories
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.InMemorySupermarkets
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.usecase.item.AddShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.RemoveShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.SetAllShoppingItemsCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.ToggleShoppingItemCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetNotificationSettingsUseCase
import com.example.listadelacompra.domain.usecase.reminder.ObserveMutedReminderItemsUseCase
import com.example.listadelacompra.domain.usecase.reminder.SetItemNotifiedUseCase
import com.example.listadelacompra.domain.usecase.settings.GetItemsViewModeUseCase
import com.example.listadelacompra.domain.usecase.settings.SetItemsViewModeUseCase
import com.example.listadelacompra.domain.usecase.share.ShareListUseCase
import com.example.listadelacompra.domain.usecase.supermarket.CreateSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val LIST = 1L

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListDetailViewModelTest {

    private val items = InMemoryItems()
    private val categories = InMemoryCategories()
    private val supermarkets = InMemorySupermarkets()
    private val appearance = InMemoryAppearance()
    private val reminders = InMemoryReminderSettings()

    private var apple = 0L
    private var pear = 0L
    private var milk = 0L

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        categories.categories.value = listOf(Category(id = 1, name = "Fruta"))
        apple = items.addItem("Manzana", categoryId = 1)
        pear = items.addItem("Pera", categoryId = 1)
        milk = items.addItem("Leche")
        items.putInList(LIST, apple)
        items.putInList(LIST, milk, isChecked = true)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): ShoppingListDetailViewModel {
        val viewModel = ShoppingListDetailViewModel(
            listId = LIST,
            getShoppingItems = GetShoppingItemsUseCase(items),
            getItems = GetItemsUseCase(items),
            getCategories = GetCategoriesUseCase(categories),
            getSupermarkets = GetSupermarketsUseCase(supermarkets),
            getItemsViewMode = GetItemsViewModeUseCase(appearance),
            setItemsViewMode = SetItemsViewModeUseCase(appearance),
            addShoppingItem = AddShoppingItemUseCase(items, items, DirectTransactionRunner),
            updateShoppingItem = UpdateShoppingItemUseCase(items),
            toggleShoppingItemChecked = ToggleShoppingItemCheckedUseCase(items, items, DirectTransactionRunner, FakeClock()),
            setAllShoppingItemsChecked = SetAllShoppingItemsCheckedUseCase(items, items, DirectTransactionRunner, FakeClock()),
            removeShoppingItem = RemoveShoppingItemUseCase(items),
            createCategory = CreateCategoryUseCase(categories),
            createSupermarket = CreateSupermarketUseCase(supermarkets),
            shareList = ShareListUseCase(categories, SharedContentRepositoryImpl()),
            getNotificationSettings = GetNotificationSettingsUseCase(reminders),
            observeMutedReminderItems = ObserveMutedReminderItemsUseCase(items, reminders),
            setItemNotified = SetItemNotifiedUseCase(reminders)
        )
        // The state is only computed while observed, as by the screen.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `notifying an item can't be chosen while reminders are off`() = runTest {
        val viewModel = viewModel()

        assertNull(viewModel.uiState.value.notifiedOf(apple))
    }

    @Test
    fun `items are notified unless muted, and muting one applies to the item itself`() = runTest {
        reminders.settings.value = NotificationSettings(enabled = true)
        val viewModel = viewModel()
        assertEquals(true, viewModel.uiState.value.notifiedOf(apple))

        viewModel.setNotified(apple, false)

        assertEquals(false, viewModel.uiState.value.notifiedOf(apple))
        assertEquals(true, viewModel.uiState.value.notifiedOf(milk))
        assertEquals(setOf(apple), reminders.muted.value)

        viewModel.setNotified(apple, true)

        assertEquals(true, viewModel.uiState.value.notifiedOf(apple))
    }

    @Test
    fun `the search also matches the category name`() = runTest {
        val viewModel = viewModel()

        viewModel.onSearchQueryChange("frut")

        assertEquals(listOf("Manzana"), viewModel.uiState.value.items.map { it.name })
    }

    @Test
    fun `the items to share are every pending one, whatever the search and filters show`() = runTest {
        items.putInList(LIST, pear)
        val viewModel = viewModel()

        viewModel.onSearchQueryChange("manz")
        viewModel.onCheckedFilterChange(CheckedFilter.CHECKED)

        assertEquals(listOf("Manzana", "Pera"), viewModel.uiState.value.pendingItems.map { it.name })
    }

    @Test
    fun `items not in the list are offered as suggestions`() = runTest {
        val viewModel = viewModel()

        assertEquals(listOf("Pera"), viewModel.uiState.value.suggestions.map { it.name })
    }

    @Test
    fun `toggling all marks every item bought, then every item pending`() = runTest {
        val viewModel = viewModel()

        viewModel.toggleAllChecked()
        assertEquals(2, viewModel.uiState.value.checkedCount)
        // Only the item that wasn't bought yet gets a purchase.
        assertEquals(listOf(apple), items.purchases.map { it.itemId })

        viewModel.toggleAllChecked()
        assertEquals(0, viewModel.uiState.value.checkedCount)
    }

    @Test
    fun `searching opens the groups with results and clearing it closes them again`() = runTest {
        appearance.viewMode.value = ViewMode.BY_CATEGORY
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.expandedCategoryIds.isEmpty())

        viewModel.onSearchQueryChange("Manz")
        assertEquals(setOf<Long?>(1L), viewModel.uiState.value.expandedCategoryIds)

        viewModel.onSearchQueryChange("")
        assertTrue(viewModel.uiState.value.expandedCategoryIds.isEmpty())
    }
}
