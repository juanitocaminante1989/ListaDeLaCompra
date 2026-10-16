package com.example.listadelacompra.domain.item

import com.example.listadelacompra.domain.model.ShoppingItem

/**
 * Items are shared by every list they are in, and so is being bought: these items with
 * [ShoppingItem.isChecked] true when the item is bought in any of [allItems] (every item of every list).
 */
fun List<ShoppingItem>.withSharedBoughtState(allItems: List<ShoppingItem>): List<ShoppingItem> {
    val bought = allItems.boughtItemIds()
    return map { if (!it.isChecked && it.id in bought) it.copy(isChecked = true) else it }
}

/** Ids of the items bought in some list, among [this] (items of any lists). */
fun List<ShoppingItem>.boughtItemIds(): Set<Long> = filter { it.isChecked }.mapTo(HashSet()) { it.id }
