package com.example.listadelacompra.data.backup

import com.example.listadelacompra.domain.model.DEFAULT_SERVINGS
import kotlinx.serialization.Serializable

/**
 * Contents of an export file: every table with its ids, so the relations between rows survive.
 * Kept apart from the Room entities so the file format doesn't change with the database schema;
 * bump [CURRENT_VERSION] when it has to.
 */
@Serializable
data class BackupData(
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long,
    val lists: List<BackupList> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val items: List<BackupItem> = emptyList(),
    val listItems: List<BackupListItem> = emptyList(),
    val supermarkets: List<BackupSupermarket> = emptyList(),
    val supermarketItems: List<BackupSupermarketItem> = emptyList(),
    val purchases: List<BackupPurchase> = emptyList(),
    val recipes: List<BackupRecipe> = emptyList(),
    val recipeIngredients: List<BackupRecipeIngredient> = emptyList(),
    val recipeLists: List<BackupRecipeList> = emptyList(),
    val mealPlan: List<BackupMealPlanEntry> = emptyList(),
    val recurringMeals: List<BackupRecurringMeal> = emptyList(),
    val recurringMealSkips: List<BackupRecurringMealSkip> = emptyList()
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

/** A shopping list in an export file. */
@Serializable
data class BackupList(val id: Long, val name: String, val createdAt: Long)

/** A category in an export file. */
@Serializable
data class BackupCategory(val id: Long, val name: String)

/**
 * [unit] is the name of an [com.example.listadelacompra.domain.model.ItemUnit]. [createdAt] is
 * missing in files exported before items had a creation date, and [nutrition] in those exported
 * before items could be linked to Open Food Facts, or when the item isn't linked.
 */
@Serializable
data class BackupItem(
    val id: Long,
    val name: String,
    val unit: String,
    val categoryId: Long? = null,
    val createdAt: Long? = null,
    val nutrition: BackupNutrition? = null
)

/**
 * The Open Food Facts product an item is linked to, in general or in a supermarket, in an export
 * file: its barcode [code], name, brand and values per 100 g or ml (kcal and grams).
 */
@Serializable
data class BackupNutrition(
    val code: String,
    val name: String? = null,
    val brand: String? = null,
    val energyKcal: Double? = null,
    val fat: Double? = null,
    val saturatedFat: Double? = null,
    val carbohydrates: Double? = null,
    val sugars: Double? = null,
    val fiber: Double? = null,
    val proteins: Double? = null,
    val salt: Double? = null
)

/** The membership of an item in a list in an export file, with its quantity and bought state. */
@Serializable
data class BackupListItem(val listId: Long, val itemId: Long, val quantity: Int, val isChecked: Boolean)

/** A supermarket in an export file. */
@Serializable
data class BackupSupermarket(val id: Long, val name: String)

/**
 * An item being available in a supermarket, in an export file. [nutrition] is the item's Open Food
 * Facts product in that supermarket, [price] what it costs there and [store] the EasyCompra product
 * it is linked to there, with whether that price and product came from it; each missing when it
 * has none, or in files exported before.
 */
@Serializable
data class BackupSupermarketItem(
    val supermarketId: Long,
    val itemId: Long,
    val nutrition: BackupNutrition? = null,
    val price: BackupPrice? = null,
    val store: BackupStoreLink? = null,
    val priceFromStore: Boolean = false,
    val nutritionFromStore: Boolean = false
)

/** The EasyCompra product an item is linked to in a supermarket, in an export file. */
@Serializable
data class BackupStoreLink(val chain: String, val productId: String, val productName: String? = null)

/**
 * What an item costs in a supermarket, in an export file: [amount] euros for [grams] g or ml (null
 * when per unit), seen on [date] (days since 1970-01-01).
 */
@Serializable
data class BackupPrice(val amount: Double, val grams: Double? = null, val date: Long)

/** A purchase record in an export file; [listId] is null if its list was deleted. */
@Serializable
data class BackupPurchase(val id: Long, val itemId: Long, val listId: Long? = null, val purchasedAt: Long)

/** A recipe in an export file. */
@Serializable
data class BackupRecipe(
    val id: Long,
    val name: String,
    val instructions: String = "",
    val prepMinutes: Int? = null,
    val createdAt: Long,
    /** Missing in files exported before recipes said how many people they are for. */
    val servings: Int = DEFAULT_SERVINGS
)

/** An item a recipe needs, in an export file. */
@Serializable
data class BackupRecipeIngredient(val recipeId: Long, val itemId: Long, val quantity: Int)

/** The shopping list made for a recipe, in an export file. */
@Serializable
data class BackupRecipeList(val recipeId: Long, val listId: Long)

/** [date] is in days since 1970-01-01; [meal] is the name of a [com.example.listadelacompra.domain.model.MealType]. */
@Serializable
data class BackupMealPlanEntry(val id: Long, val date: Long, val meal: String, val recipeId: Long)

/** [dayOfWeek] is ISO (1 Monday … 7 Sunday); dates are days since 1970-01-01. */
@Serializable
data class BackupRecurringMeal(
    val id: Long,
    val dayOfWeek: Int,
    val meal: String,
    val recipeId: Long,
    val startDate: Long,
    val endDate: Long? = null
)

/** A day a recurring meal is skipped, in an export file; [date] is in days since 1970-01-01. */
@Serializable
data class BackupRecurringMealSkip(val recurringId: Long, val date: Long)
