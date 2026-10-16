package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.item.boughtItemIds
import com.example.listadelacompra.domain.repository.RecipeRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.ShoppingListRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlinx.coroutines.flow.first

/**
 * Creates the shopping list of the recipe [recipeId]: a list named [name] with each ingredient of
 * [quantities] (item id to quantity), which becomes the recipe's list. Returns the list id.
 *
 * An ingredient already bought in another list comes bought: it is the same item. No purchase is
 * recorded for it, since it was recorded when it was bought.
 */
class CreateRecipeListUseCase(
    private val recipeRepository: RecipeRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val shoppingItemRepository: ShoppingItemRepository,
    private val transaction: TransactionRunner
) {
    suspend operator fun invoke(recipeId: Long, name: String, quantities: Map<Long, Int>): Long =
        transaction.run {
            val listId = shoppingListRepository.createShoppingList(name.trim())
            val valid = quantities.filterValues { it > 0 }
            if (valid.isNotEmpty()) {
                val bought = shoppingItemRepository.getAllShoppingItems().first().boughtItemIds()
                shoppingItemRepository.addItemsToList(listId, valid)
                valid.keys.filter { it in bought }.forEach { itemId ->
                    shoppingItemRepository.setShoppingItemChecked(listId, itemId, true)
                }
            }
            recipeRepository.setRecipeList(recipeId, listId)
            listId
        }
}
