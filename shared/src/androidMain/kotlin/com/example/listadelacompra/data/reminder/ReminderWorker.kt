package com.example.listadelacompra.data.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.listadelacompra.domain.usecase.reminder.TakeDueRemindersUseCase
import com.example.listadelacompra.presentation.notification.ReminderNotifier
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Notifies the items that are due to be bought again; see [TakeDueRemindersUseCase].
 *
 * WorkManager saves this class's name with the scheduled work, so it must keep its name and package.
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val takeDueReminders: TakeDueRemindersUseCase by inject()
    private val notifier: ReminderNotifier by inject()

    override suspend fun doWork(): Result {
        // Nothing can be shown without the permission, so the reminders wait for a later check.
        if (!notifier.canNotify()) return Result.success()
        notifier.show(takeDueReminders())
        return Result.success()
    }
}
