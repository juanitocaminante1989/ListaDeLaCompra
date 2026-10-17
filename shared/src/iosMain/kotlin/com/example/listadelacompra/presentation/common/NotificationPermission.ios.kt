package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

// See NoOpReminderScheduler: reminders aren't scheduled on iOS yet.
actual val areRemindersSupported: Boolean = false

/** iOS: reminders are not available, so the permission is always reported as not granted. */
@Composable
actual fun rememberNotificationPermissionRequester(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    return remember { { currentOnResult(false) } }
}
