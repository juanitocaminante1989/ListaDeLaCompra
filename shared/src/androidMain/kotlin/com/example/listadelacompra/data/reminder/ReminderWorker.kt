package com.example.listadelacompra.data.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.listadelacompra.domain.model.PurchaseReminder
import com.example.listadelacompra.domain.usecase.reminder.TakeDueRemindersUseCase
import com.example.listadelacompra.resources.Res
import com.example.listadelacompra.resources.reminder_channel_description
import com.example.listadelacompra.resources.reminder_channel_name
import com.example.listadelacompra.resources.reminder_notification_text
import com.example.listadelacompra.resources.reminder_notification_title
import com.example.listadelacompra.shared.R
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.math.roundToInt

/** Posts one notification per item that is due to be bought again; see [TakeDueRemindersUseCase]. */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val takeDueReminders: TakeDueRemindersUseCase by inject()

    override suspend fun doWork(): Result {
        // Nothing can be shown without the permission, so the reminders wait for a later check.
        if (!canNotify()) return Result.success()
        val reminders = takeDueReminders()
        if (reminders.isEmpty()) return Result.success()

        createChannel()
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        reminders.forEach { reminder ->
            notificationManager.notify(reminder.itemId.toInt(), buildNotification(reminder))
        }
        return Result.success()
    }

    private fun canNotify(): Boolean =
        NotificationManagerCompat.from(applicationContext).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED)

    private suspend fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(Res.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = getString(Res.string.reminder_channel_description) }
        applicationContext.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private suspend fun buildNotification(reminder: PurchaseReminder) =
        NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle(getString(Res.string.reminder_notification_title, reminder.itemName))
            .setContentText(getPluralString(Res.plurals.reminder_notification_text, reminder.days, reminder.days))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .setGroup(GROUP_KEY)
            .build()

    private fun openAppIntent(): PendingIntent? {
        val intent = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)
            ?: return null
        return PendingIntent.getActivity(applicationContext, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    /** How often the item is bought, in whole days (at least one). */
    private val PurchaseReminder.days: Int
        get() = (intervalMillis / DAY_MILLIS.toDouble()).roundToInt().coerceAtLeast(1)

    private companion object {
        const val CHANNEL_ID = "purchase_reminders"
        const val GROUP_KEY = "com.example.listadelacompra.PURCHASE_REMINDERS"
        const val DAY_MILLIS = 24L * 60 * 60 * 1000
    }
}
