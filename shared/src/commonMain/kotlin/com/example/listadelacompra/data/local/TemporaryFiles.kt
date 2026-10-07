package com.example.listadelacompra.data.local

/** Path for a file called [name] in the app's temporary files directory. */
expect fun temporaryFilePath(name: String): String

/** Deletes the file at [path], if there is one. */
expect fun deleteFile(path: String)
