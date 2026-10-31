package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.PurchaseReminder
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import com.example.listadelacompra.domain.usecase.reminder.ClaimRemindersToNotifyUseCase
import com.example.listadelacompra.domain.usecase.reminder.ReleasePendingRemindersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class FakeNotifiedReminders : ReminderSettingsRepository {
    var notified: Set<String> = emptySet()

    override fun getNotificationSettings(): Flow<NotificationSettings> = flowOf(NotificationSettings(enabled = true))
    override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setNotificationPurchaseCount(count: Int) = Unit
    override fun getMutedReminderItems(): Flow<Set<Long>> = flowOf(emptySet())
    override suspend fun setReminderItemMuted(itemId: Long, muted: Boolean) = Unit
    override suspend fun unmuteAllReminderItems() = Unit
    override suspend fun getNotifiedReminders(): Set<String> = notified
    override suspend fun setNotifiedReminders(keys: Set<String>) {
        notified = keys
    }
}

class ClaimRemindersToNotifyUseCaseTest {

    private val settings = FakeNotifiedReminders()
    private val claim = ClaimRemindersToNotifyUseCase(settings)
    private val release = ReleasePendingRemindersUseCase(settings)

    private fun reminder(itemId: Long, lastPurchaseAt: Long = 0) = PurchaseReminder(
        itemId = itemId,
        itemName = "Item $itemId",
        lastPurchaseAt = lastPurchaseAt,
        intervalMillis = 10,
        dueAt = lastPurchaseAt + 10
    )

    @Test
    fun `new reminders are claimed and marked as notified`() = runTest {
        val claimed = claim(listOf(reminder(1), reminder(2)), pendingKeys = emptySet(), limit = 10)

        assertEquals(listOf(1L, 2L), claimed.map { it.itemId })
        assertEquals(setOf("1:0", "2:0"), settings.notified)
    }

    @Test
    fun `a reminder already shown is not claimed again`() = runTest {
        claim(listOf(reminder(1)), pendingKeys = emptySet(), limit = 10)

        // No longer pending: the system showed it.
        assertTrue(claim(listOf(reminder(1)), pendingKeys = emptySet(), limit = 10).isEmpty())
        assertEquals(setOf("1:0"), settings.notified)
    }

    @Test
    fun `a muted item's pending reminder is dropped and comes back when unmuted`() = runTest {
        claim(listOf(reminder(1), reminder(2)), pendingKeys = emptySet(), limit = 10)

        val claimed = claim(listOf(reminder(1), reminder(2)), pendingKeys = setOf("1:0", "2:0"), limit = 10, mutedItemIds = setOf(1L))

        assertEquals(listOf(2L), claimed.map { it.itemId })
        assertEquals(setOf("2:0"), settings.notified)
        assertEquals(listOf(1L), claim(listOf(reminder(1)), pendingKeys = emptySet(), limit = 10).map { it.itemId })
    }

    @Test
    fun `a muted item's reminder already shown keeps its mark`() = runTest {
        claim(listOf(reminder(1)), pendingKeys = emptySet(), limit = 10)

        claim(listOf(reminder(1)), pendingKeys = emptySet(), limit = 10, mutedItemIds = setOf(1L))

        assertEquals(setOf("1:0"), settings.notified)
        assertTrue(claim(listOf(reminder(1)), pendingKeys = emptySet(), limit = 10).isEmpty())
    }

    @Test
    fun `a pending reminder is claimed again`() = runTest {
        claim(listOf(reminder(1)), pendingKeys = emptySet(), limit = 10)

        assertEquals(listOf(1L), claim(listOf(reminder(1)), pendingKeys = setOf("1:0"), limit = 10).map { it.itemId })
    }

    @Test
    fun `buying again replaces the reminder`() = runTest {
        claim(listOf(reminder(1)), pendingKeys = emptySet(), limit = 10)

        val claimed = claim(listOf(reminder(1, lastPurchaseAt = 5)), pendingKeys = setOf("1:0"), limit = 10)

        assertEquals(listOf(5L), claimed.map { it.lastPurchaseAt })
        assertEquals(setOf("1:5"), settings.notified)
    }

    @Test
    fun `reminders over the limit wait and pending ones left out lose their mark`() = runTest {
        claim(listOf(reminder(1), reminder(2)), pendingKeys = emptySet(), limit = 10)

        val claimed = claim(listOf(reminder(1), reminder(2)), pendingKeys = setOf("1:0", "2:0"), limit = 1)

        assertEquals(listOf(1L), claimed.map { it.itemId })
        assertEquals(setOf("1:0"), settings.notified)
    }

    @Test
    fun `released reminders are notified later`() = runTest {
        claim(listOf(reminder(1), reminder(2)), pendingKeys = emptySet(), limit = 10)

        release(setOf("2:0"))

        assertEquals(setOf("1:0"), settings.notified)
    }
}
