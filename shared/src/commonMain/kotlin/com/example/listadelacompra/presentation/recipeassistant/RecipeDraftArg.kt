package com.example.listadelacompra.presentation.recipeassistant

import com.example.listadelacompra.domain.model.DraftIngredient
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.RecipeDraft
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A [RecipeDraft] as it travels to the editor in its route, so it survives the process being recreated. */
@Serializable
private data class RecipeDraftArg(
    val name: String,
    val servings: Int? = null,
    val prepMinutes: Int? = null,
    val ingredients: List<DraftIngredientArg> = emptyList(),
    val steps: List<String> = emptyList()
)

/** A [DraftIngredient] inside [RecipeDraftArg]. */
@Serializable
private data class DraftIngredientArg(
    val name: String,
    val quantity: Int? = null,
    val unit: ItemUnit? = null,
    val itemId: Long? = null,
    val suggestedItemIds: List<Long> = emptyList()
)

private val json = Json { ignoreUnknownKeys = true }

/** [draft] as the text the editor's route carries. */
fun encodeRecipeDraft(draft: RecipeDraft): String = json.encodeToString(
    RecipeDraftArg(
        name = draft.name,
        servings = draft.servings,
        prepMinutes = draft.prepMinutes,
        ingredients = draft.ingredients.map { DraftIngredientArg(it.name, it.quantity, it.unit, it.itemId, it.suggestedItemIds) },
        steps = draft.steps
    )
)

/** The draft [encodeRecipeDraft] made of [text], or null when there is none or it can't be read. */
fun decodeRecipeDraft(text: String?): RecipeDraft? {
    if (text.isNullOrEmpty()) return null
    val arg = runCatching { json.decodeFromString<RecipeDraftArg>(text) }.getOrNull() ?: return null
    return RecipeDraft(
        name = arg.name,
        servings = arg.servings,
        prepMinutes = arg.prepMinutes,
        ingredients = arg.ingredients.map { DraftIngredient(it.name, it.quantity, it.unit, it.itemId, it.suggestedItemIds) },
        steps = arg.steps
    )
}
