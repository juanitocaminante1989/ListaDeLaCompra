package com.example.listadelacompra.domain.model

/**
 * A recipe as read from what the user wrote, before it is reviewed in the editor and saved.
 * Anything the text didn't say is left empty ([name] blank, null numbers, empty lists) so the
 * assistant can ask for it instead of making it up.
 */
data class RecipeDraft(
    val name: String = "",
    val servings: Int? = null,
    val prepMinutes: Int? = null,
    val ingredients: List<DraftIngredient> = emptyList(),
    /** How it is made, one step each, in order. */
    val steps: List<String> = emptyList()
)

/**
 * An ingredient of a [RecipeDraft]: [quantity] and [unit] are null when the text didn't say them.
 * [itemId] is the catalogue item it stands for, once linked, so saving reuses it instead of
 * creating a look-alike. Without [itemId], [suggestedItemIds] are items it might be, best first,
 * for the user to confirm.
 */
data class DraftIngredient(
    val name: String,
    val quantity: Int? = null,
    val unit: ItemUnit? = null,
    val itemId: Long? = null,
    val suggestedItemIds: List<Long> = emptyList()
)

/** Something a [RecipeDraft] doesn't say, which the assistant asks for, in this order. */
enum class RecipeGap {
    NAME,
    INGREDIENTS,
    /** Some ingredients lack their quantity or unit. */
    QUANTITIES,
    SERVINGS,
    PREP_MINUTES,
    STEPS
}
