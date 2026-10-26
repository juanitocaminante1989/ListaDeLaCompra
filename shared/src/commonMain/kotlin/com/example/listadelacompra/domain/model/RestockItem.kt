package com.example.listadelacompra.domain.model

/**
 * An item due again soon, see [reminder], and the lists where it is still pending (not bought).
 * [isBought] when it is marked as bought in some list, so it isn't running out yet.
 */
data class RestockItem(val reminder: PurchaseReminder, val pendingListIds: Set<Long>, val isBought: Boolean = false)
