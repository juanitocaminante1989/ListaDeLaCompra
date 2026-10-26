package com.example.listadelacompra.data.remote

import android.util.Log
import io.ktor.client.plugins.logging.Logger

/** Logcat cuts longer lines, so long messages (answer bodies) go in pieces. */
private const val MAX_LOG_LENGTH = 4000

actual val httpLogger: Logger = object : Logger {
    override fun log(message: String) {
        message.chunked(MAX_LOG_LENGTH).forEach { Log.d("HttpClient", it) }
    }
}
