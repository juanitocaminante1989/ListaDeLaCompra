package com.example.listadelacompra.domain.reminder

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.model.PurchaseReminder
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

/** Hour of the day, in local time, at which reminders are shown. */
const val REMINDER_HOUR = 10

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

/**
 * When each item is due again, from the average time between its last [purchaseCount] purchases.
 * Items with fewer than two purchases, or whose purchases are all at the same moment, get none.
 */
fun purchaseReminders(items: List<Item>, purchases: List<Purchase>, purchaseCount: Int): List<PurchaseReminder> {
    val count = purchaseCount.coerceAtLeast(2)
    val purchaseTimesByItem = purchases.groupBy({ it.itemId }, { it.purchasedAt })
    return items.mapNotNull { item ->
        val recent = purchaseTimesByItem[item.id].orEmpty().sortedDescending().take(count)
        if (recent.size < 2) return@mapNotNull null
        val last = recent.first()
        val interval = (last - recent.last()) / (recent.size - 1)
        if (interval <= 0) return@mapNotNull null
        PurchaseReminder(
            itemId = item.id,
            itemName = item.name,
            lastPurchaseAt = last,
            intervalMillis = interval,
            dueAt = last + interval
        )
    }
}

/**
 * Identifies the reminder for one purchase, as saved among the notified ones: each reminder is
 * notified once, and a new purchase starts a new key.
 */
val PurchaseReminder.notificationKey: String get() = "$itemId:$lastPurchaseAt"

/** How often the item is bought, in whole days (at least one). */
val PurchaseReminder.intervalDays: Int
    get() = (intervalMillis / DAY_MILLIS.toDouble()).roundToInt().coerceAtLeast(1)

/**
 * When a reminder due at [dueAt] is shown: at the first [REMINDER_HOUR] o'clock at or after it,
 * or after [now] if that time is already past (epoch millis).
 */
fun reminderTime(dueAt: Long, now: Long, timeZone: TimeZone): Long {
    val from = Instant.fromEpochMilliseconds(maxOf(dueAt, now))
    val date = from.toLocalDateTime(timeZone).date
    val sameDay = date.atReminderHour(timeZone)
    val time = if (sameDay >= from) sameDay else date.plus(1, DateTimeUnit.DAY).atReminderHour(timeZone)
    return time.toEpochMilliseconds()
}

private fun LocalDate.atReminderHour(timeZone: TimeZone): Instant =
    LocalDateTime(this, LocalTime(REMINDER_HOUR, 0)).toInstant(timeZone)
