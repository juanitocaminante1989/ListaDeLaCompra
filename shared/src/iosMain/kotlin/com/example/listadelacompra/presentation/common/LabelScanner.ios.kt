package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UIModalPresentationFullScreen
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.Vision.VNImageRequestHandler
import platform.Vision.VNRecognizeTextRequest
import platform.Vision.VNRecognizedTextObservation
import platform.Vision.VNRequestTextRecognitionLevelAccurate
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_global_queue
import platform.darwin.dispatch_get_main_queue
import platform.darwin.DISPATCH_QUEUE_PRIORITY_DEFAULT

/**
 * iOS: takes the photo with the camera (`UIImagePickerController`; the photo library when the
 * device has no camera, like the simulator) and reads its text on the device with Apple Vision
 * (`VNRecognizeTextRequest`). The camera asks for permission itself, with the text of
 * `NSCameraUsageDescription` in `Info.plist`.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberLabelScanner(onText: (text: String) -> Unit): () -> Unit {
    val currentOnText by rememberUpdatedState(onText)
    // The picker only holds its delegate weakly, so it is kept here.
    val delegate = remember { LabelPickerDelegate() }
    return remember {
        {
            delegate.onImage = { image ->
                if (image != null) recognizeText(image) { text -> currentOnText(text) }
            }
            val picker = UIImagePickerController().apply {
                sourceType = if (UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)) {
                    UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
                } else {
                    UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
                }
                modalPresentationStyle = UIModalPresentationFullScreen
                this.delegate = delegate
            }
            presentOnTop(picker)
        }
    }
}

/** Passes the photo the user took or picked to [onImage], or null when they cancel; then closes the picker. */
private class LabelPickerDelegate : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
    var onImage: (UIImage?) -> Unit = {}

    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        picker.dismissViewControllerAnimated(true) { closePresentationWindow() }
        onImage(image)
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true) { closePresentationWindow() }
        onImage(null)
    }
}

/**
 * Reads the text of [image] with Vision, off the main thread, and calls [onText] on the main
 * thread with its lines joined by line breaks. The image goes as JPEG so Vision takes its
 * orientation from it, as photos from the camera are stored turned.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun recognizeText(image: UIImage, onText: (String) -> Unit) {
    val data: NSData = UIImageJPEGRepresentation(image, 0.9) ?: return
    val request = VNRecognizeTextRequest { request, _ ->
        val lines = (request?.results ?: emptyList<Any?>())
            .filterIsInstance<VNRecognizedTextObservation>()
            .mapNotNull { observation -> (observation.topCandidates(1u).firstOrNull() as? platform.Vision.VNRecognizedText)?.string }
        dispatch_async(dispatch_get_main_queue()) { onText(lines.joinToString("\n")) }
    }.apply {
        recognitionLevel = VNRequestTextRecognitionLevelAccurate
        // The health mark is made of numbers and codes, which language correction would "fix".
        usesLanguageCorrection = false
        recognitionLanguages = listOf("es-ES", "en-US")
    }
    val handler = VNImageRequestHandler(data = data, options = emptyMap<Any?, Any?>())
    dispatch_async(dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT.toLong(), 0u)) {
        handler.performRequests(listOf(request), error = null)
    }
}
