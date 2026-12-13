package com.example.listadelacompra.presentation.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.io.IOException

/** Folder of the app's cache where photos wait to be read; it matches `file_paths.xml`. */
private const val PHOTOS_FOLDER = "label_scans"

/**
 * Android: the camera app saves the photo in the cache through a `FileProvider` (so the app needs
 * no camera permission) and ML Kit reads its text on the device. The photo is deleted afterwards.
 */
@Composable
actual fun rememberLabelScanner(onText: (text: String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnText by rememberUpdatedState(onText)
    // The photo being taken, kept if the activity is recreated while the camera is open.
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val file = photoPath?.let(::File)
        photoPath = null
        if (file == null) return@rememberLauncherForActivityResult
        if (taken) {
            recognizeText(context, file) { text -> currentOnText(text) }
        } else {
            file.delete()
        }
    }
    return remember(context, camera) {
        {
            val file = newPhotoFile(context)
            photoPath = file.absolutePath
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            try {
                camera.launch(uri)
            } catch (_: ActivityNotFoundException) {
                // No camera app on the device.
                photoPath = null
                file.delete()
            }
        }
    }
}

private fun newPhotoFile(context: Context): File {
    val folder = File(context.cacheDir, PHOTOS_FOLDER).apply { mkdirs() }
    return File.createTempFile("label_", ".jpg", folder)
}

/** Reads the text of the photo in [file] and calls [onText] with it, then deletes the photo. */
private fun recognizeText(context: Context, file: File, onText: (String) -> Unit) {
    val image = try {
        InputImage.fromFilePath(context, Uri.fromFile(file))
    } catch (_: IOException) {
        file.delete()
        return
    }
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    recognizer.process(image)
        .addOnSuccessListener { result -> onText(result.text) }
        .addOnCompleteListener {
            recognizer.close()
            file.delete()
        }
}
