package com.example.listadelacompra.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.logging.Logger
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class HttpDebugLoggingTest {

    @Test
    fun `a call is logged with the parameters sent and the answer`() = runTest {
        val lines = mutableListOf<String>()
        val body = """{"items":[{"price":2.6,"currency":"EUR"}]}"""
        val client = HttpClient(MockEngine { respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json")) }) {
            openFoodFactsDefaults()
            debugLogging(object : Logger {
                override fun log(message: String) {
                    lines += message
                }
            })
        }

        OpenPricesApi(client).prices("8480000635013")

        val log = lines.joinToString("\n")
        assertTrue("product_code=8480000635013" in log, log)
        assertTrue("currency=EUR" in log, log)
        assertTrue("200 OK" in log, log)
        assertTrue(body in log, log)
    }
}
