package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository

/** Saves how many purchases reminders are computed from, kept within the allowed range. */
class SetNotificationPurchaseCountUseCase(
    private val repository: ReminderSettingsRepository
) {
    suspend operator fun invoke(count: Int) = repository.setNotificationPurchaseCount(
        count.coerceIn(NotificationSettings.MIN_PURCHASE_COUNT, NotificationSettings.MAX_PURCHASE_COUNT)
    )
}
