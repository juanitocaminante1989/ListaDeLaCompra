package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.repository.ReminderSettingsRepository

/**
 * Undoes [ClaimRemindersToNotifyUseCase] for the reminders [pendingKeys] that were scheduled but
 * removed before being shown, e.g. when reminders are turned off, so they are notified later.
 */
class ReleasePendingRemindersUseCase(
    private val settingsRepository: ReminderSettingsRepository
) {
    suspend operator fun invoke(pendingKeys: Set<String>) {
        if (pendingKeys.isEmpty()) return
        settingsRepository.setNotifiedReminders(settingsRepository.getNotifiedReminders() - pendingKeys)
    }
}
