package com.example.listadelacompra.domain.model

/**
 * A recipe: the [ingredients] it needs, how it is made ([instructions], free text) and how long
 * the user estimates it takes ([prepMinutes], null if they didn't say).
 */
data class Recipe(
    val id: Long = 0,
    val name: String,
    val instructions: String = "",
    val prepMinutes: Int? = null,
    val ingredients: List<RecipeIngredient> = emptyList()
)

/** An item a recipe needs, [quantity] of it in the item's [unit]. */
data class RecipeIngredient(
    val itemId: Long,
    val name: String,
    val quantity: Int,
    val unit: ItemUnit = ItemUnit.UNITS,
    val categoryId: Long? = null
)

/**
 * An ingredient as entered when creating or editing a recipe. [itemId] is the existing item it
 * stands for; when null, an item named [name] is reused if there is one, or created with [unit],
 * [categoryId] and [supermarketIds] when the recipe is saved. An existing item only takes [unit].
 */
data class RecipeIngredientInput(
    val itemId: Long?,
    val name: String,
    val quantity: Int,
    val unit: ItemUnit,
    val categoryId: Long?,
    val supermarketIds: Set<Long> = emptySet()
)
