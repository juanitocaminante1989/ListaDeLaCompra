package com.example.listadelacompra.presentation.detail

import com.example.listadelacompra.data.repository.SharedContentRepositoryImpl
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ItemUnit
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
import kotlinx.datetime.LocalDate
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

    @Test
    fun `the total counts the pending items with price and follows adding, buying and pricing them`() = runTest {
        val day = LocalDate(2026, 12, 9)
        val berries = items.addItem("Arándanos", supermarketIds = setOf(1, 2, 3))
        items.setItemPrice(berries, 1, ItemPrice(5.45, 225.0, day))
        items.setItemPrice(berries, 2, ItemPrice(7.60, 225.0, day))
        items.setItemPrice(berries, 3, ItemPrice(7.80, 250.0, day))
        items.updateItem(milk, "Leche", ItemUnit.UNITS, null, setOf(LIST), setOf(1))
        items.setItemPrice(milk, 1, ItemPrice(1.0, null, day))
        val viewModel = viewModel()
        // Only Manzana is pending and it has no price.
        assertEquals(0, viewModel.uiState.value.pendingTotal.pricedCount)
        assertEquals(1, viewModel.uiState.value.pendingTotal.unpricedCount)

        items.putInList(LIST, berries, quantity = 2)
        val withBerries = viewModel.uiState.value.pendingTotal
        assertEquals((5.45 + 7.60 + 7.80) / 3, withBerries.total, 0.0001)
        assertEquals(1, withBerries.pricedCount)

        viewModel.toggleChecked(milk, false)
        assertEquals((5.45 + 7.60 + 7.80) / 3 + 1.0, viewModel.uiState.value.pendingTotal.total, 0.0001)

        viewModel.toggleChecked(berries, true)
        assertEquals(1.0, viewModel.uiState.value.pendingTotal.total, 0.0001)

        items.setItemPrice(milk, 1, ItemPrice(1.5, null, day))
        assertEquals(1.5, viewModel.uiState.value.pendingTotal.total, 0.0001)

        viewModel.removeItem(milk)
        assertEquals(0, viewModel.uiState.value.pendingTotal.pricedCount)
    }

    @Test
    fun `each item of the list shows its prices cheapest first`() = runTest {
        val day = LocalDate(2026, 12, 10)
        supermarkets.createSupermarket("Mercadona", emptySet())
        supermarkets.createSupermarket("Lidl", emptySet())
        items.updateItem(apple, "Manzana", ItemUnit.UNITS, 1, setOf(LIST), setOf(1, 2))
        items.setItemPrice(apple, 1, ItemPrice(2.10, 1000.0, day))
        items.setItemPrice(apple, 2, ItemPrice(1.90, 1000.0, day))
        val viewModel = viewModel()

        val prices = viewModel.uiState.value.prices
        assertEquals(listOf("Lidl", "Mercadona"), prices.getValue(apple).map { it.supermarketName })
        assertEquals(setOf(apple), prices.keys)
    }
}
