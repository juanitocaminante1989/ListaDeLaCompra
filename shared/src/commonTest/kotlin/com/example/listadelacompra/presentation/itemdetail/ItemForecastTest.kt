package com.example.listadelacompra.presentation.itemdetail

import com.example.listadelacompra.domain.model.PurchaseReminder
import kotlin.test.Test
import kotlin.test.assertEquals

class ItemForecastTest {

    private val day = 24L * 60 * 60 * 1000

    private fun reminder(lastPurchaseAt: Long, intervalDays: Int) = PurchaseReminder(
        itemId = 1,
        itemName = "Leche",
        lastPurchaseAt = lastPurchaseAt,
        intervalMillis = intervalDays * day,
        dueAt = lastPurchaseAt + intervalDays * day
    )

    @Test
    fun `days left round up until the item is due`() {
        val forecast = itemForecast(reminder(lastPurchaseAt = 0, intervalDays = 6), now = 4 * day - 1)

        assertEquals(3, forecast.daysLeft)
        assertEquals(6, forecast.intervalDays)
    }

    @Test
    fun `it is due today on the day and overdue afterwards`() {
        assertEquals(0, itemForecast(reminder(0, 6), now = 6 * day).daysLeft)
        assertEquals(-2, itemForecast(reminder(0, 6), now = 8 * day + 1).daysLeft)
    }

    @Test
    fun `the elapsed part of the interval stays between 0 and 1`() {
        assertEquals(0.5f, itemForecast(reminder(0, 6), now = 3 * day).elapsed)
        assertEquals(1f, itemForecast(reminder(0, 6), now = 20 * day).elapsed)
    }

    @Test
    fun `purchases are counted by week, oldest week first, ignoring older ones`() {
        val now = 100 * day
        val times = listOf(now, now - day, now - 8 * day, now - 55 * day, now - 60 * day)

        assertEquals(listOf(1, 0, 0, 0, 0, 0, 1, 2), weeklyPurchaseCounts(times, now))
    }
}
