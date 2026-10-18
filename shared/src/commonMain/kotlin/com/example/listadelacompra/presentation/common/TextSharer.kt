package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable

/** Returns a function that opens the system share sheet with `text` as plain text. */
@Composable
expect fun rememberTextSharer(): (text: String) -> Unit
