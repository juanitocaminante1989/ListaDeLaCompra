package com.example.listadelacompra.presentation.itemdetail

import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.model.StorePrice
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.repository.NutritionRepository
import com.example.listadelacompra.domain.repository.PriceRepository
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
import com.example.listadelacompra.domain.usecase.price.SearchPriceProductsUseCase
import com.example.listadelacompra.domain.usecase.price.SearchSupermarketPricesUseCase
import com.example.listadelacompra.domain.usecase.price.SetItemPriceUseCase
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
import kotlinx.datetime.LocalDate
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
    override fun getMutedReminderItems(): Flow<Set<Long>> = flowOf(emptySet())
    override suspend fun setReminderItemMuted(itemId: Long, muted: Boolean) = Unit
    override suspend fun unmuteAllReminderItems() = Unit
    override suspend fun getNotifiedReminders(): Set<String> = emptySet()
    override suspend fun setNotifiedReminders(keys: Set<String>) = Unit
}

private object NoNutrition : NutritionRepository {
    override suspend fun searchProducts(query: String): List<NutritionProduct> = emptyList()
    override suspend fun getProduct(code: String): NutritionProduct? = null
}

/** Open Prices as fixed prices by barcode and products, or failing when [fails]. */
private class FakePrices : PriceRepository {
    var prices: List<StorePrice> = emptyList()
    var pricesByCode: Map<String, List<StorePrice>> = emptyMap()
    var products: List<PriceProduct> = emptyList()
    var fails = false
    override suspend fun getPrices(code: String): List<StorePrice> =
        if (fails) error("No connection") else pricesByCode[code] ?: prices
    override suspend fun searchProducts(query: String): List<PriceProduct> =
        if (fails) error("No connection") else products.filter { it.name.contains(query, ignoreCase = true) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailViewModelTest {

    private val items = InMemoryItems()
    private val lists = InMemoryShoppingLists()
    private val supermarkets = InMemorySupermarkets()
    private val prices = FakePrices()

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
            deleteItem = DeleteItemUseCase(items, NoReminderSettings),
            searchNutritionProducts = SearchNutritionProductsUseCase(NoNutrition),
            linkItemNutrition = LinkItemNutritionUseCase(items, NoNutrition),
            unlinkItemNutrition = UnlinkItemNutritionUseCase(items),
            searchSupermarketPrices = SearchSupermarketPricesUseCase(prices),
            searchPriceProducts = SearchPriceProductsUseCase(prices),
            setItemPrice = SetItemPriceUseCase(items, FakeClock()),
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

    @Test
    fun `prices are looked up by the product of the item in that supermarket, those of its shops apart`() = runTest {
        val mince = items.addItem("Carne picada", supermarketIds = setOf(1))
        supermarkets.supermarkets.value = listOf(Supermarket(1, "Día", setOf(mince)))
        items.setItemNutrition(mince, 1, NutritionProduct("8480017000000", "Carne picada mixta"))
        val atDia = StorePrice(ItemPrice(3.49, 500.0, LocalDate(2026, 9, 1)), "Dia & go", "Madrid")
        val atLidl = StorePrice(ItemPrice(3.29, 500.0, LocalDate(2026, 9, 2)), "Lidl")
        prices.prices = listOf(atLidl, atDia)
        val viewModel = viewModel(listId = null, itemId = mince)

        viewModel.onPriceSearch(1)

        val results = viewModel.priceSearch.value.results
        assertEquals(listOf(atDia), results?.inSupermarket)
        assertEquals(listOf(atLidl), results?.elsewhere)

        viewModel.onPickPrice(1, atDia.price)

        assertEquals(atDia.price, viewModel.uiState.value.prices.single().price)
        assertNull(viewModel.priceSearch.value.supermarketId)
    }

    @Test
    fun `without a linked product there is nothing to look up, but a price can be typed`() = runTest {
        val mince = items.addItem("Carne picada", supermarketIds = setOf(1))
        supermarkets.supermarkets.value = listOf(Supermarket(1, "Mercadona", setOf(mince)))
        val viewModel = viewModel(listId = null, itemId = mince)

        viewModel.onPriceSearch(1)
        assertEquals(PriceSearchState(supermarketId = 1), viewModel.priceSearch.value)

        viewModel.onTypePrice(1, 3.2, 500.0)
        assertEquals(6.4, viewModel.uiState.value.prices.single().price?.pricePerKilogram)

        viewModel.onRemovePrice(1)
        assertNull(viewModel.uiState.value.prices.single().price)
    }

    @Test
    fun `a failed look-up of prices is told`() = runTest {
        val mince = items.addItem("Carne picada", supermarketIds = setOf(1))
        supermarkets.supermarkets.value = listOf(Supermarket(1, "Lidl", setOf(mince)))
        items.setItemNutrition(mince, null, NutritionProduct("4056489000000", "Carne picada"))
        prices.fails = true
        val viewModel = viewModel(listId = null, itemId = mince)

        viewModel.onPriceSearch(1)

        assertTrue(viewModel.priceSearch.value.failed)
    }

    @Test
    fun `without a linked product, prices are looked up by a product searched by name, which isn't kept`() = runTest {
        val mince = items.addItem("Carne picada", supermarketIds = setOf(1))
        supermarkets.supermarkets.value = listOf(Supermarket(1, "Mercadona", setOf(mince)))
        val hacendado = PriceProduct("8480000000001", "Carne picada mixta", "Hacendado", 500.0, priceCount = 3)
        val atMercadona = StorePrice(ItemPrice(3.2, 500.0, LocalDate(2026, 9, 1)), "Mercadona", "León")
        prices.products = listOf(hacendado, PriceProduct("4000000000002", "Leche", priceCount = 9))
        prices.pricesByCode = mapOf(hacendado.code to listOf(atMercadona))
        val viewModel = viewModel(listId = null, itemId = mince)
        viewModel.onPriceSearch(1)

        viewModel.onPriceProductSearch("picada")
        assertEquals(listOf(hacendado), viewModel.priceSearch.value.products)

        viewModel.onPriceProductPicked(hacendado)
        assertEquals(hacendado, viewModel.priceSearch.value.pickedProduct)
        assertEquals(listOf(atMercadona), viewModel.priceSearch.value.results?.inSupermarket)

        viewModel.onPriceProductCleared()
        assertNull(viewModel.priceSearch.value.pickedProduct)
        assertNull(viewModel.priceSearch.value.results)
        assertEquals(listOf(hacendado), viewModel.priceSearch.value.products)

        viewModel.onPriceProductPicked(hacendado)
        viewModel.onPickPrice(1, atMercadona.price)
        assertEquals(atMercadona.price, items.item(mince).supermarketPrices[1])
        assertNull(items.item(mince).supermarketNutrition[1])
        assertNull(items.item(mince).nutrition)
    }

    @Test
    fun `a failed search of products by name is told`() = runTest {
        val mince = items.addItem("Carne picada", supermarketIds = setOf(1))
        supermarkets.supermarkets.value = listOf(Supermarket(1, "Lidl", setOf(mince)))
        prices.fails = true
        val viewModel = viewModel(listId = null, itemId = mince)
        viewModel.onPriceSearch(1)

        viewModel.onPriceProductSearch("picada")

        assertTrue(viewModel.priceSearch.value.productsFailed)
        assertNull(viewModel.priceSearch.value.products)
    }
}
