package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import com.example.listadelacompra.domain.usecase.fakes.FakeClock
import com.example.listadelacompra.domain.usecase.reminder.TakeDueRemindersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DAY = 24L * 60 * 60 * 1000

private class FakeItemRepository(private val items: List<Item>) : ItemRepository {
    val purchases = mutableListOf<Purchase>()

    fun buy(itemId: Long, day: Long) {
        purchases += Purchase(id = purchases.size.toLong(), itemId = itemId, listId = null, purchasedAt = day * DAY)
    }

    override fun getItems(): Flow<List<Item>> = flowOf(items)
    override suspend fun getAllPurchases(): List<Purchase> = purchases.toList()
    override fun getPurchases(itemId: Long): Flow<List<Purchase>> = emptyFlow()
    override suspend fun deletePurchase(id: Long) = Unit
    override fun observeAllPurchases(): Flow<List<Purchase>> = emptyFlow()
    override suspend fun deletePurchasesOfItem(itemId: Long) = Unit
    override suspend fun findItemIdsByName(name: String): List<Long> = emptyList()
    override suspend fun addPurchase(itemId: Long, listId: Long, purchasedAt: Long) = Unit
    override suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) = 0L
    override suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) = Unit
    override suspend fun updateItemDetails(id: Long, name: String, unit: ItemUnit, categoryId: Long?) = Unit
    override suspend fun setItemUnit(id: Long, unit: ItemUnit) = Unit
    override suspend fun setItemNutrition(id: Long, supermarketId: Long?, product: NutritionProduct?) = Unit
    override suspend fun setItemPrice(id: Long, supermarketId: Long, price: ItemPrice?) = Unit
    override suspend fun setStoreLink(id: Long, supermarketId: Long, product: StoreProduct?) = Unit
    override suspend fun setStorePrice(id: Long, supermarketId: Long, price: ItemPrice) = Unit
    override suspend fun setStoreNutrition(id: Long, supermarketId: Long, product: NutritionProduct) = Unit
    override suspend fun deleteItem(id: Long) = Unit
}

private class FakeReminderSettingsRepository(var settings: NotificationSettings) : ReminderSettingsRepository {
    var notified: Set<String> = emptySet()

    override fun getNotificationSettings(): Flow<NotificationSettings> = flowOf(settings)
    override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setNotificationPurchaseCount(count: Int) = Unit
    var muted: Set<Long> = emptySet()
    override fun getMutedReminderItems(): Flow<Set<Long>> = flow { emit(muted) }
    override suspend fun setReminderItemMuted(itemId: Long, muted: Boolean) = Unit
    override suspend fun unmuteAllReminderItems() = Unit
    override suspend fun getNotifiedReminders(): Set<String> = notified
    override suspend fun setNotifiedReminders(keys: Set<String>) {
        notified = keys
    }
}

class TakeDueRemindersUseCaseTest {

    private val oats = Item(id = 1, name = "Avena")
    private val items = FakeItemRepository(listOf(oats))
    private val settings = FakeReminderSettingsRepository(NotificationSettings(enabled = true, purchaseCount = 5))
    private val clock = FakeClock()
    private var today: Long
        get() = clock.millis / DAY
        set(day) {
            clock.millis = day * DAY
        }
    private val takeDueReminders = TakeDueRemindersUseCase(items, settings, clock)

    init {
        // Bought every two weeks: due again on day 42.
        items.buy(1, 0)
        items.buy(1, 14)
        items.buy(1, 28)
    }

    @Test
    fun `nothing is due before the expected purchase date`() = runTest {
        today = 41

        assertTrue(takeDueReminders().isEmpty())
    }

    @Test
    fun `a due item is notified once`() = runTest {
        today = 42
        assertEquals(listOf(1L), takeDueReminders().map { it.itemId })

        today = 43
        assertTrue(takeDueReminders().isEmpty())
    }

    @Test
    fun `a muted item is not notified until it is unmuted`() = runTest {
        settings.muted = setOf(1L)
        today = 42
        assertTrue(takeDueReminders().isEmpty())

        settings.muted = emptySet()
        today = 43
        assertEquals(listOf(1L), takeDueReminders().map { it.itemId })
    }

    @Test
    fun `muting an item after its reminder doesn't show it again when unmuted`() = runTest {
        today = 42
        takeDueReminders()
        settings.muted = setOf(1L)
        takeDueReminders()

        settings.muted = emptySet()
        assertTrue(takeDueReminders().isEmpty())
    }

    @Test
    fun `an item bought before its date is not notified`() = runTest {
        today = 40
        items.buy(1, 40)

        today = 42
        assertTrue(takeDueReminders().isEmpty())
    }

    @Test
    fun `buying again after a reminder starts a new one`() = runTest {
        today = 42
        takeDueReminders()
        items.buy(1, 42)

        // Last 4 purchases at 0, 14, 28, 42: due on day 56.
        today = 55
        assertTrue(takeDueReminders().isEmpty())
        today = 56
        assertEquals(listOf(1L), takeDueReminders().map { it.itemId })
        assertEquals(setOf("1:${42 * DAY}"), settings.notified)
    }

    @Test
    fun `nothing is notified while reminders are off`() = runTest {
        settings.settings = NotificationSettings(enabled = false)
        today = 50

        assertTrue(takeDueReminders().isEmpty())
    }
}
