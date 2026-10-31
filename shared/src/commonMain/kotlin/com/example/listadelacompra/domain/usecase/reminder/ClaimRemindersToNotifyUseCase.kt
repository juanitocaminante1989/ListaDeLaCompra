package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.model.PurchaseReminder
import com.example.listadelacompra.domain.reminder.notificationKey
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository

/**
 * For platforms that hand each notification to the system in advance (iOS): picks, out of the
 * current [reminders] (soonest first), the ones to have scheduled, at most [limit], and records
 * them as notified so each is scheduled once.
 *
 * [pendingKeys] are the reminders still scheduled and not shown yet: they are picked again, so
 * their time follows the current data, and lose their notified mark if they aren't. The rest of
 * the notified ones were already shown.
 *
 * Reminders of the [mutedItemIds] aren't picked: a pending one is dropped like any other not
 * picked, and one already shown keeps its mark, so it isn't shown again if the item is unmuted.
 */
class ClaimRemindersToNotifyUseCase(
    private val settingsRepository: ReminderSettingsRepository
) {
    suspend operator fun invoke(
        reminders: List<PurchaseReminder>,
        pendingKeys: Set<String>,
        limit: Int,
        mutedItemIds: Set<Long> = emptySet()
    ): List<PurchaseReminder> {
        val notified = settingsRepository.getNotifiedReminders()
        val claimed = reminders
            .filter { it.itemId !in mutedItemIds }
            .filter { it.notificationKey !in notified || it.notificationKey in pendingKeys }
            .take(limit)

        // Keys of older purchases can't come back, so only the current ones are kept.
        val currentKeys = reminders.mapTo(mutableSetOf()) { it.notificationKey }
        settingsRepository.setNotifiedReminders(
            (notified intersect currentKeys) - pendingKeys + claimed.map { it.notificationKey }
        )
        return claimed
    }
}
