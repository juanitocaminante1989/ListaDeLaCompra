package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

/** iOS: shows the share sheet (`UIActivityViewController`) with the text. */
@Composable
actual fun rememberTextSharer(): (text: String) -> Unit = remember {
    { text ->
        val controller = topViewController()
        if (controller != null) {
            val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
            // On iPad the sheet is a popover and needs somewhere to point to.
            sheet.popoverPresentationController?.sourceView = controller.view
            controller.presentViewController(sheet, animated = true, completion = null)
        }
    }
}
