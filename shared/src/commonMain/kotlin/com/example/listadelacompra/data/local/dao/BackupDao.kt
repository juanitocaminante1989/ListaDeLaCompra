package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.MealPlanEntryEntity
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.local.entity.RecipeEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientEntity
import com.example.listadelacompra.data.local.entity.RecipeListEntity
import com.example.listadelacompra.data.local.entity.RecurringMealEntity
import com.example.listadelacompra.data.local.entity.RecurringMealSkipEntity
import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.data.local.entity.SupermarketEntity
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity

/** The rows of every table with user data, as exported and imported. */
data class BackupTables(
    val lists: List<ShoppingListEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val items: List<ItemEntity> = emptyList(),
    val listItems: List<ListItemEntity> = emptyList(),
    val supermarkets: List<SupermarketEntity> = emptyList(),
    val supermarketItems: List<SupermarketItemEntity> = emptyList(),
    val purchases: List<PurchaseEntity> = emptyList(),
    val recipes: List<RecipeEntity> = emptyList(),
    val recipeIngredients: List<RecipeIngredientEntity> = emptyList(),
    val recipeLists: List<RecipeListEntity> = emptyList(),
    val mealPlan: List<MealPlanEntryEntity> = emptyList(),
    val recurringMeals: List<RecurringMealEntity> = emptyList(),
    val recurringMealSkips: List<RecurringMealSkipEntity> = emptyList()
)

/** Reads every table at once and replaces them all, keeping the ids, to export and import the data. */
@Dao
abstract class BackupDao {

    @Query("SELECT * FROM shopping_lists ORDER BY id ASC")
    abstract suspend fun getLists(): List<ShoppingListEntity>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    abstract suspend fun getCategories(): List<CategoryEntity>

    @Query("SELECT * FROM products ORDER BY id ASC")
    abstract suspend fun getItems(): List<ItemEntity>

    @Query("SELECT * FROM list_items")
    abstract suspend fun getListItems(): List<ListItemEntity>

    @Query("SELECT * FROM supermarkets ORDER BY id ASC")
    abstract suspend fun getSupermarkets(): List<SupermarketEntity>

    @Query("SELECT * FROM supermarket_items")
    abstract suspend fun getSupermarketItems(): List<SupermarketItemEntity>

    @Query("SELECT * FROM purchases ORDER BY id ASC")
    abstract suspend fun getPurchases(): List<PurchaseEntity>

    @Query("SELECT * FROM recipes ORDER BY id ASC")
    abstract suspend fun getRecipes(): List<RecipeEntity>

    @Query("SELECT * FROM recipe_ingredients")
    abstract suspend fun getRecipeIngredients(): List<RecipeIngredientEntity>

    @Query("SELECT * FROM recipe_lists")
    abstract suspend fun getRecipeLists(): List<RecipeListEntity>

    @Query("SELECT * FROM meal_plan ORDER BY id ASC")
    abstract suspend fun getMealPlan(): List<MealPlanEntryEntity>

    @Query("SELECT * FROM meal_plan_recurring ORDER BY id ASC")
    abstract suspend fun getRecurringMeals(): List<RecurringMealEntity>

    @Query("SELECT * FROM meal_plan_recurring_skips")
    abstract suspend fun getRecurringMealSkips(): List<RecurringMealSkipEntity>

    /** Every table, read in one transaction so the rows agree with each other. */
    @Transaction
    open suspend fun getAll(): BackupTables = BackupTables(
        lists = getLists(),
        categories = getCategories(),
        items = getItems(),
        listItems = getListItems(),
        supermarkets = getSupermarkets(),
        supermarketItems = getSupermarketItems(),
        purchases = getPurchases(),
        recipes = getRecipes(),
        recipeIngredients = getRecipeIngredients(),
        recipeLists = getRecipeLists(),
        mealPlan = getMealPlan(),
        recurringMeals = getRecurringMeals(),
        recurringMealSkips = getRecurringMealSkips()
    )

    @Insert
    abstract suspend fun insertLists(lists: List<ShoppingListEntity>)

    @Insert
    abstract suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert
    abstract suspend fun insertItems(items: List<ItemEntity>)

    @Insert
    abstract suspend fun insertListItems(listItems: List<ListItemEntity>)

    @Insert
    abstract suspend fun insertSupermarkets(supermarkets: List<SupermarketEntity>)

    @Insert
    abstract suspend fun insertSupermarketItems(supermarketItems: List<SupermarketItemEntity>)

    @Insert
    abstract suspend fun insertPurchases(purchases: List<PurchaseEntity>)

    @Insert
    abstract suspend fun insertRecipes(recipes: List<RecipeEntity>)

    @Insert
    abstract suspend fun insertRecipeIngredients(recipeIngredients: List<RecipeIngredientEntity>)

    @Insert
    abstract suspend fun insertRecipeLists(recipeLists: List<RecipeListEntity>)

    @Insert
    abstract suspend fun insertMealPlan(mealPlan: List<MealPlanEntryEntity>)

    @Insert
    abstract suspend fun insertRecurringMeals(recurringMeals: List<RecurringMealEntity>)

    @Insert
    abstract suspend fun insertRecurringMealSkips(recurringMealSkips: List<RecurringMealSkipEntity>)

    /** Purchases and the cross tables can't exist without the rows these point to. */
    @Query(
        "SELECT NOT EXISTS (SELECT 1 FROM shopping_lists) AND NOT EXISTS (SELECT 1 FROM categories) " +
            "AND NOT EXISTS (SELECT 1 FROM products) AND NOT EXISTS (SELECT 1 FROM supermarkets) " +
            "AND NOT EXISTS (SELECT 1 FROM recipes)"
    )
    abstract suspend fun isEmpty(): Boolean

    @Query("DELETE FROM meal_plan_recurring_skips")
    abstract suspend fun deleteRecurringMealSkips()

    @Query("DELETE FROM meal_plan_recurring")
    abstract suspend fun deleteRecurringMeals()

    @Query("DELETE FROM meal_plan")
    abstract suspend fun deleteMealPlan()

    @Query("DELETE FROM recipe_lists")
    abstract suspend fun deleteRecipeLists()

    @Query("DELETE FROM recipe_ingredients")
    abstract suspend fun deleteRecipeIngredients()

    @Query("DELETE FROM recipes")
    abstract suspend fun deleteRecipes()

    @Query("DELETE FROM purchases")
    abstract suspend fun deletePurchases()

    @Query("DELETE FROM supermarket_items")
    abstract suspend fun deleteSupermarketItems()

    @Query("DELETE FROM list_items")
    abstract suspend fun deleteListItems()

    @Query("DELETE FROM supermarkets")
    abstract suspend fun deleteSupermarkets()

    @Query("DELETE FROM products")
    abstract suspend fun deleteItems()

    @Query("DELETE FROM categories")
    abstract suspend fun deleteCategories()

    @Query("DELETE FROM shopping_lists")
    abstract suspend fun deleteLists()

    /**
     * Deletes everything and inserts the given rows, children after their parents. A row pointing
     * to a missing parent fails the foreign key and rolls the whole import back.
     */
    @Transaction
    open suspend fun replaceAll(tables: BackupTables) {
        deleteRecurringMealSkips()
        deleteRecurringMeals()
        deleteMealPlan()
        deleteRecipeLists()
        deleteRecipeIngredients()
        deleteRecipes()
        deletePurchases()
        deleteSupermarketItems()
        deleteListItems()
        deleteSupermarkets()
        deleteItems()
        deleteCategories()
        deleteLists()

        insertAll(tables)
    }

    /**
     * Inserts the given rows, as [replaceAll], only if there is no data yet; checked in the same
     * transaction so nothing written meanwhile is mixed with them. Returns whether they were inserted.
     */
    @Transaction
    open suspend fun insertAllIfEmpty(tables: BackupTables): Boolean {
        if (!isEmpty()) return false
        insertAll(tables)
        return true
    }

    private suspend fun insertAll(tables: BackupTables) {
        insertLists(tables.lists)
        insertCategories(tables.categories)
        insertItems(tables.items)
        insertListItems(tables.listItems)
        insertSupermarkets(tables.supermarkets)
        insertSupermarketItems(tables.supermarketItems)
        insertPurchases(tables.purchases)
        insertRecipes(tables.recipes)
        insertRecipeIngredients(tables.recipeIngredients)
        insertRecipeLists(tables.recipeLists)
        insertMealPlan(tables.mealPlan)
        insertRecurringMeals(tables.recurringMeals)
        insertRecurringMealSkips(tables.recurringMealSkips)
    }
}
