package com.example.listadelacompra.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The index of EasyCompra-datos: when the catalogs were last copied ([updatedAt], an ISO instant
 * like `2026-12-08T17:53:55+00:00`) and the file of each chain, by its key (`mercadona`, `dia`…).
 */
@Serializable
data class EcIndex(
    @SerialName("updated_at") val updatedAt: String? = null,
    val supermarkets: Map<String, EcChainFile> = emptyMap()
)

/** The catalog file of a chain and how many products it has. */
@Serializable
data class EcChainFile(
    val file: String,
    val count: Int? = null
)

/**
 * A product of a chain's catalog as EasyCompra-datos sends it, with only the fields the app reads.
 * [unitPrice] is the price of what is sold (a pack), and [referencePrice] that price per
 * [referenceFormat] (`kg`, `KILO`, `L`, `100 g`, `ud`…). Nutrition values are per 100 g.
 */
@Serializable
data class EcProduct(
    val id: String,
    val supermarket: String? = null,
    val name: String? = null,
    val brand: String? = null,
    val ean: String? = null,
    @SerialName("unit_price") val unitPrice: Double? = null,
    @SerialName("reference_price") val referencePrice: Double? = null,
    @SerialName("reference_format") val referenceFormat: String? = null,
    @SerialName("energy_kcal_100g") val energyKcal: Double? = null,
    @SerialName("fat_100g") val fat: Double? = null,
    @SerialName("saturated_fat_100g") val saturatedFat: Double? = null,
    @SerialName("carbohydrates_100g") val carbohydrates: Double? = null,
    @SerialName("sugars_100g") val sugars: Double? = null,
    @SerialName("proteins_100g") val proteins: Double? = null,
    @SerialName("salt_100g") val salt: Double? = null
)
