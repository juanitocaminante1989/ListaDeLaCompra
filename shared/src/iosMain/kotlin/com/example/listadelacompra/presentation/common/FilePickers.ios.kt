package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.writeToURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.darwin.NSObject

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
@Composable
actual fun rememberJsonFileSaver(onResult: (Result<Boolean>) -> Unit): (fileName: String, content: String) -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    // The picker only holds its delegate weakly, so it is kept here.
    val delegate = remember { DocumentPickerDelegate() }
    return remember {
        { fileName, content ->
            // The export picker copies an existing file, so the content is written to a temporary one first.
            val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + fileName)
            val written = NSString.create(string = content)
                .writeToURL(url, atomically = true, encoding = NSUTF8StringEncoding, error = null)
            if (!written) {
                currentOnResult(Result.failure(IllegalStateException("Cannot write $url")))
            } else {
                delegate.onPicked = { currentOnResult(Result.success(true)) }
                delegate.onCancelled = { currentOnResult(Result.success(false)) }
                present(UIDocumentPickerViewController(forExportingURLs = listOf(url), asCopy = true), delegate)
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberJsonFileOpener(onResult: (Result<String?>) -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    val delegate = remember { DocumentPickerDelegate() }
    return remember {
        {
            delegate.onPicked = { urls ->
                // As a copy, the file is inside the app's sandbox and can be read directly.
                val content = urls.firstOrNull()?.let {
                    NSString.stringWithContentsOfURL(it, encoding = NSUTF8StringEncoding, error = null)
                }
                currentOnResult(
                    if (content != null) Result.success(content)
                    else Result.failure(IllegalStateException("Cannot read the picked file"))
                )
            }
            delegate.onCancelled = { currentOnResult(Result.success(null)) }
            present(UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeJSON), asCopy = true), delegate)
        }
    }
}

private class DocumentPickerDelegate : NSObject(), UIDocumentPickerDelegateProtocol {
    var onPicked: (List<NSURL>) -> Unit = {}
    var onCancelled: () -> Unit = {}

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        onPicked(didPickDocumentsAtURLs.filterIsInstance<NSURL>())
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onCancelled()
    }
}

private fun present(picker: UIDocumentPickerViewController, delegate: DocumentPickerDelegate) {
    picker.delegate = delegate
    topViewController()?.presentViewController(picker, animated = true, completion = null)
}

/** The controller on top of the key window, so the picker shows over whatever is presented. */
@Suppress("DEPRECATION")
private fun topViewController(): UIViewController? {
    var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controller?.presentedViewController != null) {
        controller = controller.presentedViewController
    }
    return controller
}
