package com.example.listadelacompra.domain.usecase.nutrition

import com.example.listadelacompra.domain.repository.ItemRepository

/**
 * Forgets the Open Food Facts product of an item, and its nutrition values with it: the general one
 * when [supermarketId] is null, or that of the item in that supermarket.
 */
class UnlinkItemNutritionUseCase(
    private val repository: ItemRepository
) {
    suspend operator fun invoke(itemId: Long, supermarketId: Long?) = repository.setItemNutrition(itemId, supermarketId, null)
}
