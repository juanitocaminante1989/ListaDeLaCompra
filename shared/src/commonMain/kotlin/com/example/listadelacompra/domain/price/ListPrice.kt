package com.example.listadelacompra.domain.price

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ShoppingItem

/** Sizes within this fraction of each other (224 g and 225 g) count as the same size. */
private const val SAME_SIZE_TOLERANCE = 0.02

/**
 * What an item is reckoned to cost when its supermarkets disagree: [packPrice] in euros for one
 * pack, and [pricePerKilogram] (or litre) when the sizes of the prices used are known.
 */
data class EstimatedPrice(
    val packPrice: Double,
    val pricePerKilogram: Double? = null
)

/**
 * The price an item is reckoned to cost from its prices in its supermarkets: if some size repeats
 * (sizes within 2 % count as the same, and prices without size are one more size), the mean of the
 * prices of that size; if several sizes repeat, the one that repeats most, and on a tie the smallest.
 * If no size repeats, the mean of every price. Null when there is no price.
 */
fun estimatedPrice(prices: Collection<ItemPrice>): EstimatedPrice? {
    if (prices.isEmpty()) return null
    val used = sizeGroups(prices).filter { it.size > 1 }.maxByOrNull { it.size } ?: prices.toList()
    return EstimatedPrice(
        packPrice = used.map { it.amount }.average(),
        pricePerKilogram = used.mapNotNull { it.pricePerKilogram }.takeIf { it.isNotEmpty() }?.average()
    )
}

/**
 * The prices split by size, smallest first and those without size last: each group starts at its
 * smallest size and takes the next ones up to 2 % bigger. [maxByOrNull] keeps the first on a tie,
 * so the smallest size wins and a size always wins over no size.
 */
private fun sizeGroups(prices: Collection<ItemPrice>): List<List<ItemPrice>> {
    val (sized, unsized) = prices.partition { it.grams != null && it.grams > 0 }
    val groups = mutableListOf<MutableList<ItemPrice>>()
    for (price in sized.sortedBy { it.grams }) {
        val group = groups.lastOrNull()
        if (group != null && price.grams!! <= group.first().grams!! * (1 + SAME_SIZE_TOLERANCE)) {
            group += price
        } else {
            groups += mutableListOf(price)
        }
    }
    return if (unsized.isEmpty()) groups else groups + listOf(unsized)
}

/**
 * What [quantity] of an item counted in [unit] is reckoned to cost at [price]: so many packs in
 * units or packs; by the price per kilogram in grams or kilograms, or one pack if the size is unknown.
 */
fun costOf(price: EstimatedPrice, quantity: Int, unit: ItemUnit): Double = when (unit) {
    ItemUnit.UNITS, ItemUnit.PACKS -> price.packPrice * quantity
    ItemUnit.GRAMS -> price.pricePerKilogram?.let { it * quantity / 1000 } ?: price.packPrice
    ItemUnit.KILOGRAMS -> price.pricePerKilogram?.let { it * quantity } ?: price.packPrice
}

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
 * The [ListTotal] of the items of a list not bought yet among [shoppingItems], each with its quantity
 * and unit in the list, priced with [estimatedPrice] from its prices in [items] (every item).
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
            total += costOf(price, item.quantity, item.unit)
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
