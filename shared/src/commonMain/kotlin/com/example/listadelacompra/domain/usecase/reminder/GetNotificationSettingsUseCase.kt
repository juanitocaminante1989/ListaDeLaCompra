package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class GetNotificationSettingsUseCase(
    private val repository: SettingsRepository
) {
    operator fun invoke(): Flow<NotificationSettings> = repository.getNotificationSettings()
}
