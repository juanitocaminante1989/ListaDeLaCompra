package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.item.boughtItemIds
import com.example.listadelacompra.domain.model.RestockItem
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** How many items the restock section shows. */
const val RESTOCK_LIMIT = 10

/**
 * The [limit] items due again the soonest, computed like the purchase reminders (overdue ones
 * first), each with the lists where it is already pending. Items marked as bought in some list come
 * after the rest while they stay marked, flagged [RestockItem.isBought]; the reminders don't tell
 * them apart. Updated as items, purchases or lists change.
 */
class GetRestockItemsUseCase(
    private val observeUpcomingReminders: ObserveUpcomingRemindersUseCase,
    private val getAllShoppingItems: GetAllShoppingItemsUseCase
) {
    operator fun invoke(limit: Int = RESTOCK_LIMIT): Flow<List<RestockItem>> = combine(
        observeUpcomingReminders(),
        getAllShoppingItems()
    ) { reminders, shoppingItems ->
        // Bought in one list counts as bought in all of them (shared state), so the rest are pending.
        val bought = shoppingItems.boughtItemIds()
        val pendingListIds = shoppingItems
            .filterNot { it.isChecked }
            .groupBy({ it.id }, { it.listId })
        // Stable sort: each group keeps the soonest-due-first order of the reminders.
        reminders.sortedBy { it.itemId in bought }.take(limit).map { reminder ->
            RestockItem(
                reminder = reminder,
                pendingListIds = pendingListIds[reminder.itemId].orEmpty().toSet(),
                isBought = reminder.itemId in bought
            )
        }
    }.distinctUntilChanged()
}
