package com.example.listadelacompra.presentation.common

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.example.listadelacompra.data.local.deleteFile
import com.example.listadelacompra.data.local.temporaryFilePath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val JSON_MIME_TYPE = "application/json"
private const val SQLITE_MIME_TYPE = "application/vnd.sqlite3"
private const val IMPORTED_DATABASE_FILE = "imported.db"

// Some file managers don't report .json files as JSON, so plain text and binary files can be picked too.
private val OPENABLE_MIME_TYPES = arrayOf(JSON_MIME_TYPE, "text/*", "application/octet-stream")

/**
 * Android: lets the user pick where to save a JSON file with the Storage Access Framework
 * (`CreateDocument`) and writes the content there.
 */
@Composable
actual fun rememberJsonFileSaver(onResult: (Result<Boolean>) -> Unit): (fileName: String, content: String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    // The content waits here while the user picks where to save it.
    val pending = remember { arrayOfNulls<String>(1) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(JSON_MIME_TYPE)) { uri ->
        val content = pending[0]
        pending[0] = null
        if (uri == null) {
            currentOnResult(Result.success(false))
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    checkNotNull(content) { "Nothing to save" }
                    val stream = checkNotNull(context.contentResolver.openOutputStream(uri, "wt")) { "Cannot open $uri" }
                    stream.use { it.write(content.encodeToByteArray()) }
                }
                true
            }
            currentOnResult(result)
        }
    }
    return remember(launcher) {
        { fileName, content ->
            pending[0] = content
            launcher.launch(fileName)
        }
    }
}

/**
 * Android: lets the user pick a file with `OpenDocument` and returns its content as text; `null`
 * if the picker is cancelled.
 */
@Composable
actual fun rememberJsonFileOpener(onResult: (Result<String?>) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            currentOnResult(Result.success(null))
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val result = runCatching<String?> {
                withContext(Dispatchers.IO) {
                    val stream = checkNotNull(context.contentResolver.openInputStream(uri)) { "Cannot open $uri" }
                    stream.use { it.readBytes().decodeToString() }
                }
            }
            currentOnResult(result)
        }
    }
    return remember(launcher) { { launcher.launch(OPENABLE_MIME_TYPES) } }
}

/**
 * Android: lets the user pick where to save the exported SQLite file and copies the temporary
 * file at `path` there.
 */
@Composable
actual fun rememberDatabaseFileSaver(onResult: (Result<Boolean>) -> Unit): (fileName: String, path: String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    // The file waits here while the user picks where to save it.
    val pending = remember { arrayOfNulls<String>(1) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(SQLITE_MIME_TYPE)) { uri ->
        val path = pending[0]
        pending[0] = null
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    try {
                        if (uri != null) {
                            checkNotNull(path) { "Nothing to save" }
                            val stream = checkNotNull(context.contentResolver.openOutputStream(uri, "wt")) { "Cannot open $uri" }
                            stream.use { output -> File(path).inputStream().use { it.copyTo(output) } }
                        }
                    } finally {
                        path?.let(::deleteFile)
                    }
                }
                uri != null
            }
            currentOnResult(result)
        }
    }
    return remember(launcher) {
        { fileName, path ->
            pending[0] = path
            launcher.launch(fileName)
        }
    }
}

/**
 * Android: lets the user pick a SQLite file, copies it to a temporary file and returns its path;
 * `null` if cancelled.
 */
@Composable
actual fun rememberDatabaseFileOpener(onResult: (Result<String?>) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            currentOnResult(Result.success(null))
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val result = runCatching<String?> {
                withContext(Dispatchers.IO) {
                    // SQLite needs a real file, not a content URI.
                    val path = temporaryFilePath(IMPORTED_DATABASE_FILE)
                    val stream = checkNotNull(context.contentResolver.openInputStream(uri)) { "Cannot open $uri" }
                    stream.use { input -> File(path).outputStream().use { input.copyTo(it) } }
                    path
                }
            }
            currentOnResult(result)
        }
    }
    // File managers rarely know a SQLite MIME type, so any file can be picked; the import checks it.
    return remember(launcher) { { launcher.launch(arrayOf("*/*")) } }
}
