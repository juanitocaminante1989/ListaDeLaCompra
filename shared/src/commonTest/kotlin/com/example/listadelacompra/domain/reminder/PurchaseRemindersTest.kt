package com.example.listadelacompra.domain.reminder

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.Purchase
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DAY = 24L * 60 * 60 * 1000
private const val HOUR = 60L * 60 * 1000

class PurchaseRemindersTest {

    private val oats = Item(id = 1, name = "Avena")

    private fun purchases(itemId: Long, vararg days: Long) =
        days.mapIndexed { index, day -> Purchase(id = index.toLong(), itemId = itemId, listId = null, purchasedAt = day * DAY) }

    @Test
    fun `item bought every two weeks is due two weeks after its last purchase`() {
        val reminders = purchaseReminders(listOf(oats), purchases(1, 0, 14, 28), purchaseCount = 5)

        val reminder = reminders.single()
        assertEquals(14 * DAY, reminder.intervalMillis)
        assertEquals(28 * DAY, reminder.lastPurchaseAt)
        assertEquals(42 * DAY, reminder.dueAt)
        assertEquals("Avena", reminder.itemName)
    }

    @Test
    fun `only the latest purchases are used`() {
        // Bought every 30 days at first, then every 10: with 3 purchases only the recent pace counts.
        val reminders = purchaseReminders(listOf(oats), purchases(1, 0, 30, 60, 70, 80), purchaseCount = 3)

        assertEquals(10 * DAY, reminders.single().intervalMillis)
        assertEquals(90 * DAY, reminders.single().dueAt)
    }

    @Test
    fun `interval is the average between the purchases used`() {
        val reminders = purchaseReminders(listOf(oats), purchases(1, 0, 10, 30), purchaseCount = 3)

        assertEquals(15 * DAY, reminders.single().intervalMillis)
    }

    @Test
    fun `purchases are used whatever their order`() {
        val reminders = purchaseReminders(listOf(oats), purchases(1, 28, 0, 14), purchaseCount = 5)

        assertEquals(42 * DAY, reminders.single().dueAt)
    }

    @Test
    fun `items with fewer than two purchases get no reminder`() {
        val milk = Item(id = 2, name = "Leche")

        val reminders = purchaseReminders(listOf(oats, milk), purchases(1, 5), purchaseCount = 5)

        assertTrue(reminders.isEmpty())
    }

    @Test
    fun `purchases all at the same moment give no reminder`() {
        val reminders = purchaseReminders(listOf(oats), purchases(1, 3, 3), purchaseCount = 5)

        assertTrue(reminders.isEmpty())
    }

    @Test
    fun `a count below two still uses two purchases`() {
        val reminders = purchaseReminders(listOf(oats), purchases(1, 0, 7), purchaseCount = 1)

        assertEquals(7 * DAY, reminders.single().intervalMillis)
    }

    @Test
    fun `a reminder is shown at the reminder hour of its due day`() {
        assertEquals(3 * DAY + REMINDER_HOUR * HOUR, reminderTime(dueAt = 3 * DAY, now = 0, TimeZone.UTC))
    }

    @Test
    fun `a reminder due after the reminder hour waits for the next day`() {
        val dueAt = 3 * DAY + (REMINDER_HOUR + 1) * HOUR

        assertEquals(4 * DAY + REMINDER_HOUR * HOUR, reminderTime(dueAt, now = 0, TimeZone.UTC))
    }

    @Test
    fun `a reminder already due is shown at the next reminder hour from now`() {
        val now = 10 * DAY + (REMINDER_HOUR + 2) * HOUR

        assertEquals(11 * DAY + REMINDER_HOUR * HOUR, reminderTime(dueAt = 3 * DAY, now, TimeZone.UTC))
    }
}
