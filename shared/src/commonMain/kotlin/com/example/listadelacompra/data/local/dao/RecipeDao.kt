package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.listadelacompra.data.local.entity.RecipeEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientRow
import com.example.listadelacompra.data.local.entity.RecipeListEntity
import kotlinx.coroutines.flow.Flow

/**
 * Recipes (the `recipes` table), the items they need (the `recipe_ingredients` table) and the
 * shopping list made for each one (the `recipe_lists` table).
 */
@Dao
abstract class RecipeDao {

    @Query("SELECT * FROM recipes ORDER BY name COLLATE NOCASE ASC")
    abstract fun getRecipes(): Flow<List<RecipeEntity>>

    @Query(
        "SELECT ri.recipeId, ri.itemId, i.name, ri.quantity, i.unit, i.categoryId " +
            "FROM recipe_ingredients ri INNER JOIN products i ON i.id = ri.itemId ORDER BY i.name COLLATE NOCASE ASC"
    )
    abstract fun getIngredients(): Flow<List<RecipeIngredientRow>>

    @Query("SELECT * FROM recipe_lists")
    abstract fun getRecipeLists(): Flow<List<RecipeListEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRecipeList(recipeList: RecipeListEntity)

    @Insert
    abstract suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Query("UPDATE recipes SET name = :name, instructions = :instructions, prepMinutes = :prepMinutes, servings = :servings WHERE id = :id")
    abstract suspend fun updateRecipe(id: Long, name: String, instructions: String, prepMinutes: Int?, servings: Int)

    @Query("DELETE FROM recipes WHERE id = :id")
    abstract suspend fun deleteRecipe(id: Long)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    abstract suspend fun deleteIngredients(recipeId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertIngredient(ingredient: RecipeIngredientEntity)

    /**
     * Creates the recipe ([id] 0) at [now] or updates it, and makes it need exactly [ingredients]
     * (item id to quantity). Returns the recipe id.
     */
    @Transaction
    open suspend fun saveRecipe(
        id: Long,
        name: String,
        instructions: String,
        prepMinutes: Int?,
        servings: Int,
        ingredients: Map<Long, Int>,
        now: Long
    ): Long {
        val recipeId = if (id == 0L) {
            insertRecipe(RecipeEntity(name = name, instructions = instructions, prepMinutes = prepMinutes, servings = servings, createdAt = now))
        } else {
            updateRecipe(id, name, instructions, prepMinutes, servings)
            deleteIngredients(id)
            id
        }
        ingredients.forEach { (itemId, quantity) ->
            insertIngredient(RecipeIngredientEntity(recipeId = recipeId, itemId = itemId, quantity = quantity))
        }
        return recipeId
    }
}
