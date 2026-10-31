package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository

/**
 * Deletes an item, taking it out of every list, supermarket and recipe. It's also forgotten among
 * the items not to notify, so a new item that gets its id isn't muted.
 */
class DeleteItemUseCase(
    private val repository: ItemRepository,
    private val reminderSettings: ReminderSettingsRepository
) {
    suspend operator fun invoke(id: Long) {
        repository.deleteItem(id)
        reminderSettings.setReminderItemMuted(id, muted = false)
    }
}
