package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.reminder.ReminderScheduler
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository

/** Saves the choice and starts or stops the periodic check for due reminders. */
class SetNotificationsEnabledUseCase(
    private val repository: ReminderSettingsRepository,
    private val scheduler: ReminderScheduler
) {
    suspend operator fun invoke(enabled: Boolean) {
        repository.setNotificationsEnabled(enabled)
        if (enabled) scheduler.schedule() else scheduler.cancel()
    }
}
