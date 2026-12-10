package com.example.listadelacompra.domain.price

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ShoppingItem

/**
 * The price an item is reckoned to cost from its prices in its supermarkets: the mean of all of
 * them, whatever their size. Null when there is no price.
 */
fun estimatedPrice(prices: Collection<ItemPrice>): Double? =
    if (prices.isEmpty()) null else prices.map { it.amount }.average()

/**
 * What is still to buy in a list is reckoned to cost: [total] in euros of the [pricedCount] pending
 * items with some price; the [unpricedCount] without any are left out.
 */
data class ListTotal(
    val total: Double,
    val pricedCount: Int,
    val unpricedCount: Int
)

/**
 * The [ListTotal] of the items of a list not bought yet among [shoppingItems]: the sum of the
 * [estimatedPrice] of each, from its prices in [items] (every item), whatever its quantity.
 */
fun pendingTotal(shoppingItems: List<ShoppingItem>, items: List<Item>): ListTotal {
    val pricesById = items.associate { it.id to it.supermarketPrices.values }
    var total = 0.0
    var priced = 0
    var unpriced = 0
    for (item in shoppingItems.filter { !it.isChecked }) {
        val price = estimatedPrice(pricesById[item.id].orEmpty())
        if (price == null) {
            unpriced++
        } else {
            priced++
            total += price
        }
    }
    return ListTotal(total, priced, unpriced)
}

/** What an item costs in the supermarket [supermarketId], called [supermarketName]. */
data class SupermarketItemPrice(
    val supermarketId: Long,
    val supermarketName: String,
    val price: ItemPrice
)

/**
 * An item's [prices] (by supermarket id) in the order they are shown: those of the [preferred]
 * supermarkets first (the ones the user is filtering by), then the cheapest pack first, and by
 * supermarket name on a tie. Prices of supermarkets missing from [supermarketNames] are left out.
 */
fun orderedPrices(
    prices: Map<Long, ItemPrice>,
    supermarketNames: Map<Long, String>,
    preferred: Set<Long> = emptySet()
): List<SupermarketItemPrice> =
    prices.mapNotNull { (id, price) -> supermarketNames[id]?.let { SupermarketItemPrice(id, it, price) } }
        .sortedWith(
            compareBy<SupermarketItemPrice> { it.supermarketId !in preferred }
                .thenBy { it.price.amount }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.supermarketName }
        )
