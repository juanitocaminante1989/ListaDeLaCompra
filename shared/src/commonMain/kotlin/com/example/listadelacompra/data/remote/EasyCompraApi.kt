package com.example.listadelacompra.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json

/**
 * EasyCompra-datos over HTTP: the catalogs of Spanish supermarket chains (prices and, for some,
 * nutrition values), copied once a day from each chain's shop and published as JSON files on
 * GitHub (github.com/elopositor/EasyCompra-datos), for personal, non-commercial use. GitHub sends
 * them as plain text, so they are decoded here. Throws when there is no connection or GitHub
 * answers with an error.
 */
class EasyCompraApi(private val client: HttpClient) {

    /** The index: when the catalogs were copied and the file of each chain. */
    suspend fun index(): EcIndex =
        json.decodeFromString(client.get("$BASE_URL/index.json").bodyAsText())

    /** Every product of the catalog in [file], as named in the index (like `mercadona.json`). */
    suspend fun products(file: String): List<EcProduct> =
        json.decodeFromString(client.get("$BASE_URL/$file").bodyAsText())

    private companion object {
        const val BASE_URL = "https://raw.githubusercontent.com/elopositor/EasyCompra-datos/main"
        val json = Json { ignoreUnknownKeys = true }
    }
}
