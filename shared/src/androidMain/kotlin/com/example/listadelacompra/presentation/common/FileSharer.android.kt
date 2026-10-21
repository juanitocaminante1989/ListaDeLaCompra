package com.example.listadelacompra.presentation.common

import android.content.ClipData
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

/**
 * Android: writes the file to the cache and sends it with an `ACTION_SEND` chooser through the
 * app's `FileProvider` (authority `<package>.share`, declared in the app manifest).
 */
@Composable
actual fun rememberFileSharer(): (fileName: String, content: String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { fileName, content ->
            val directory = File(context.cacheDir, SHARED_FILES_DIRECTORY).apply { mkdirs() }
            val file = File(directory, fileName).apply { writeText(content) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                // As JSON, messaging apps keep it as a document the receiver can open.
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                // The clip carries the read permission through the chooser to the chosen app.
                clipData = ClipData.newRawUri(fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, null))
        }
    }
}

/** Folder of the cache the shared files are written to; `res/xml/share_paths.xml` exposes it. */
private const val SHARED_FILES_DIRECTORY = "shared"
