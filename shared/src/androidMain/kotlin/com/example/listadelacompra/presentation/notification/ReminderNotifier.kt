package com.example.listadelacompra.presentation.notification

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
import com.example.listadelacompra.domain.model.PurchaseReminder
import com.example.listadelacompra.resources.Res
import com.example.listadelacompra.resources.reminder_channel_description
import com.example.listadelacompra.resources.reminder_channel_name
import com.example.listadelacompra.resources.reminder_notification_text
import com.example.listadelacompra.resources.reminder_notification_title
import com.example.listadelacompra.shared.R
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import kotlin.math.roundToInt

/** Shows the purchase reminders as notifications: one per item, grouped in their own channel. */
class ReminderNotifier(private val context: Context) {

    /** Whether notifications are allowed for the app and, from Android 13 on, the permission was granted. */
    fun canNotify(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED)

    suspend fun show(reminders: List<PurchaseReminder>) {
        if (reminders.isEmpty()) return
        createChannel()
        val notificationManager = NotificationManagerCompat.from(context)
        reminders.forEach { reminder ->
            notificationManager.notify(reminder.itemId.toInt(), buildNotification(reminder))
        }
    }

    private suspend fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(Res.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = getString(Res.string.reminder_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private suspend fun buildNotification(reminder: PurchaseReminder) =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle(getString(Res.string.reminder_notification_title, reminder.itemName))
            .setContentText(getPluralString(Res.plurals.reminder_notification_text, reminder.days, reminder.days))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .setGroup(GROUP_KEY)
            .build()

    private fun openAppIntent(): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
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
