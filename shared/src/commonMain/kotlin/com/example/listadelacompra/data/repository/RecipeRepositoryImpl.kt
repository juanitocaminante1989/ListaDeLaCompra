package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.RecipeDao
import com.example.listadelacompra.data.local.entity.RecipeListEntity
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Clock

/**
 * Recipes, their ingredients and their shopping list over [RecipeDao]; new recipes are stamped
 * with the injected clock.
 */
class RecipeRepositoryImpl(
    private val dao: RecipeDao,
    private val clock: Clock
) : RecipeRepository {

    override fun getRecipes(): Flow<List<Recipe>> =
        combine(dao.getRecipes(), dao.getIngredients(), dao.getRecipeLists()) { recipes, ingredients, recipeLists ->
            val ingredientsByRecipe = ingredients.groupBy({ it.recipeId }, { it.toDomain() })
            val listByRecipe = recipeLists.associate { it.recipeId to it.listId }
            recipes.map { it.toDomain(ingredientsByRecipe[it.id].orEmpty(), listByRecipe[it.id]) }
        }

    override suspend fun saveRecipe(
        id: Long,
        name: String,
        instructions: String,
        prepMinutes: Int?,
        servings: Int,
        ingredients: Map<Long, Int>
    ): Long = dao.saveRecipe(id, name, instructions, prepMinutes, servings, ingredients, clock.now().toEpochMilliseconds())

    override suspend fun setRecipeList(recipeId: Long, listId: Long) =
        dao.insertRecipeList(RecipeListEntity(recipeId = recipeId, listId = listId))

    override suspend fun deleteRecipe(id: Long) =
        dao.deleteRecipe(id)
}
