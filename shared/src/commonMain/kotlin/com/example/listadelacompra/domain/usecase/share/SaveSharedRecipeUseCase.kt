package com.example.listadelacompra.domain.usecase.share

import com.example.listadelacompra.domain.model.RecipeIngredientInput
import com.example.listadelacompra.domain.model.SharedRecipe
import com.example.listadelacompra.domain.repository.CategoryRepository
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.usecase.recipe.SaveRecipeUseCase

/**
 * Saves a recipe received from someone else as a new recipe, with its own list like any new one
 * (see [SaveRecipeUseCase]). Returns its id. Ingredients are joined to the user's items by name;
 * a new item goes in the category with the shared name, created if missing.
 */
class SaveSharedRecipeUseCase(
    private val saveRecipe: SaveRecipeUseCase,
    private val itemRepository: ItemRepository,
    private val categoryRepository: CategoryRepository
) {
    suspend operator fun invoke(recipe: SharedRecipe): Long {
        val categories = SharedCategories(categoryRepository)
        val ingredients = recipe.items.map { item ->
            val isNew = itemRepository.findItemIdsByName(item.name.trim()).isEmpty()
            RecipeIngredientInput(
                itemId = null,
                name = item.name,
                quantity = item.quantity,
                unit = item.unit,
                // An existing item keeps its own category, so none is created for it.
                categoryId = if (isNew && item.name.isNotBlank() && item.quantity > 0) categories.idFor(item.categoryName) else null
            )
        }
        return saveRecipe(
            id = 0,
            name = recipe.name,
            instructions = recipe.instructions,
            prepMinutes = recipe.prepMinutes,
            servings = recipe.servings,
            ingredients = ingredients
        )
    }
}
