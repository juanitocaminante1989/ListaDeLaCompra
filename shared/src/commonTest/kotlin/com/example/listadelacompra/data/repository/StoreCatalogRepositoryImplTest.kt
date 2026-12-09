package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.remote.EasyCompraApi
import com.example.listadelacompra.data.remote.openFoodFactsDefaults
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.StoreChain
import com.example.listadelacompra.domain.usecase.fakes.FakeClock
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class StoreCatalogRepositoryImplTest {

    private val requests = mutableListOf<HttpRequestData>()
    private var updatedAt = "2026-12-08T17:53:55+00:00"
    private val clock = FakeClock()

    private val repository = StoreCatalogRepositoryImpl(
        EasyCompraApi(
            HttpClient(
                MockEngine { request ->
                    requests += request
                    val body = when (request.url.encodedPath.substringAfterLast('/')) {
                        "index.json" -> """{"updated_at":"$updatedAt","supermarkets":{"mercadona":{"file":"mercadona.json","count":1},"dia":{"file":"dia.json"}},"total":1}"""
                        else -> """[{"supermarket":"Mercadona","id":"mercadona_20221","name":"Yogur natural","ean":"8480000202215",
                            "unit_price":1.05,"reference_price":1.4,"reference_format":"kg","con_ficha":true}]"""
                    }
                    // GitHub sends the raw files as plain text.
                    respond(body, headers = headersOf(HttpHeaders.ContentType, "text/plain; charset=utf-8"))
                }
            ) { openFoodFactsDefaults() }
        ),
        clock
    )

    @Test
    fun `chains come from the index, and a catalog is read from its file`() = runTest {
        assertEquals(listOf(StoreChain("dia", "Dia"), StoreChain("mercadona", "Mercadona")), repository.chains())

        val product = repository.products("mercadona").single()

        assertEquals("raw.githubusercontent.com", requests.last().url.host)
        assertEquals("/elopositor/EasyCompra-datos/main/mercadona.json", requests.last().url.encodedPath)
        assertEquals(ItemPrice(1.05, 750.0, LocalDate(2026, 12, 8)), product.price)
        assertEquals("8480000202215", product.barcode)
    }

    @Test
    fun `a catalog is read again only once the index says it was copied again`() = runTest {
        repository.products("mercadona")
        repository.products("mercadona")
        assertEquals(2, requests.size) // the index and the catalog, once each

        clock.millis += 2 * 60 * 60 * 1000 // the index is read again after an hour
        repository.products("mercadona")
        assertEquals(3, requests.size)

        updatedAt = "2026-12-09T13:00:00+00:00"
        clock.millis += 2 * 60 * 60 * 1000
        repository.products("mercadona")
        assertEquals(5, requests.size)
    }

    @Test
    fun `a chain without catalog has no products`() = runTest {
        assertEquals(0, repository.products("eroski").size)
    }
}
