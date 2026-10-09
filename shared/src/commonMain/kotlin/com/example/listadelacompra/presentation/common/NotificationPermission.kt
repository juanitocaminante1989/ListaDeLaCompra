package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable

/** Whether this platform can show purchase reminders; the settings only offer them where it can. */
expect val areRemindersSupported: Boolean

/**
 * Returns a function that asks for permission to show notifications if it isn't granted yet.
 * [onResult] gets whether notifications can be shown.
 */
@Composable
expect fun rememberNotificationPermissionRequester(onResult: (granted: Boolean) -> Unit): () -> Unit
