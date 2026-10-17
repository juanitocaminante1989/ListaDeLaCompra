package com.example.listadelacompra.data.local

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

/** iOS: a path with [name] inside the temporary directory. */
actual fun temporaryFilePath(name: String): String = NSTemporaryDirectory() + name

/** iOS: deletes the file at [path]; nothing happens if it does not exist. */
@OptIn(ExperimentalForeignApi::class)
actual fun deleteFile(path: String) {
    NSFileManager.defaultManager.removeItemAtPath(path, error = null)
}
