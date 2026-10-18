package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList
import kotlinx.datetime.LocalDate

/** Where an ingredient stands in the list it is compared with. */
enum class IngredientStatus {
    /** Not in the list: it has to be added. */
    MISSING,
    /** In the list, still to buy. */
    IN_LIST,
    /** In the list and already bought. */
    BOUGHT
}

/** Status of [itemId] in a list whose items are [listItems] (by item id). */
fun ingredientStatus(itemId: Long, listItems: Map<Long, ShoppingItem>): IngredientStatus {
    val item = listItems[itemId] ?: return IngredientStatus.MISSING
    return if (item.isChecked) IngredientStatus.BOUGHT else IngredientStatus.IN_LIST
}

/**
 * The list recipes are compared with: the one the user chose ([savedId]) if it still exists,
 * otherwise the first of [lists] (the newest); null when there are no lists.
 */
fun referenceList(lists: List<ShoppingList>, savedId: Long?): ShoppingList? =
    lists.firstOrNull { it.id == savedId } ?: lists.firstOrNull()

/** How many ingredients of [recipe] are not bought yet in a list whose items are [listItems] (by item id). */
fun notBoughtCount(recipe: Recipe, listItems: Map<Long, ShoppingItem>): Int =
    recipe.ingredients.count { ingredientStatus(it.itemId, listItems) != IngredientStatus.BOUGHT }

/**
 * The list one recipe is compared with: its own ([recipeListId]) if it has one that still exists,
 * otherwise the [referenceList] shared with the diet.
 */
fun recipeList(lists: List<ShoppingList>, recipeListId: Long?, savedId: Long?): ShoppingList? =
    lists.firstOrNull { it.id == recipeListId } ?: referenceList(lists, savedId)

/** A recipe of the diet that needs an ingredient, and the [dates] it is planned for. */
data class NeedSource(val recipeId: Long, val recipeName: String, val dates: List<LocalDate>)

/**
 * An item the planned recipes need: [quantity] adds up what every planned recipe needs of it
 * (a recipe planned twice counts twice), and [sources] says which recipes and when.
 */
data class IngredientNeed(
    val itemId: Long,
    val name: String,
    val unit: ItemUnit,
    val categoryId: Long?,
    val quantity: Int,
    val status: IngredientStatus,
    val sources: List<NeedSource>
)

/**
 * Every item the recipes of [entries] need, compared with the items of the reference list
 * ([listItems], empty when there is no list, so everything is missing). Sorted by name.
 */
fun ingredientNeeds(
    entries: List<MealPlanEntry>,
    recipes: List<Recipe>,
    listItems: List<ShoppingItem>
): List<IngredientNeed> {
    val recipesById = recipes.associateBy { it.id }
    val itemsInList = listItems.associateBy { it.id }
    val plannedRecipes = entries.mapNotNull { entry -> recipesById[entry.recipeId]?.let { entry to it } }
    return plannedRecipes
        .flatMap { (entry, recipe) -> recipe.ingredients.map { Triple(it, recipe, entry.date) } }
        .groupBy { (ingredient, _, _) -> ingredient.itemId }
        .map { (itemId, uses) ->
            val ingredient = uses.first().first
            IngredientNeed(
                itemId = itemId,
                name = ingredient.name,
                unit = ingredient.unit,
                categoryId = ingredient.categoryId,
                quantity = uses.sumOf { (use, _, _) -> use.quantity },
                status = ingredientStatus(itemId, itemsInList),
                sources = uses
                    .groupBy({ (_, recipe, _) -> recipe }, { (_, _, date) -> date })
                    .map { (recipe, dates) -> NeedSource(recipe.id, recipe.name, dates.distinct().sorted()) }
            )
        }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
}
