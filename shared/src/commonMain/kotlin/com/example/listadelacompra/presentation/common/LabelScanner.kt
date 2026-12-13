package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable

/**
 * Returns a function that takes a photo of a product's label (from the photo library when the
 * device has no camera), reads its text on the device and passes it to [onText]. Nothing is
 * called when the user cancels or the photo can't be read.
 */
@Composable
expect fun rememberLabelScanner(onText: (text: String) -> Unit): () -> Unit
