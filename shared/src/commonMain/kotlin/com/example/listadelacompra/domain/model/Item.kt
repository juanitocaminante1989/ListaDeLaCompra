package com.example.listadelacompra.domain.model

/**
 * An item on its own. It can be in no list or in several; [listIds] are the lists it is in and
 * [supermarketIds] the supermarkets where it can be bought. [createdAt] is in epoch milliseconds.
 * [nutrition] is the Open Food Facts product it was linked to in general, with its values; null
 * until the user links one. [supermarketNutrition] is the product it was linked to in each of its
 * supermarkets (by supermarket id), since the same item may be a different product in each.
 * [supermarketPrices] is what it costs in each of its supermarkets that has a price (by id).
 */
data class Item(
    val id: Long = 0,
    val name: String,
    val unit: ItemUnit = ItemUnit.UNITS,
    val categoryId: Long? = null,
    val listIds: Set<Long> = emptySet(),
    val supermarketIds: Set<Long> = emptySet(),
    val createdAt: Long = 0,
    val nutrition: NutritionProduct? = null,
    val supermarketNutrition: Map<Long, NutritionProduct> = emptyMap(),
    val supermarketPrices: Map<Long, ItemPrice> = emptyMap()
) {
    /**
     * The barcode of what the item is in the supermarket [supermarketId]: its product there, or
     * else its general one; null when it is linked to neither.
     */
    fun productCodeIn(supermarketId: Long): String? =
        supermarketNutrition[supermarketId]?.code ?: nutrition?.code
}
