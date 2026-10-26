package com.example.listadelacompra.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A page of prices of the Open Prices API. */
@Serializable
data class OpPricesResponse(val items: List<OpPrice> = emptyList())

/**
 * A price as Open Prices sends it, with only the fields the app reads. A price of a product with
 * barcode is for one item as sold, whose size is in [product]; a price by category (loose fruit and
 * the like) has no product and says whether it is per kilogram or per unit in [pricePer]. [date] is
 * an ISO date (`2024-06-04`).
 */
@Serializable
data class OpPrice(
    val price: Double? = null,
    val currency: String? = null,
    val date: String? = null,
    @SerialName("price_per") val pricePer: String? = null,
    @SerialName("price_is_discounted") val isDiscounted: Boolean? = null,
    val product: OpProduct? = null,
    val location: OpLocation? = null
)

/** A page of products of the Open Prices API. */
@Serializable
data class OpProductsResponse(val items: List<OpProduct> = emptyList())

/**
 * A product, inside a price or found by name: its barcode, name and brands (comma-separated), its
 * size as [quantity] in [quantityUnit] (`g`, `kg`, `ml`, `l`…), and how many prices it has.
 */
@Serializable
data class OpProduct(
    val code: String? = null,
    @SerialName("product_name") val productName: String? = null,
    val brands: String? = null,
    @SerialName("product_quantity") val quantity: Double? = null,
    @SerialName("product_quantity_unit") val quantityUnit: String? = null,
    @SerialName("price_count") val priceCount: Int? = null
)

/** The shop of a price, as on OpenStreetMap: its name, its chain when tagged, and its city. */
@Serializable
data class OpLocation(
    @SerialName("osm_name") val name: String? = null,
    @SerialName("osm_brand") val brand: String? = null,
    @SerialName("osm_address_city") val city: String? = null
)
