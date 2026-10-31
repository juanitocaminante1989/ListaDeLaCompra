package com.example.listadelacompra.presentation.restock

import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import com.example.listadelacompra.domain.usecase.fakes.FakeClock
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.InMemoryShoppingLists
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetRestockItemsUseCase
import com.example.listadelacompra.domain.usecase.reminder.ObserveUpcomingRemindersUseCase
import com.example.listadelacompra.domain.usecase.reminder.RESTOCK_LIMIT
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val DAY = 24L * 60 * 60 * 1000

private object ReminderSettings : ReminderSettingsRepository {
    override fun getNotificationSettings(): Flow<NotificationSettings> = flowOf(NotificationSettings(enabled = false, purchaseCount = 5))
    override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setNotificationPurchaseCount(count: Int) = Unit
    override fun getMutedReminderItems(): Flow<Set<Long>> = flowOf(emptySet())
    override suspend fun setReminderItemMuted(itemId: Long, muted: Boolean) = Unit
    override suspend fun unmuteAllReminderItems() = Unit
    override suspend fun getNotifiedReminders(): Set<String> = emptySet()
    override suspend fun setNotifiedReminders(keys: Set<String>) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class RestockViewModelTest {

    private val items = InMemoryItems()
    private val lists = InMemoryShoppingLists()
    private val clock = FakeClock(millis = 20 * DAY)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.restockViewModel(): RestockViewModel {
        val viewModel = RestockViewModel(
            getRestockItems = GetRestockItemsUseCase(
                ObserveUpcomingRemindersUseCase(items, ReminderSettings),
                GetAllShoppingItemsUseCase(items)
            ),
            getShoppingLists = GetShoppingListsUseCase(lists),
            clock = clock
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    /** Buys [itemId] on each of [days]. */
    private suspend fun buy(itemId: Long, vararg days: Long) = days.forEach { items.addPurchase(itemId, listId = 1, purchasedAt = it * DAY) }

    @Test
    fun soonestDueFirstWithOverdueOnesOnTop() = runTest {
        val milk = items.addItem("Leche")
        val oats = items.addItem("Avena")
        val rice = items.addItem("Arroz")
        buy(milk, 10, 18) // due on day 26
        buy(oats, 5, 15) // due on day 25
        buy(rice, 4, 12) // due on day 20, today
        buy(items.addItem("Sal"), 0, 6) // due on day 12, overdue

        val rows = restockViewModel().uiState.value.items

        assertEquals(listOf("Sal", "Arroz", "Avena", "Leche"), rows.map { it.name })
        assertEquals(listOf(-8, 0, 5, 6), rows.map { it.forecast.daysLeft })
    }

    @Test
    fun itemsWithoutEnoughPurchasesAreLeftOut() = runTest {
        buy(items.addItem("Leche"), 10)
        items.addItem("Avena")

        val state = restockViewModel().uiState.value

        assertTrue(state.isLoaded)
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun showsOnlyTheSoonestTen() = runTest {
        repeat(RESTOCK_LIMIT + 3) { i -> buy(items.addItem("Elemento $i"), 0, 1L + i) }

        val rows = restockViewModel().uiState.value.items

        assertEquals(RESTOCK_LIMIT, rows.size)
        assertEquals((0 until RESTOCK_LIMIT).map { "Elemento $it" }, rows.map { it.name })
    }

    @Test
    fun namesTheListsWhereTheItemIsStillPending() = runTest {
        val home = lists.createShoppingList("Casa")
        val market = lists.createShoppingList("Mercado")
        val weekend = lists.createShoppingList("Finde")
        val milk = items.addItem("Leche")
        buy(milk, 10, 18)
        items.putInList(market, milk)
        items.putInList(home, milk)
        items.putInList(weekend, milk)
        val bread = items.addItem("Pan")
        buy(bread, 10, 18)

        val rows = restockViewModel().uiState.value.items.associateBy { it.name }

        assertEquals(listOf("Casa", "Finde", "Mercado"), rows.getValue("Leche").pendingListNames)
        assertEquals(emptyList(), rows.getValue("Pan").pendingListNames)
    }

    @Test
    fun itemsMarkedAsBoughtInSomeListGoLastAndAreNeverOverdue() = runTest {
        val home = lists.createShoppingList("Casa")
        val market = lists.createShoppingList("Mercado")
        val chocolate = items.addItem("Chocolate")
        buy(chocolate, 0, 6) // due on day 12, overdue
        items.putInList(home, chocolate)
        items.putInList(market, chocolate, isChecked = true)
        buy(items.addItem("Leche"), 10, 18) // due on day 26

        val rows = restockViewModel().uiState.value.items

        assertEquals(listOf("Leche", "Chocolate"), rows.map { it.name })
        val bought = rows.last()
        assertTrue(bought.isBought)
        assertFalse(bought.isOverdue)
        assertEquals(-8, bought.forecast.daysLeft)
        assertEquals(emptyList(), bought.pendingListNames)
    }

    @Test
    fun boughtItemsOnlyFillTheLimitAfterTheRest() = runTest {
        val home = lists.createShoppingList("Casa")
        val chocolate = items.addItem("Chocolate")
        buy(chocolate, 0, 6)
        items.putInList(home, chocolate, isChecked = true)
        repeat(RESTOCK_LIMIT) { i -> buy(items.addItem("Elemento $i"), 0, 7L + i) }

        val rows = restockViewModel().uiState.value.items

        assertEquals((0 until RESTOCK_LIMIT).map { "Elemento $it" }, rows.map { it.name })
    }

    @Test
    fun overdueOnlyWhenNotBought() = runTest {
        buy(items.addItem("Sal"), 0, 6)

        assertTrue(restockViewModel().uiState.value.items.single().isOverdue)
    }

    @Test
    fun ordersTheSameItemsByNameWithBoughtOnesStillLast() = runTest {
        val home = lists.createShoppingList("Casa")
        val chocolate = items.addItem("Chocolate")
        buy(chocolate, 0, 6)
        items.putInList(home, chocolate, isChecked = true)
        buy(items.addItem("sal"), 0, 6) // due on day 12
        buy(items.addItem("Leche"), 10, 18) // due on day 26
        buy(items.addItem("arroz"), 5, 15) // due on day 25
        val viewModel = restockViewModel()
        fun names() = viewModel.uiState.value.items.map { it.name }

        assertEquals(listOf("sal", "arroz", "Leche", "Chocolate"), names())

        viewModel.onSortChange(RestockSort.NAME_ASCENDING)
        assertEquals(listOf("arroz", "Leche", "sal", "Chocolate"), names())

        viewModel.onSortChange(RestockSort.NAME_DESCENDING)
        assertEquals(listOf("sal", "Leche", "arroz", "Chocolate"), names())

        viewModel.onSortChange(RestockSort.SOONEST_FIRST)
        assertEquals(listOf("sal", "arroz", "Leche", "Chocolate"), names())
        assertEquals(RestockSort.SOONEST_FIRST, viewModel.uiState.value.sort)
    }
}
