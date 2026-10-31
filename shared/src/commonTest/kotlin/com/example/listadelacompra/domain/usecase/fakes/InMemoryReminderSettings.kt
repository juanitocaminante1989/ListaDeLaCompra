package com.example.listadelacompra.domain.usecase.fakes

import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Reminder settings kept in memory, observable like the DataStore ones. */
class InMemoryReminderSettings(settings: NotificationSettings = NotificationSettings()) : ReminderSettingsRepository {
    val settings = MutableStateFlow(settings)
    val muted = MutableStateFlow<Set<Long>>(emptySet())
    var notified: Set<String> = emptySet()

    override fun getNotificationSettings(): Flow<NotificationSettings> = settings
    override suspend fun setNotificationsEnabled(enabled: Boolean) = settings.update { it.copy(enabled = enabled) }
    override suspend fun setNotificationPurchaseCount(count: Int) = settings.update { it.copy(purchaseCount = count) }
    override suspend fun getNotifiedReminders(): Set<String> = notified
    override suspend fun setNotifiedReminders(keys: Set<String>) {
        notified = keys
    }

    override fun getMutedReminderItems(): Flow<Set<Long>> = muted
    override suspend fun setReminderItemMuted(itemId: Long, muted: Boolean) =
        this.muted.update { if (muted) it + itemId else it - itemId }

    override suspend fun unmuteAllReminderItems() = muted.update { emptySet() }
}
