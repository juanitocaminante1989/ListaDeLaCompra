package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIActivityViewController

/** iOS: shows the share sheet (`UIActivityViewController`) with the text. */
@Composable
actual fun rememberTextSharer(): (text: String) -> Unit = remember {
    { text -> presentOnTop(UIActivityViewController(activityItems = listOf(text), applicationActivities = null)) }
}
