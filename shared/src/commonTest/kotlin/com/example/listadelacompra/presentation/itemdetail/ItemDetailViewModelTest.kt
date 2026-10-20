package com.example.listadelacompra.presentation.itemdetail

import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.repository.NutritionRepository
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.fakes.FakeClock
import com.example.listadelacompra.domain.usecase.fakes.InMemoryCategories
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.InMemoryShoppingLists
import com.example.listadelacompra.domain.usecase.fakes.InMemorySupermarkets
import com.example.listadelacompra.domain.usecase.item.DeleteItemUseCase
import com.example.listadelacompra.domain.usecase.item.DeletePurchaseUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.RemoveShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.SetItemListsUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateItemUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.nutrition.LinkItemNutritionUseCase
import com.example.listadelacompra.domain.usecase.nutrition.SearchNutritionProductsUseCase
import com.example.listadelacompra.domain.usecase.nutrition.UnlinkItemNutritionUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetItemReminderUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.presentation.detail.components.ItemInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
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

private object NoReminderSettings : ReminderSettingsRepository {
    override fun getNotificationSettings(): Flow<NotificationSettings> = flowOf(NotificationSettings(enabled = false, purchaseCount = 5))
    override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setNotificationPurchaseCount(count: Int) = Unit
    override suspend fun getNotifiedReminders(): Set<String> = emptySet()
    override suspend fun setNotifiedReminders(keys: Set<String>) = Unit
}

private object NoNutrition : NutritionRepository {
    override suspend fun searchProducts(query: String): List<NutritionProduct> = emptyList()
    override suspend fun getProduct(code: String): NutritionProduct? = null
}

@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailViewModelTest {

    private val items = InMemoryItems()
    private val lists = InMemoryShoppingLists()
    private val supermarkets = InMemorySupermarkets()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(listId: Long?, itemId: Long): ItemDetailViewModel {
        val viewModel = ItemDetailViewModel(
            listId = listId,
            itemId = itemId,
            getShoppingItems = GetShoppingItemsUseCase(items),
            getItems = GetItemsUseCase(items),
            getShoppingLists = GetShoppingListsUseCase(lists),
            getCategories = GetCategoriesUseCase(InMemoryCategories()),
            getSupermarkets = GetSupermarketsUseCase(supermarkets),
            getItemPurchases = GetItemPurchasesUseCase(items),
            getItemReminder = GetItemReminderUseCase(items, NoReminderSettings),
            deletePurchase = DeletePurchaseUseCase(items),
            setItemLists = SetItemListsUseCase(items),
            updateShoppingItem = UpdateShoppingItemUseCase(items),
            removeShoppingItem = RemoveShoppingItemUseCase(items),
            updateItem = UpdateItemUseCase(items),
            deleteItem = DeleteItemUseCase(items),
            searchNutritionProducts = SearchNutritionProductsUseCase(NoNutrition),
            linkItemNutrition = LinkItemNutritionUseCase(items, NoNutrition),
            unlinkItemNutrition = UnlinkItemNutritionUseCase(items),
            clock = FakeClock()
        )
        // The state is only computed while observed, as by the screen.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `from a list, it shows the quantity there`() = runTest {
        val milk = items.addItem("Leche")
        items.putInList(listId = 1, itemId = milk, quantity = 3)

        val state = viewModel(listId = 1, itemId = milk).uiState.value

        assertEquals("Leche", state.item?.name)
        assertEquals(3, state.quantity)
    }

    @Test
    fun `from the items tab, an item in no list opens, without quantity`() = runTest {
        val milk = items.addItem("Leche")

        val state = viewModel(listId = null, itemId = milk).uiState.value

        assertEquals("Leche", state.item?.name)
        assertNull(state.quantity)
    }

    @Test
    fun `from the items tab, taking it out of every list keeps the detail open`() = runTest {
        val milk = items.addItem("Leche")
        items.putInList(listId = 1, itemId = milk)
        val viewModel = viewModel(listId = null, itemId = milk)

        viewModel.onListToggle(1, inList = false)

        assertEquals("Leche", viewModel.uiState.value.item?.name)
    }

    @Test
    fun `from the items tab, editing changes the item with its supermarkets`() = runTest {
        val milk = items.addItem("Leche")
        val viewModel = viewModel(listId = null, itemId = milk)

        viewModel.onEdit(ItemInput("Leche entera", 1, items.item(milk).unit, null, emptySet(), setOf(7L), null))

        assertEquals("Leche entera", items.item(milk).name)
        assertEquals(setOf(7L), items.item(milk).supermarketIds)
    }

    @Test
    fun `from the items tab, deleting the item closes the detail`() = runTest {
        val milk = items.addItem("Leche")
        val viewModel = viewModel(listId = null, itemId = milk)

        viewModel.onDelete()

        assertTrue(viewModel.uiState.value.isLoaded)
        assertNull(viewModel.uiState.value.item)
    }

    @Test
    fun `from a list, leaving that list closes the detail`() = runTest {
        val milk = items.addItem("Leche")
        items.putInList(listId = 1, itemId = milk)
        val viewModel = viewModel(listId = 1, itemId = milk)

        viewModel.onRemoveFromList()

        assertNull(viewModel.uiState.value.item)
    }
}
