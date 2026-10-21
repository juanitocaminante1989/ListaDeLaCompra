package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.model.RecipeIngredientInput
import com.example.listadelacompra.domain.recipe.validServings
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.RecipeRepository
import com.example.listadelacompra.domain.repository.TransactionRunner

/**
 * Creates ([id] 0) or updates a recipe, trimming what the user typed and keeping [servings]
 * between 1 and [com.example.listadelacompra.domain.model.MAX_SERVINGS]. Returns the recipe id.
 *
 * An ingredient without item reuses the item with its name, or creates it with the ingredient's
 * unit, category and supermarkets. An existing item keeps its category and supermarkets and only
 * takes the ingredient's unit, in which the quantity is given.
 *
 * A new recipe also gets its shopping list, with its ingredients; see [CreateRecipeListUseCase].
 */
class SaveRecipeUseCase(
    private val recipeRepository: RecipeRepository,
    private val itemRepository: ItemRepository,
    private val createRecipeList: CreateRecipeListUseCase,
    private val transaction: TransactionRunner
) {
    suspend operator fun invoke(
        id: Long,
        name: String,
        instructions: String,
        prepMinutes: Int?,
        servings: Int,
        ingredients: List<RecipeIngredientInput>
    ): Long {
        val validIngredients = ingredients
            .map { it.copy(name = it.name.trim()) }
            .filter { it.name.isNotEmpty() && it.quantity > 0 }
        return transaction.run {
            val quantities = LinkedHashMap<Long, Int>()
            validIngredients.forEach { ingredient ->
                // Two ingredients ending up as the same item keep the last quantity.
                quantities[itemIdFor(ingredient)] = ingredient.quantity
            }
            val recipeName = name.trim()
            val recipeId = recipeRepository.saveRecipe(
                id = id,
                name = recipeName,
                instructions = instructions.trim(),
                prepMinutes = prepMinutes?.takeIf { it > 0 },
                servings = validServings(servings),
                ingredients = quantities
            )
            if (id == 0L) createRecipeList(recipeId, recipeName, quantities)
            recipeId
        }
    }

    private suspend fun itemIdFor(ingredient: RecipeIngredientInput): Long {
        val existingId = ingredient.itemId ?: itemRepository.findItemIdsByName(ingredient.name).firstOrNull()
        if (existingId != null) {
            itemRepository.setItemUnit(existingId, ingredient.unit)
            return existingId
        }
        return itemRepository.createItem(
            name = ingredient.name,
            unit = ingredient.unit,
            categoryId = ingredient.categoryId,
            listIds = emptySet(),
            supermarketIds = ingredient.supermarketIds
        )
    }
}
