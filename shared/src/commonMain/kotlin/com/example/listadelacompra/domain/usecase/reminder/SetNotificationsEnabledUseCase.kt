package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.reminder.ReminderScheduler
import com.example.listadelacompra.domain.repository.SettingsRepository

/** Saves the choice and starts or stops the periodic check for due reminders. */
class SetNotificationsEnabledUseCase(
    private val repository: SettingsRepository,
    private val scheduler: ReminderScheduler
) {
    suspend operator fun invoke(enabled: Boolean) {
        repository.setNotificationsEnabled(enabled)
        if (enabled) scheduler.schedule() else scheduler.cancel()
    }
}
