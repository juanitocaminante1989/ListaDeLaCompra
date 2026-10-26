package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.remote.OpenPricesApi
import com.example.listadelacompra.data.remote.openFoodFactsDefaults
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.model.StorePrice
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PriceRepositoryImplTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        PriceRepositoryImpl(
            OpenPricesApi(
                HttpClient(MockEngine { request -> requests += request; handler(request) }) { openFoodFactsDefaults() }
            )
        )

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun `prices of a barcode are read in euros, the latest first`() = runTest {
        val repository = repository { json("""{"items":[]}""") }

        repository.getPrices("8480000635013")

        val url = requests.single().url
        assertEquals("prices.openfoodfacts.org", url.host)
        assertEquals("/api/v1/prices", url.encodedPath)
        assertEquals("8480000635013", url.parameters["product_code"])
        assertEquals("EUR", url.parameters["currency"])
        assertEquals("-date", url.parameters["order_by"])
    }

    @Test
    fun `a pack takes its size from the product, and a price by category per kilogram is for 1000 g`() = runTest {
        val repository = repository {
            json(
                """
                {"items":[
                  {"price":2.6,"currency":"EUR","date":"2024-06-04","price_per":null,"price_is_discounted":false,
                   "product":{"product_quantity":390,"product_quantity_unit":"g"},
                   "location":{"osm_name":"Mercadona","osm_brand":null,"osm_address_city":"León"}},
                  {"price":1.25,"currency":"EUR","date":"2026-04-10","price_is_discounted":true,
                   "product":{"product_quantity":1,"product_quantity_unit":"l"},
                   "location":{"osm_name":"Lidl Olot","osm_brand":"Lidl","osm_address_city":"Olot"}},
                  {"price":1.15,"currency":"EUR","date":"2026-04-10","price_per":"KILOGRAM","product":null,
                   "location":{"osm_name":"Lidl","osm_address_city":"Sant Joan d'Alacant"}},
                  {"price":0.5,"currency":"EUR","date":"2026-04-10","price_per":"UNIT",
                   "location":{"osm_name":"Frutería"}}
                ]}
                """.trimIndent()
            )
        }

        val prices = repository.getPrices("8480000635013")

        assertEquals(
            listOf(
                StorePrice(ItemPrice(2.6, 390.0, LocalDate(2024, 6, 4)), "Mercadona", "León"),
                StorePrice(ItemPrice(1.25, 1000.0, LocalDate(2026, 4, 10)), "Lidl", "Olot", isDiscounted = true),
                StorePrice(ItemPrice(1.15, 1000.0, LocalDate(2026, 4, 10)), "Lidl", "Sant Joan d'Alacant"),
                StorePrice(ItemPrice(0.5, null, LocalDate(2026, 4, 10)), "Frutería")
            ),
            prices
        )
    }

    @Test
    fun `prices without amount, date, shop or in another currency are left out`() = runTest {
        val repository = repository {
            json(
                """
                {"items":[
                  {"price":null,"currency":"EUR","date":"2024-06-04","location":{"osm_name":"Mercadona"}},
                  {"price":0,"currency":"EUR","date":"2024-06-04","location":{"osm_name":"Mercadona"}},
                  {"price":2.0,"currency":"EUR","date":"no date","location":{"osm_name":"Mercadona"}},
                  {"price":2.0,"currency":"EUR","date":"2024-06-04","location":null},
                  {"price":2.0,"currency":"CHF","date":"2024-06-04","location":{"osm_name":"Migros"}},
                  {"price":2.0,"currency":"EUR","date":"2024-06-04","product":{"product_quantity":6,"product_quantity_unit":"pcs"},
                   "location":{"osm_name":"Carrefour Express"}}
                ]}
                """.trimIndent()
            )
        }

        assertEquals(
            listOf(StorePrice(ItemPrice(2.0, null, LocalDate(2024, 6, 4)), "Carrefour Express")),
            repository.getPrices("1")
        )
    }

    @Test
    fun `a failing service throws`() = runTest {
        val repository = repository { json("{}", HttpStatusCode.ServiceUnavailable) }

        assertFailsWith<Exception> { repository.getPrices("1") }
    }

    @Test
    fun `products are searched by name among those with prices, the most priced first`() = runTest {
        val repository = repository {
            json(
                """
                {"items":[
                  {"code":"8480000348654","product_name":"Almendra al natural - Hacendado","brands":"MERCADONA, Hacendado",
                   "product_quantity":200,"product_quantity_unit":"g","price_count":2},
                  {"code":"8402001019944","product_name":"Leche  De\nCoco","brands":null,"price_count":1},
                  {"code":"8402001019944","product_name":"Leche De Coco","price_count":1},
                  {"code":null,"product_name":"Sin código","price_count":1},
                  {"code":"1","product_name":"  ","price_count":1}
                ]}
                """.trimIndent()
            )
        }

        val products = repository.searchProducts("hacendado")

        val url = requests.single().url
        assertEquals("/api/v1/products", url.encodedPath)
        assertEquals("hacendado", url.parameters["product_name__like"])
        assertEquals("1", url.parameters["price_count__gte"])
        assertEquals("-price_count", url.parameters["order_by"])
        assertEquals(
            listOf(
                PriceProduct("8480000348654", "Almendra al natural - Hacendado", "MERCADONA", 200.0, priceCount = 2),
                PriceProduct("8402001019944", "Leche De Coco", priceCount = 1)
            ),
            products
        )
    }
}
