package com.example.listadelacompra.data.remote

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging

/**
 * Writes every call to [logger]: its method, URL with the parameters sent and headers, and the
 * answer's status, headers and whole body. Only for Debug builds, since bodies can be large.
 */
fun HttpClientConfig<*>.debugLogging(logger: Logger = httpLogger) {
    install(Logging) {
        this.logger = logger
        level = LogLevel.ALL
    }
}

/** Where the calls are written: Logcat on Android (tag `HttpClient`), the Xcode console on iOS. */
expect val httpLogger: Logger
