package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.SettingsRepository
import com.example.listadelacompra.domain.usecase.reminder.TakeDueRemindersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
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
    override suspend fun findItemIdsByName(name: String): List<Long> = emptyList()
    override suspend fun addPurchase(itemId: Long, listId: Long, purchasedAt: Long) = Unit
    override suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) = 0L
    override suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) = Unit
    override suspend fun updateItemDetails(id: Long, name: String, unit: ItemUnit, categoryId: Long?) = Unit
    override suspend fun setItemUnit(id: Long, unit: ItemUnit) = Unit
    override suspend fun deleteItem(id: Long) = Unit
}

private class FakeReminderSettingsRepository(var settings: NotificationSettings) : SettingsRepository {
    var notified: Set<String> = emptySet()

    override fun getNotificationSettings(): Flow<NotificationSettings> = flowOf(settings)
    override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setNotificationPurchaseCount(count: Int) = Unit
    override suspend fun getNotifiedReminders(): Set<String> = notified
    override suspend fun setNotifiedReminders(keys: Set<String>) {
        notified = keys
    }

    override fun getThemeMode(): Flow<ThemeMode> = emptyFlow()
    override suspend fun setThemeMode(themeMode: ThemeMode) = Unit
    override fun getItemsViewMode(): Flow<ViewMode> = emptyFlow()
    override suspend fun setItemsViewMode(viewMode: ViewMode) = Unit
    override fun getLanguage(): StateFlow<AppLanguage> = MutableStateFlow(AppLanguage.SPANISH)
    override fun setLanguage(language: AppLanguage) = Unit
    override fun getReferenceListId(): Flow<Long?> = emptyFlow()
    override suspend fun setReferenceListId(id: Long) = Unit
    override suspend fun isInitialDataLoaded() = true
    override suspend fun setInitialDataLoaded() = Unit
}

class TakeDueRemindersUseCaseTest {

    private val oats = Item(id = 1, name = "Avena")
    private val items = FakeItemRepository(listOf(oats))
    private val settings = FakeReminderSettingsRepository(NotificationSettings(enabled = true, purchaseCount = 5))
    private var today = 0L
    private val takeDueReminders = TakeDueRemindersUseCase(items, settings) { today * DAY }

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
