package com.example.listadelacompra.domain.model

/**
 * A supermarket chain that EasyCompra has a catalog of: its [key] there (`mercadona`, `dia`…) and
 * the [name] it is shown with. The user's supermarkets are matched to it by name.
 */
data class StoreChain(
    val key: String,
    val name: String
)

/**
 * A product of a chain's catalog on EasyCompra, copied every day from the chain's own shop: its
 * [id] there (like `mercadona_20221`), the [chain] key, [name] and [brand], its [barcode] when the
 * chain gives it (Mercadona and Carrefour), its [price] as of the day the catalog was copied (null
 * when it has none) and its [nutrition] values per 100 g when the chain gives them (never fibre).
 */
data class StoreProduct(
    val id: String,
    val chain: String,
    val name: String,
    val brand: String? = null,
    val barcode: String? = null,
    val price: ItemPrice? = null,
    val nutrition: NutritionFacts = NutritionFacts()
) {
    /**
     * The product as nutrition values of the item: identified by its barcode, or by its EasyCompra
     * id when it has none; [fiber] is kept from what the item had, since EasyCompra never gives it.
     */
    fun toNutritionProduct(fiber: Double? = null) = NutritionProduct(
        code = barcode ?: id,
        name = name,
        brand = brand,
        nutrition = nutrition.copy(fiber = nutrition.fiber ?: fiber)
    )
}

/**
 * The EasyCompra product an item is linked to in one supermarket, chosen by the user: the [chain],
 * its [productId] and [productName]. While [priceFromStore] and [nutritionFromStore] are true, the
 * price and nutrition values of the item there came from it and are refreshed from it; once the
 * user sets either by hand, it is left alone.
 */
data class StoreLink(
    val chain: String,
    val productId: String,
    val productName: String,
    val priceFromStore: Boolean = false,
    val nutritionFromStore: Boolean = false
)
