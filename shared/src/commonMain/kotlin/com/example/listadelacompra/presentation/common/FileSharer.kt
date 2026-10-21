package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable

/**
 * Returns a function that opens the system share sheet with a file called `fileName` holding
 * `content`, so it can be sent as an attachment and opened with the app on the other side.
 */
@Composable
expect fun rememberFileSharer(): (fileName: String, content: String) -> Unit
