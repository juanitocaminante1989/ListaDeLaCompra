package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.model.PurchaseReminder
import com.example.listadelacompra.domain.reminder.purchaseReminders
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * When the item [itemId] is due to be bought again, worked out as for the purchase reminders
 * (whether they are on or not); null while it hasn't been bought often enough to tell.
 */
class GetItemReminderUseCase(
    private val itemRepository: ItemRepository,
    private val settingsRepository: ReminderSettingsRepository
) {
    operator fun invoke(itemId: Long): Flow<PurchaseReminder?> = combine(
        itemRepository.getItems(),
        itemRepository.getPurchases(itemId),
        settingsRepository.getNotificationSettings()
    ) { items, purchases, settings ->
        val item = items.firstOrNull { it.id == itemId } ?: return@combine null
        purchaseReminders(listOf(item), purchases, settings.purchaseCount).firstOrNull()
    }
}
