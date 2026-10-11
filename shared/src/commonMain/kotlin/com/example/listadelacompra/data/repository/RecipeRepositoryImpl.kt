package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.RecipeDao
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeIngredientInput
import com.example.listadelacompra.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Clock

class RecipeRepositoryImpl(
    private val dao: RecipeDao
) : RecipeRepository {

    override fun getRecipes(): Flow<List<Recipe>> =
        combine(dao.getRecipes(), dao.getIngredients()) { recipes, ingredients ->
            val ingredientsByRecipe = ingredients.groupBy({ it.recipeId }, { it.toDomain() })
            recipes.map { it.toDomain(ingredientsByRecipe[it.id].orEmpty()) }
        }

    override suspend fun saveRecipe(
        id: Long,
        name: String,
        instructions: String,
        prepMinutes: Int?,
        ingredients: List<RecipeIngredientInput>
    ): Long = dao.saveRecipe(id, name, instructions, prepMinutes, ingredients, Clock.System.now().toEpochMilliseconds())

    override suspend fun deleteRecipe(id: Long) =
        dao.deleteRecipe(id)
}
