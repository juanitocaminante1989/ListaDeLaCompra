package com.example.listadelacompra.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** A page of results of the Open Food Facts search service. */
@Serializable
data class OffSearchResponse(val hits: List<OffProduct> = emptyList())

/** The answer for one barcode of the Open Food Facts API; [product] is null when there is none. */
@Serializable
data class OffProductResponse(val code: String? = null, val product: OffProduct? = null)

/**
 * A product as Open Food Facts sends it, with only the fields asked for. [brands] and [stores] are
 * lists in the search service and comma-separated texts in the product API; [nutriments] maps names
 * like `fat_100g` to numbers, sometimes written as text.
 */
@Serializable
data class OffProduct(
    val code: String? = null,
    @SerialName("product_name") val productName: String? = null,
    val brands: JsonElement? = null,
    val stores: JsonElement? = null,
    val nutriments: JsonObject? = null
)
