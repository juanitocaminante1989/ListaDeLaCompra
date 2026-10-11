package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.RecipeEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientRow
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.RecipeIngredientInput
import kotlinx.coroutines.flow.Flow

/** Recipes (the `recipes` table) and the items they need (the `recipe_ingredients` table). */
@Dao
abstract class RecipeDao {

    @Query("SELECT * FROM recipes ORDER BY name COLLATE NOCASE ASC")
    abstract fun getRecipes(): Flow<List<RecipeEntity>>

    @Query(
        "SELECT ri.recipeId, ri.itemId, i.name, ri.quantity, i.unit, i.categoryId " +
            "FROM recipe_ingredients ri INNER JOIN items i ON i.id = ri.itemId ORDER BY i.name COLLATE NOCASE ASC"
    )
    abstract fun getIngredients(): Flow<List<RecipeIngredientRow>>

    @Insert
    abstract suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Query("UPDATE recipes SET name = :name, instructions = :instructions, prepMinutes = :prepMinutes WHERE id = :id")
    abstract suspend fun updateRecipe(id: Long, name: String, instructions: String, prepMinutes: Int?)

    @Query("DELETE FROM recipes WHERE id = :id")
    abstract suspend fun deleteRecipe(id: Long)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    abstract suspend fun deleteIngredients(recipeId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertIngredient(ingredient: RecipeIngredientEntity)

    @Query("SELECT id FROM items WHERE name = :name COLLATE NOCASE ORDER BY id ASC LIMIT 1")
    abstract suspend fun findItemIdByName(name: String): Long?

    @Insert
    abstract suspend fun insertItem(item: ItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSupermarketItem(supermarketItem: SupermarketItemEntity)

    @Query("UPDATE items SET unit = :unit WHERE id = :id")
    abstract suspend fun updateItemUnit(id: Long, unit: ItemUnit)

    /**
     * Creates the recipe ([id] 0) or updates it, and makes it need exactly [ingredients]. An
     * ingredient without item reuses the item with its name, or creates it at [now] with the
     * ingredient's unit, category and supermarkets. An existing item keeps its category and
     * supermarkets and only takes the ingredient's unit, in which the quantity is given. Returns
     * the recipe id.
     */
    @Transaction
    open suspend fun saveRecipe(
        id: Long,
        name: String,
        instructions: String,
        prepMinutes: Int?,
        ingredients: List<RecipeIngredientInput>,
        now: Long
    ): Long {
        val recipeId = if (id == 0L) {
            insertRecipe(RecipeEntity(name = name, instructions = instructions, prepMinutes = prepMinutes, createdAt = now))
        } else {
            updateRecipe(id, name, instructions, prepMinutes)
            deleteIngredients(id)
            id
        }
        ingredients.forEach { ingredient ->
            val existingId = ingredient.itemId ?: findItemIdByName(ingredient.name)
            val itemId = if (existingId != null) {
                updateItemUnit(existingId, ingredient.unit)
                existingId
            } else {
                insertItem(ItemEntity(name = ingredient.name, unit = ingredient.unit, categoryId = ingredient.categoryId, createdAt = now))
                    .also { newId ->
                        ingredient.supermarketIds.forEach {
                            insertSupermarketItem(SupermarketItemEntity(supermarketId = it, itemId = newId))
                        }
                    }
            }
            // Two ingredients ending up as the same item keep the last quantity.
            insertIngredient(RecipeIngredientEntity(recipeId = recipeId, itemId = itemId, quantity = ingredient.quantity))
        }
        return recipeId
    }
}
