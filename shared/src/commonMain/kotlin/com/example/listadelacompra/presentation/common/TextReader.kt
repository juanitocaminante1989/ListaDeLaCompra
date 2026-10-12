package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable

/** Reads text aloud with the platform's text-to-speech, in the device's language. */
interface TextReader {
    /** Whether it is reading now; observable from composition. */
    val isSpeaking: Boolean

    /** Reads [text] from the start, cutting off anything it was reading. */
    fun speak(text: String)

    fun stop()
}

/** A [TextReader] that stops reading when it leaves the composition. */
@Composable
expect fun rememberTextReader(): TextReader
