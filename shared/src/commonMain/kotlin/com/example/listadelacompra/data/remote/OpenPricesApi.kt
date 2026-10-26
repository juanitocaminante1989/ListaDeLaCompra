package com.example.listadelacompra.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

/**
 * Open Prices over HTTP: the prices people share for products, from prices.openfoodfacts.org. It
 * has no filter by country or chain, so the latest prices of a barcode are read and the app sorts
 * them out; products can be searched by name. Throws when there is no connection or the service answers with an error.
 */
class OpenPricesApi(private val client: HttpClient) {

    /** The latest prices in euros of the product with the barcode [code], the most recent first. */
    suspend fun prices(code: String): OpPricesResponse =
        client.get(PRICES_URL) {
            parameter("product_code", code)
            parameter("currency", "EUR")
            parameter("order_by", "-date")
            parameter("size", PAGE_SIZE)
        }.body()

    /** Products whose name contains [query], ignoring case, that have some price; those with most prices first. */
    suspend fun products(query: String): OpProductsResponse =
        client.get(PRODUCTS_URL) {
            parameter("product_name__like", query)
            parameter("price_count__gte", 1)
            parameter("order_by", "-price_count")
            parameter("size", PRODUCTS_PAGE_SIZE)
        }.body()

    private companion object {
        const val PRICES_URL = "https://prices.openfoodfacts.org/api/v1/prices"
        const val PRODUCTS_URL = "https://prices.openfoodfacts.org/api/v1/products"
        const val PAGE_SIZE = 50
        const val PRODUCTS_PAGE_SIZE = 20
    }
}
