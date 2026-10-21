package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.model.PurchaseReminder
import com.example.listadelacompra.domain.reminder.purchaseReminders
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Every item's current reminder, the soonest due first, updated as the items, their purchases or
 * the number of purchases they are computed from change. It doesn't check whether reminders are on.
 */
class ObserveUpcomingRemindersUseCase(
    private val itemRepository: ItemRepository,
    private val settingsRepository: ReminderSettingsRepository
) {
    operator fun invoke(): Flow<List<PurchaseReminder>> = combine(
        itemRepository.getItems(),
        itemRepository.observeAllPurchases(),
        settingsRepository.getNotificationSettings().map { it.purchaseCount }.distinctUntilChanged()
    ) { items, purchases, purchaseCount ->
        purchaseReminders(items, purchases, purchaseCount).sortedBy { it.dueAt }
    }.distinctUntilChanged()
}
