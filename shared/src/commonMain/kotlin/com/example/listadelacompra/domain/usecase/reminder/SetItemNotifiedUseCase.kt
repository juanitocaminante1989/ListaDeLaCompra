package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.repository.ReminderSettingsRepository

/** Whether the item [itemId] is notified when it's due again; it is unless the user turns it off. */
class SetItemNotifiedUseCase(
    private val repository: ReminderSettingsRepository
) {
    suspend operator fun invoke(itemId: Long, notified: Boolean) {
        repository.setReminderItemMuted(itemId, muted = !notified)
    }
}
