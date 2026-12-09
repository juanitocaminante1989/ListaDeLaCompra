package com.example.listadelacompra.data.local.entity

/**
 * The EasyCompra product an item is linked to in a supermarket, as columns embedded in
 * `supermarket_items` (v16): the [storeChain] whose catalog it is in (`mercadona`, `dia`…), its id
 * there ([storeProductId], like `mercadona_20221`) and its name when linked. All nullable, so rows
 * that aren't linked keep them empty.
 */
data class StoreLinkColumns(
    val storeChain: String? = null,
    val storeProductId: String? = null,
    val storeProductName: String? = null
)
