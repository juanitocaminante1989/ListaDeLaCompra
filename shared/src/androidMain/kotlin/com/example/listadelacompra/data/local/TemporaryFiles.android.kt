package com.example.listadelacompra.data.local

import java.io.File

// Android points java.io.tmpdir to the app's cache directory.
actual fun temporaryFilePath(name: String): String =
    File(System.getProperty("java.io.tmpdir"), name).absolutePath

actual fun deleteFile(path: String) {
    File(path).delete()
}
