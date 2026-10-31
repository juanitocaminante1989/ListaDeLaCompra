package com.example.listadelacompra.data.reminder

import com.example.listadelacompra.domain.model.PurchaseReminder
import com.example.listadelacompra.domain.reminder.ReminderScheduler
import com.example.listadelacompra.domain.reminder.intervalDays
import com.example.listadelacompra.domain.reminder.notificationKey
import com.example.listadelacompra.domain.reminder.reminderTime
import com.example.listadelacompra.domain.usecase.reminder.ClaimRemindersToNotifyUseCase
import com.example.listadelacompra.domain.usecase.reminder.ObserveMutedReminderItemsUseCase
import com.example.listadelacompra.domain.usecase.reminder.ObserveUpcomingRemindersUseCase
import com.example.listadelacompra.domain.usecase.reminder.ReleasePendingRemindersUseCase
import com.example.listadelacompra.resources.Res
import com.example.listadelacompra.resources.reminder_notification_text
import com.example.listadelacompra.resources.reminder_notification_title
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

/**
 * iOS can't run a reliable daily check in the background, so each reminder is handed to the system
 * as a local notification for its time (see [reminderTime]). While on, they are scheduled again
 * whenever the items, their purchases, the settings or the muted items change, and each time the
 * app comes back to the foreground; buying or muting an item before its time removes its
 * notification.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class LocalNotificationReminderScheduler(
    private val observeUpcomingReminders: ObserveUpcomingRemindersUseCase,
    private val observeMutedReminderItems: ObserveMutedReminderItemsUseCase,
    private val claimRemindersToNotify: ClaimRemindersToNotifyUseCase,
    private val releasePendingReminders: ReleasePendingRemindersUseCase,
    private val clock: Clock
) : ReminderScheduler {

    private val center = UNUserNotificationCenter.currentNotificationCenter()

    // The center only holds its delegate weakly, so it is kept here.
    private val foregroundPresenter = ForegroundPresenter()

    /** Whether reminders are on; null until the first [schedule] or [cancel]. */
    private val enabled = MutableStateFlow<Boolean?>(null)

    init {
        center.delegate = foregroundPresenter
        // A single collector, so the changes are applied one at a time and in order.
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            enabled.filterNotNull()
                .flatMapLatest { on ->
                    if (on) {
                        // Waits for the data to settle, e.g. while a backup is imported.
                        combine(observeUpcomingReminders(), observeMutedReminderItems(), appForegrounds()) { reminders, muted, _ ->
                            reminders to muted
                        }
                            .debounce(SETTLE_TIME)
                    } else {
                        flowOf(null)
                    }
                }
                .collect { current -> if (current != null) reschedule(current.first, current.second) else removeAll() }
        }
    }

    override fun schedule() {
        enabled.value = true
    }

    override fun cancel() {
        enabled.value = false
    }

    private suspend fun reschedule(reminders: List<PurchaseReminder>, mutedItemIds: Set<Long>) {
        val pending = pendingKeys()
        val toNotify = claimRemindersToNotify(reminders, pending, MAX_PENDING, mutedItemIds)
        val stale = pending - toNotify.mapTo(mutableSetOf()) { it.notificationKey }
        if (stale.isNotEmpty()) center.removePendingNotificationRequestsWithIdentifiers(stale.map(::identifier))
        val now = clock.now().toEpochMilliseconds()
        // Adding a request with the same identifier replaces the pending one.
        toNotify.forEach { center.addNotificationRequest(request(it, now), withCompletionHandler = null) }
    }

    private suspend fun removeAll() {
        val pending = pendingKeys()
        center.removePendingNotificationRequestsWithIdentifiers(pending.map(::identifier))
        releasePendingReminders(pending)
    }

    private suspend fun request(reminder: PurchaseReminder, now: Long): UNNotificationRequest {
        val content = UNMutableNotificationContent().apply {
            setTitle(getString(Res.string.reminder_notification_title, reminder.itemName))
            setBody(getPluralString(Res.plurals.reminder_notification_text, reminder.intervalDays, reminder.intervalDays))
            setSound(UNNotificationSound.defaultSound())
            setThreadIdentifier(THREAD_ID)
        }
        val seconds = (reminderTime(reminder.dueAt, now, TimeZone.currentSystemDefault()) - now).milliseconds
            .inWholeSeconds.coerceAtLeast(1)
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds.toDouble(), repeats = false)
        return UNNotificationRequest.requestWithIdentifier(identifier(reminder.notificationKey), content, trigger)
    }

    /** Keys of this app's reminders that are scheduled and not shown yet. */
    private suspend fun pendingKeys(): Set<String> = suspendCancellableCoroutine { continuation ->
        center.getPendingNotificationRequestsWithCompletionHandler { requests ->
            val keys = requests.orEmpty()
                .filterIsInstance<UNNotificationRequest>()
                .map { it.identifier }
                .filter { it.startsWith(ID_PREFIX) }
                .mapTo(mutableSetOf()) { it.removePrefix(ID_PREFIX) }
            continuation.resume(keys)
        }
    }

    private fun identifier(key: String) = ID_PREFIX + key

    /** Emits once right away and again each time the app returns to the foreground. */
    private fun appForegrounds(): Flow<Unit> = callbackFlow {
        trySend(Unit)
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIApplicationWillEnterForegroundNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { _ -> trySend(Unit) }
        awaitClose { NSNotificationCenter.defaultCenter.removeObserver(observer) }
    }

    private companion object {
        const val ID_PREFIX = "purchase_reminder:"
        const val THREAD_ID = "purchase_reminders"
        // iOS keeps at most 64 pending notifications per app; the rest wait for a later reschedule.
        const val MAX_PENDING = 60
        val SETTLE_TIME = 500.milliseconds
    }
}

/** Shows the reminders also while the app is open, which iOS doesn't do by default. */
private class ForegroundPresenter : NSObject(), UNUserNotificationCenterDelegateProtocol {
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit
    ) {
        withCompletionHandler(
            UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound
        )
    }
}
