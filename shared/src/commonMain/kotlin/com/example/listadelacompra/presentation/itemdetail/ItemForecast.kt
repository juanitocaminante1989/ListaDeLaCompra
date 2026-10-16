package com.example.listadelacompra.presentation.itemdetail

import com.example.listadelacompra.domain.model.PurchaseReminder
import kotlin.math.roundToInt

private const val DAY_MILLIS = 24L * 60 * 60 * 1000
private const val WEEK_MILLIS = 7 * DAY_MILLIS

/** How many weeks back the purchase strip of the item detail covers. */
const val PURCHASE_WEEKS = 8

/**
 * When the item is due again, as seen at a moment: in [daysLeft] days (0 today, negative when
 * overdue), bought every [intervalDays] days, and [elapsed] of that interval gone (0 to 1).
 */
data class ItemForecast(val daysLeft: Int, val intervalDays: Int, val elapsed: Float)

/** The [reminder] as seen at [now] (epoch millis), in whole days. */
fun itemForecast(reminder: PurchaseReminder, now: Long): ItemForecast {
    val untilDue = reminder.dueAt - now
    // Partial days round up while it's still ahead, so "in 1 day" lasts until it is due.
    val daysLeft = if (untilDue >= 0) ((untilDue + DAY_MILLIS - 1) / DAY_MILLIS).toInt() else -((-untilDue) / DAY_MILLIS).toInt()
    val elapsed = ((now - reminder.lastPurchaseAt).toFloat() / reminder.intervalMillis).coerceIn(0f, 1f)
    val intervalDays = (reminder.intervalMillis.toDouble() / DAY_MILLIS).roundToInt().coerceAtLeast(1)
    return ItemForecast(daysLeft, intervalDays, elapsed)
}

/**
 * How many of [purchaseTimes] (epoch millis) fall in each of the last [weeks] weeks up to [now],
 * the oldest week first.
 */
fun weeklyPurchaseCounts(purchaseTimes: List<Long>, now: Long, weeks: Int = PURCHASE_WEEKS): List<Int> {
    val counts = IntArray(weeks)
    purchaseTimes.forEach { time ->
        val weeksAgo = ((now - time) / WEEK_MILLIS).toInt()
        if (time <= now && weeksAgo < weeks) counts[weeks - 1 - weeksAgo]++
    }
    return counts.toList()
}
