package com.example.listadelacompra.data.reminder

import com.example.listadelacompra.domain.reminder.ReminderScheduler

/** Purchase reminders aren't available on iOS yet; the settings don't offer them there. */
class NoOpReminderScheduler : ReminderScheduler {
    override fun schedule() = Unit
    override fun cancel() = Unit
}
