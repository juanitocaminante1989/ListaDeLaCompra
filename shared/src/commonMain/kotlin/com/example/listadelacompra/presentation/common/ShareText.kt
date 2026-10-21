package com.example.listadelacompra.presentation.common

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.presentation.recipedetail.cookingSteps

/**
 * The plain text shared for a list: its [listName] and then one line per item of [items] with its
 * [quantity] ("- Leche (2 unidades)"), in the order given.
 */
suspend fun shoppingListShareText(
    listName: String,
    items: List<ShoppingItem>,
    quantity: suspend (unit: ItemUnit, quantity: Int) -> String
): String = buildString {
    append(listName)
    items.forEach { append("\n- ").append(it.name).append(" (").append(quantity(it.unit, it.quantity)).append(')') }
}

/**
 * The text shared as a link in the app's own format: the [name] of what is shared, so the receiver
 * knows what it is before opening it, and the [link].
 */
fun appLinkShareText(name: String, link: String): String = "$name\n$link"

/**
 * The plain text shared for a recipe: its name, its [prepTime] and the people its quantities are
 * for ([servings]) when given, every ingredient with
 * its [quantity] under [ingredientsTitle] and the numbered steps of its instructions under
 * [stepsTitle]. Sections with nothing in them are left out.
 */
suspend fun recipeShareText(
    recipe: Recipe,
    prepTime: String?,
    servings: String?,
    ingredientsTitle: String,
    stepsTitle: String,
    quantity: suspend (unit: ItemUnit, quantity: Int) -> String
): String = buildString {
    append(recipe.name)
    if (prepTime != null) append('\n').append(prepTime)
    if (servings != null) append('\n').append(servings)
    if (recipe.ingredients.isNotEmpty()) {
        append("\n\n").append(ingredientsTitle).append(':')
        recipe.ingredients.forEach { append("\n- ").append(it.name).append(" (").append(quantity(it.unit, it.quantity)).append(')') }
    }
    val steps = cookingSteps(recipe.instructions)
    if (steps.isNotEmpty()) {
        append("\n\n").append(stepsTitle).append(':')
        steps.forEachIndexed { index, step -> append('\n').append(index + 1).append(". ").append(step) }
    }
}
