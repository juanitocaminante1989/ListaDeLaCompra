package com.example.listadelacompra.data.remote

import io.ktor.client.plugins.logging.Logger

actual val httpLogger: Logger = object : Logger {
    override fun log(message: String) {
        println("HttpClient: $message")
    }
}
