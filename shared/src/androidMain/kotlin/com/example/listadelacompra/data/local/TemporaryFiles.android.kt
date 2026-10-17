package com.example.listadelacompra.data.local

import java.io.File

// Android points java.io.tmpdir to the app's cache directory.
actual fun temporaryFilePath(name: String): String =
    File(System.getProperty("java.io.tmpdir"), name).absolutePath

/** Deletes the file at [path]; nothing happens if it does not exist. */
actual fun deleteFile(path: String) {
    File(path).delete()
}
