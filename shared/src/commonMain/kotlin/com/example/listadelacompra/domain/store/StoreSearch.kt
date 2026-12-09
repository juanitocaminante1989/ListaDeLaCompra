package com.example.listadelacompra.domain.store

import com.example.listadelacompra.domain.model.StoreChain
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.nutrition.isSameStore
import com.example.listadelacompra.domain.nutrition.normalized

/**
 * The chain among [chains] that the supermarket called [supermarketName] is, matched by name like
 * Open Food Facts shops ("Mercadona Online" is "Mercadona"); null when none or more than one is.
 */
fun chainOf(supermarketName: String, chains: List<StoreChain>): StoreChain? =
    chains.filter { isSameStore(it.name, supermarketName) }.singleOrNull()

/**
 * The products among [products] whose name (or brand) has every word of [query], ignoring case
 * and accents, at most [limit]: first the one with the [barcode] the item already has, if any,
 * then those whose name starts like the query, then the shortest names (the plainest products).
 * A blank query only finds the barcode.
 */
fun searchStoreProducts(products: List<StoreProduct>, query: String, barcode: String?, limit: Int = 30): List<StoreProduct> {
    val words = query.normalized().split(' ').filter { it.isNotEmpty() }
    val sameBarcode = barcode?.let { code -> products.filter { it.barcode == code } }.orEmpty()
    if (words.isEmpty()) return sameBarcode.take(limit)
    val matches = products
        .asSequence()
        .filter { it !in sameBarcode }
        .map { it to "${it.name} ${it.brand.orEmpty()}".normalized() }
        .filter { (_, text) -> words.all { word -> " $text".contains(" $word") } }
        .sortedWith(
            compareBy<Pair<StoreProduct, String>> { (_, text) -> if (text.startsWith(words.first())) 0 else 1 }
                .thenBy { (product, _) -> product.name.length }
        )
        .map { it.first }
        .take(limit)
        .toList()
    return (sameBarcode + matches).take(limit)
}
