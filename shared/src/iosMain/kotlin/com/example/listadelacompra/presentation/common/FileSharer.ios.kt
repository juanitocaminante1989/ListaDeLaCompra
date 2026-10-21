package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.writeToURL
import platform.UIKit.UIActivityViewController

/** iOS: writes the file to a temporary folder and shows the share sheet with it. */
@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
@Composable
actual fun rememberFileSharer(): (fileName: String, content: String) -> Unit = remember {
    { fileName, content ->
        val directory = NSTemporaryDirectory() + "shared"
        NSFileManager.defaultManager.createDirectoryAtPath(directory, withIntermediateDirectories = true, attributes = null, error = null)
        val url = NSURL.fileURLWithPath("$directory/$fileName")
        val written = NSString.create(string = content)
            .writeToURL(url, atomically = true, encoding = NSUTF8StringEncoding, error = null)
        if (written) presentOnTop(UIActivityViewController(activityItems = listOf(url), applicationActivities = null))
    }
}
