package com.example.listadelacompra.presentation.common

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Android: a [TextReader] backed by `TextToSpeech`, shut down when the composable leaves the
 * composition.
 */
@Composable
actual fun rememberTextReader(): TextReader {
    val context = LocalContext.current
    val reader = remember(context) { AndroidTextReader(context.applicationContext) }
    DisposableEffect(reader) {
        onDispose { reader.shutdown() }
    }
    return reader
}

/** A [TextReader] over Android's `TextToSpeech`. Text asked for before the engine has started is read once it is ready, and long texts are read in parts. */
private class AndroidTextReader(context: Context) : TextReader {
    override var isSpeaking by mutableStateOf(false)
        private set

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isReady = false
    // Text asked for before the engine finished starting.
    private var pending: String? = null
    // The last part queued; reading ends when it is done.
    @Volatile private var lastUtteranceId: String? = null

    private val tts: TextToSpeech = TextToSpeech(context) { status ->
        if (status != TextToSpeech.SUCCESS) {
            pending = null
            isSpeaking = false
            return@TextToSpeech
        }
        isReady = true
        pending?.let { pending = null; enqueue(it) }
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) = Unit

            override fun onDone(utteranceId: String) {
                if (utteranceId == lastUtteranceId) mainHandler.post { isSpeaking = false }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) {
                mainHandler.post { isSpeaking = false }
            }
        })
    }

    override fun speak(text: String) {
        isSpeaking = true
        if (isReady) enqueue(text) else pending = text
    }

    override fun stop() {
        pending = null
        lastUtteranceId = null
        isSpeaking = false
        if (isReady) tts.stop()
    }

    fun shutdown() {
        stop()
        tts.shutdown()
    }

    private fun enqueue(text: String) {
        tts.language = Locale.getDefault()
        // The engine refuses texts longer than its limit, so long ones are read in parts.
        val parts = splitForSpeech(text, TextToSpeech.getMaxSpeechInputLength())
        if (parts.isEmpty()) {
            isSpeaking = false
            return
        }
        val now = System.nanoTime()
        parts.forEachIndexed { index, part ->
            val id = "$now-$index"
            lastUtteranceId = id
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(part, mode, null, id)
        }
    }
}

/** Cuts [text] into non-blank parts of at most [maxLength] characters, by lines and then by words. */
private fun splitForSpeech(text: String, maxLength: Int): List<String> =
    text.lines().map { it.trim() }.filter { it.isNotEmpty() }.flatMap { line ->
        if (line.length <= maxLength) {
            listOf(line)
        } else {
            buildList {
                var current = StringBuilder()
                line.split(' ').forEach { word ->
                    if (current.isNotEmpty() && current.length + 1 + word.length > maxLength) {
                        add(current.toString())
                        current = StringBuilder()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(word.take(maxLength))
                }
                if (current.isNotEmpty()) add(current.toString())
            }
        }
    }
