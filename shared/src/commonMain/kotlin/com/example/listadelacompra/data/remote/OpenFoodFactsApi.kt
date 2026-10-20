package com.example.listadelacompra.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Open Food Facts over HTTP: the search service to find products by name, and the product API of
 * world.openfoodfacts.org to read one by barcode. Only the fields the app keeps are asked for.
 * Throws when there is no connection or the service answers with an error.
 */
class OpenFoodFactsApi(private val client: HttpClient) {

    suspend fun search(query: String): OffSearchResponse =
        client.get(SEARCH_URL) {
            parameter("q", query)
            parameter("langs", "es,en")
            parameter("page_size", PAGE_SIZE)
            parameter("fields", FIELDS)
        }.body()

    /** The product with the barcode [code]; null when Open Food Facts doesn't have it. */
    suspend fun product(code: String): OffProduct? =
        try {
            client.get("$PRODUCT_URL/$code") { parameter("fields", FIELDS) }.body<OffProductResponse>().product
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.NotFound) null else throw e
        }

    private companion object {
        const val SEARCH_URL = "https://search.openfoodfacts.org/search"
        const val PRODUCT_URL = "https://world.openfoodfacts.org/api/v2/product"
        const val FIELDS = "code,product_name,brands,stores,nutriments"
        const val PAGE_SIZE = 20
    }
}

/**
 * How the app talks to Open Food Facts: errors as exceptions, JSON that may carry more fields than
 * the app reads, a time limit, and a User-Agent naming the app, as Open Food Facts asks.
 */
fun HttpClientConfig<*>.openFoodFactsDefaults() {
    expectSuccess = true
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 15_000
    }
    install(UserAgent) {
        agent = "ListaDeLaCompra/1.0 (Kotlin Multiplatform shopping list app)"
    }
}
