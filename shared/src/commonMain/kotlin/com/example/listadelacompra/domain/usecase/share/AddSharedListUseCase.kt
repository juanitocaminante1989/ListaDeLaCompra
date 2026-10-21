package com.example.listadelacompra.domain.usecase.share

import com.example.listadelacompra.domain.model.SharedList
import com.example.listadelacompra.domain.repository.CategoryRepository
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.ShoppingListRepository
import com.example.listadelacompra.domain.repository.TransactionRunner

/**
 * Adds a list received from someone else to the list [listId], or to a new list with its name when
 * null. Returns the id of the list.
 *
 * Each item reuses the user's item with the same name (ignoring case), which keeps its category
 * and supermarkets and only takes the unit, in which the quantity is given; otherwise it's created
 * in the category with the shared name, created too if missing. Items already in the list are left
 * as they are, and two shared items with the same name keep the last quantity.
 */
class AddSharedListUseCase(
    private val shoppingListRepository: ShoppingListRepository,
    private val itemRepository: ItemRepository,
    private val shoppingItemRepository: ShoppingItemRepository,
    private val categoryRepository: CategoryRepository,
    private val transaction: TransactionRunner
) {
    suspend operator fun invoke(list: SharedList, listId: Long?): Long = transaction.run {
        val targetId = listId ?: shoppingListRepository.createShoppingList(list.name.trim())
        val categories = SharedCategories(categoryRepository)
        val quantities = LinkedHashMap<Long, Int>()
        list.items
            .map { it.copy(name = it.name.trim()) }
            .filter { it.name.isNotEmpty() && it.quantity > 0 }
            .forEach { item ->
                val existingId = itemRepository.findItemIdsByName(item.name).firstOrNull()
                val itemId = if (existingId != null) {
                    itemRepository.setItemUnit(existingId, item.unit)
                    existingId
                } else {
                    itemRepository.createItem(
                        name = item.name,
                        unit = item.unit,
                        categoryId = categories.idFor(item.categoryName),
                        listIds = emptySet(),
                        supermarketIds = emptySet()
                    )
                }
                quantities[itemId] = item.quantity
            }
        if (quantities.isNotEmpty()) shoppingItemRepository.addItemsToList(targetId, quantities)
        targetId
    }
}
