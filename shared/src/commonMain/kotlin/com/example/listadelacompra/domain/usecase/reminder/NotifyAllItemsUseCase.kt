package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.repository.ReminderSettingsRepository

/**
 * Has every item notified again. There's no opposite: not notifying any item is turning the
 * reminders off.
 */
class NotifyAllItemsUseCase(
    private val repository: ReminderSettingsRepository
) {
    suspend operator fun invoke() {
        repository.unmuteAllReminderItems()
    }
}
