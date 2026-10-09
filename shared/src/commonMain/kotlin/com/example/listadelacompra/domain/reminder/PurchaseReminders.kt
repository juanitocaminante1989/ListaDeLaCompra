package com.example.listadelacompra.domain.reminder

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.model.PurchaseReminder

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
