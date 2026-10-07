package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable

/**
 * Returns a function that opens the system dialog to save `content` as a new JSON file, suggesting
 * `fileName`. [onResult] gets `true` once saved, `false` if the user cancelled, or the failure.
 */
@Composable
expect fun rememberJsonFileSaver(onResult: (Result<Boolean>) -> Unit): (fileName: String, content: String) -> Unit

/**
 * Returns a function that opens the system dialog to pick a JSON file. [onResult] gets its
 * contents, `null` if the user cancelled, or the failure reading it.
 */
@Composable
expect fun rememberJsonFileOpener(onResult: (Result<String?>) -> Unit): () -> Unit
