package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.NotificationSettings
import kotlinx.coroutines.flow.Flow

/** The purchase reminders: whether they are on, and which were already notified. */
interface ReminderSettingsRepository {
    fun getNotificationSettings(): Flow<NotificationSettings>
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setNotificationPurchaseCount(count: Int)

    /**
     * Reminders already notified, as `itemId:lastPurchaseAt` keys: each is notified once per
     * purchase, and a new purchase starts a new key.
     */
    suspend fun getNotifiedReminders(): Set<String>
    suspend fun setNotifiedReminders(keys: Set<String>)
}
