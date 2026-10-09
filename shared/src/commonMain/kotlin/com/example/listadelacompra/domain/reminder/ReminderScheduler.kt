package com.example.listadelacompra.domain.reminder

/**
 * Runs the periodic check that notifies the due reminders, on each platform's own background
 * mechanism. Calling [schedule] again while scheduled keeps the existing schedule.
 */
interface ReminderScheduler {
    fun schedule()
    fun cancel()
}
