package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.example.listadelacompra.data.local.deleteFile
import com.example.listadelacompra.data.local.temporaryFilePath
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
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
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** iOS: shows the document picker in export mode to save a JSON file. */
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

/**
 * iOS: shows the document picker to open a JSON file and returns its content as text; `null` if
 * cancelled.
 */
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

/** iOS: shows the document picker in export mode to save the exported SQLite file. */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberDatabaseFileSaver(onResult: (Result<Boolean>) -> Unit): (fileName: String, path: String) -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    val delegate = remember { DocumentPickerDelegate() }
    return remember {
        { fileName, path ->
            // The export picker names the copy after the file, so it is moved to one called fileName.
            val target = temporaryFilePath(fileName)
            if (target != path) {
                deleteFile(target)
                NSFileManager.defaultManager.moveItemAtPath(path, toPath = target, error = null)
            }
            delegate.onPicked = {
                deleteFile(target)
                currentOnResult(Result.success(true))
            }
            delegate.onCancelled = {
                deleteFile(target)
                currentOnResult(Result.success(false))
            }
            present(UIDocumentPickerViewController(forExportingURLs = listOf(NSURL.fileURLWithPath(target)), asCopy = true), delegate)
        }
    }
}

/**
 * iOS: shows the document picker to open a SQLite file and returns the path of its copy; `null`
 * if cancelled.
 */
@Composable
actual fun rememberDatabaseFileOpener(onResult: (Result<String?>) -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    val delegate = remember { DocumentPickerDelegate() }
    return remember {
        {
            delegate.onPicked = { urls ->
                // As a copy, the file is already a temporary one inside the app's sandbox.
                val path = urls.firstOrNull()?.path
                currentOnResult(
                    if (path != null) Result.success(path)
                    else Result.failure(IllegalStateException("Cannot read the picked file"))
                )
            }
            delegate.onCancelled = { currentOnResult(Result.success(null)) }
            // Any file can be picked, as .db files aren't always typed as databases; the import checks it.
            present(UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeData), asCopy = true), delegate)
        }
    }
}

/** Receives the result of a `UIDocumentPickerViewController`: the picked files, or the cancellation. */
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
    // On the next main loop turn, so whatever Compose just closed is already gone.
    dispatch_async(dispatch_get_main_queue()) {
        topViewController()?.presentViewController(picker, animated = true, completion = null)
    }
}

/**
 * The controller on top of the app's key window, so the picker shows over whatever is presented.
 * Controllers being dismissed are skipped, as nothing can be presented over them.
 */
internal fun topViewController(): UIViewController? {
    val windows = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { it.windows.filterIsInstance<UIWindow>() }
    val window = windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull()
    var controller = window?.rootViewController
    while (true) {
        val presented = controller?.presentedViewController
        if (presented == null || presented.isBeingDismissed()) break
        controller = presented
    }
    return controller
}
