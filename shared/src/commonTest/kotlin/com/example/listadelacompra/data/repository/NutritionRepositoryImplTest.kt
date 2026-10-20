package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.remote.OpenFoodFactsApi
import com.example.listadelacompra.data.remote.openFoodFactsDefaults
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.NutritionProduct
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class NutritionRepositoryImplTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        NutritionRepositoryImpl(
            OpenFoodFactsApi(
                HttpClient(MockEngine { request -> requests += request; handler(request) }) { openFoodFactsDefaults() }
            )
        )

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun `search results become products, skipping those without code or name`() = runTest {
        val repository = repository {
            json(
                """
                {"hits":[
                  {"code":"8410297110986","brands":["Central Lechera Asturiana"],"stores":["Carrefour"," Alcampo ","Carrefour"],"product_name":"Leche\n semi",
                   "nutriments":{"energy-kcal_100g":45,"fat_100g":1.55,"saturated-fat_100g":"1","salt_100g":0.0975,"sodium_100g":0.039}},
                  {"code":"42767480","product_name":"Leche semidesnatada"},
                  {"code":"","product_name":"Sin código"},
                  {"code":"1","product_name":"  "},
                  {"code":"8410297110986","product_name":"Repetido"}
                ],"page":1,"count":5}
                """
            )
        }

        val products = repository.searchProducts("leche semi")

        assertEquals(
            listOf(
                NutritionProduct(
                    "8410297110986", "Leche semi", "Central Lechera Asturiana",
                    NutritionFacts(energyKcal = 45.0, fat = 1.55, saturatedFat = 1.0, salt = 0.0975),
                    stores = listOf("Carrefour", "Alcampo")
                ),
                NutritionProduct("42767480", "Leche semidesnatada")
            ),
            products
        )
        val url = requests.single().url
        assertEquals("search.openfoodfacts.org", url.host)
        assertEquals("leche semi", url.parameters["q"])
    }

    @Test
    fun `a product is read by barcode from world openfoodfacts org, with its first brand`() = runTest {
        val repository = repository {
            json("""{"code":"8410297110986","status":1,"product":{"code":"8410297110986","product_name":"Leche semi","brands":"Capsa Food, Central Lechera Asturiana","stores":"Mercadona, ","nutriments":{"proteins_100g":3.15,"fiber_100g":-1}}}""")
        }

        val product = repository.getProduct("8410297110986")

        assertEquals(NutritionProduct("8410297110986", "Leche semi", "Capsa Food", NutritionFacts(proteins = 3.15), listOf("Mercadona")), product)
        assertEquals("world.openfoodfacts.org", requests.single().url.host)
        assertEquals("/api/v2/product/8410297110986", requests.single().url.encodedPath)
    }

    @Test
    fun `an unknown barcode gives no product`() = runTest {
        val repository = repository { json("""{"code":"0","status":0,"status_verbose":"product not found"}""", HttpStatusCode.NotFound) }

        assertNull(repository.getProduct("0"))
    }

    @Test
    fun `a failing service throws`() = runTest {
        val repository = repository { json("{}", HttpStatusCode.ServiceUnavailable) }

        assertFailsWith<Exception> { repository.searchProducts("leche") }
    }
}
