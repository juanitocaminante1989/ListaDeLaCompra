package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.model.PurchaseReminder
import com.example.listadelacompra.domain.reminder.notificationKey
import com.example.listadelacompra.domain.reminder.purchaseReminders
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * The reminders that are due and weren't notified yet, recorded as notified so each is shown once.
 * An item bought again before its reminder is due gets a later due date, so it isn't notified;
 * after being notified, the next reminder comes only once it's bought again and that one is due.
 * Items the user muted aren't notified; their reminders are left as they are, so an item that is
 * notified again doesn't repeat one it already showed.
 */
class TakeDueRemindersUseCase(
    private val itemRepository: ItemRepository,
    private val settingsRepository: ReminderSettingsRepository,
    private val clock: Clock
) {
    suspend operator fun invoke(): List<PurchaseReminder> {
        val settings = settingsRepository.getNotificationSettings().first()
        if (!settings.enabled) return emptyList()

        val reminders = purchaseReminders(
            items = itemRepository.getItems().first(),
            purchases = itemRepository.getAllPurchases(),
            purchaseCount = settings.purchaseCount
        )
        val muted = settingsRepository.getMutedReminderItems().first()
        val notified = settingsRepository.getNotifiedReminders()
        val currentTime = clock.now().toEpochMilliseconds()
        val due = reminders.filter {
            it.itemId !in muted && it.dueAt <= currentTime && it.notificationKey !in notified
        }

        // Keys of older purchases can't come back, so only the current ones are kept.
        val currentKeys = reminders.mapTo(mutableSetOf()) { it.notificationKey }
        settingsRepository.setNotifiedReminders((notified intersect currentKeys) + due.map { it.notificationKey })
        return due
    }
}
