package com.example.listadelacompra.domain.reminder

/**
 * Gets the due reminders notified, each platform its own way: Android with a periodic check in the
 * background, iOS by scheduling the notifications in advance and keeping them up to date with the
 * data. Calling [schedule] again while scheduled keeps the existing schedule.
 */
interface ReminderScheduler {
    fun schedule()
    fun cancel()
}
