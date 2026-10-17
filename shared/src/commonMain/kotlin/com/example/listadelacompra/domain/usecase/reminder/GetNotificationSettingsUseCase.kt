package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import kotlinx.coroutines.flow.Flow

/** Whether purchase reminders are on and how many purchases they are computed from. */
class GetNotificationSettingsUseCase(
    private val repository: ReminderSettingsRepository
) {
    operator fun invoke(): Flow<NotificationSettings> = repository.getNotificationSettings()
}
