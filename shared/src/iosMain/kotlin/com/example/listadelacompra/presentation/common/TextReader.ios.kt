package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ObjCSignatureOverride
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechSynthesizerDelegateProtocol
import platform.AVFAudio.AVSpeechUtterance
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageCode
import platform.darwin.NSObject

/** iOS: a [TextReader] backed by `AVSpeechSynthesizer`. */
@Composable
actual fun rememberTextReader(): TextReader {
    val reader = remember { IosTextReader() }
    DisposableEffect(reader) {
        onDispose { reader.stop() }
    }
    return reader
}

/** A [TextReader] over `AVSpeechSynthesizer`. */
private class IosTextReader : TextReader {
    override var isSpeaking by mutableStateOf(false)
        private set

    private val synthesizer = AVSpeechSynthesizer()
    // The utterance being read; callbacks for one that was cut off are ignored.
    private var current: AVSpeechUtterance? = null

    // Kept in a property: the synthesizer only holds its delegate weakly.
    private val delegate = object : NSObject(), AVSpeechSynthesizerDelegateProtocol {
        @ObjCSignatureOverride
        override fun speechSynthesizer(synthesizer: AVSpeechSynthesizer, didFinishSpeechUtterance: AVSpeechUtterance) {
            if (didFinishSpeechUtterance == current) isSpeaking = false
        }

        @ObjCSignatureOverride
        override fun speechSynthesizer(synthesizer: AVSpeechSynthesizer, didCancelSpeechUtterance: AVSpeechUtterance) {
            if (didCancelSpeechUtterance == current) isSpeaking = false
        }
    }

    init {
        synthesizer.delegate = delegate
    }

    override fun speak(text: String) {
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        val utterance = AVSpeechUtterance.speechUtteranceWithString(text)
        utterance.voice = AVSpeechSynthesisVoice.voiceWithLanguage(NSLocale.currentLocale.languageCode)
        current = utterance
        isSpeaking = true
        synthesizer.speakUtterance(utterance)
    }

    override fun stop() {
        current = null
        isSpeaking = false
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
    }
}
