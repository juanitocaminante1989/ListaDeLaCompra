package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.reminder.ReminderScheduler
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import kotlinx.coroutines.flow.first

/**
 * Makes the periodic check match the saved setting, e.g. on launch after the app's data was
 * restored, so it doesn't depend on the user toggling the setting again.
 */
class SyncReminderScheduleUseCase(
    private val repository: ReminderSettingsRepository,
    private val scheduler: ReminderScheduler
) {
    suspend operator fun invoke() {
        if (repository.getNotificationSettings().first().enabled) scheduler.schedule() else scheduler.cancel()
    }
}
