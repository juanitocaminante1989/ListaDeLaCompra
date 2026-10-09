package com.example.listadelacompra.domain.model

/**
 * The item [itemId] is usually bought every [intervalMillis], so it's due again at [dueAt] (epoch
 * millis): [lastPurchaseAt] plus that interval. A new purchase moves [dueAt] forward.
 */
data class PurchaseReminder(
    val itemId: Long,
    val itemName: String,
    val lastPurchaseAt: Long,
    val intervalMillis: Long,
    val dueAt: Long
)

/** Notification preferences: reminders are on or off, and computed from the last [purchaseCount] purchases. */
data class NotificationSettings(
    val enabled: Boolean = false,
    val purchaseCount: Int = DEFAULT_PURCHASE_COUNT
) {
    companion object {
        /** At least two purchases are needed to know how often an item is bought. */
        const val MIN_PURCHASE_COUNT = 2
        const val MAX_PURCHASE_COUNT = 50
        const val DEFAULT_PURCHASE_COUNT = 5
    }
}
