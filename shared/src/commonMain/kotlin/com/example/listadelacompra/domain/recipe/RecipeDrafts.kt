package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.DraftIngredient
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.MAX_SERVINGS
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.model.RecipeGap
import com.example.listadelacompra.domain.nutrition.normalized

/** The most minutes a recipe can take, as the editor's field allows (four digits). */
private const val MAX_PREP_MINUTES = 9_999

/**
 * This draft with what the recipe can't hold taken out: texts trimmed; servings outside 1–99 and
 * minutes outside 1–9999 forgotten (so they are asked for, not clamped to a made-up value);
 * ingredients without a name dropped; a quantity of 0 or less forgotten; blank steps dropped; an
 * ingredient named like an earlier one (ignoring case, accents and plural) dropped, so no item
 * is twice in the recipe.
 */
fun RecipeDraft.cleaned(): RecipeDraft = RecipeDraft(
    name = name.trim(),
    servings = servings?.takeIf { it in 1..MAX_SERVINGS },
    prepMinutes = prepMinutes?.takeIf { it in 1..MAX_PREP_MINUTES },
    ingredients = ingredients
        .map { it.copy(name = it.name.trim(), quantity = it.quantity?.takeIf { quantity -> quantity > 0 }) }
        .filter { it.name.isNotEmpty() }
        .fold(emptyList()) { kept, ingredient ->
            if (kept.any { sameName(it.name, ingredient.name) }) kept else kept + ingredient
        },
    steps = steps.map { it.trim() }.filter { it.isNotEmpty() }
)

/**
 * This draft with each ingredient linked to the catalogue item of the same name (ignoring case,
 * accents and a plural "s"/"es"), so saving reuses "Tomate" for "tomates" instead of creating a
 * second item. A linked ingredient takes the item's name and, when it has none, its unit. Two
 * ingredients that end up as the same item keep only the first.
 */
fun RecipeDraft.linkedTo(items: List<Item>): RecipeDraft {
    val linked = ingredients.map { ingredient ->
        val item = items.firstOrNull { sameName(it.name, ingredient.name) } ?: return@map ingredient
        ingredient.copy(name = item.name, unit = ingredient.unit ?: item.unit, itemId = item.id)
    }
    return copy(ingredients = linked.filterIndexed { index, ingredient ->
        ingredient.itemId == null || linked.indexOfFirst { it.itemId == ingredient.itemId } == index
    })
}

/** What the draft doesn't say yet, in the order the assistant asks for it, leaving out [skipped]. */
fun RecipeDraft.gaps(skipped: Set<RecipeGap> = emptySet()): List<RecipeGap> = buildList {
    if (name.isBlank()) add(RecipeGap.NAME)
    if (ingredients.isEmpty()) add(RecipeGap.INGREDIENTS)
    if (ingredientsWithoutAmount().isNotEmpty()) add(RecipeGap.QUANTITIES)
    if (servings == null) add(RecipeGap.SERVINGS)
    if (prepMinutes == null) add(RecipeGap.PREP_MINUTES)
    if (steps.isEmpty()) add(RecipeGap.STEPS)
}.filterNot { it in skipped }

/** The ingredients whose quantity or unit the text didn't say. */
fun RecipeDraft.ingredientsWithoutAmount(): List<DraftIngredient> =
    ingredients.filter { it.quantity == null || it.unit == null }

/**
 * The [text] the recipe was read from, followed by what the user answered to each gap, labelled
 * so the model reads it again together. Blank answers are left out.
 */
fun textWithAnswers(text: String, answers: Map<RecipeGap, String>): String {
    val lines = RecipeGap.entries.mapNotNull { gap ->
        answers[gap]?.trim()?.takeIf { it.isNotEmpty() }?.let { "- ${gap.label}: $it" }
    }
    if (lines.isEmpty()) return text
    return text.trimEnd() + "\n\nAdditional information:\n" + lines.joinToString("\n")
}

/** How each gap is named for the model, which reads it after the recipe text. */
private val RecipeGap.label: String
    get() = when (this) {
        RecipeGap.NAME -> "Recipe name"
        RecipeGap.INGREDIENTS -> "Ingredients"
        RecipeGap.QUANTITIES -> "Ingredient quantities"
        RecipeGap.SERVINGS -> "Servings (people)"
        RecipeGap.PREP_MINUTES -> "Preparation time in minutes"
        RecipeGap.STEPS -> "Steps"
    }

/** True when [a] and [b] name the same thing, ignoring case, accents and a plural "s" or "es". */
private fun sameName(a: String, b: String): Boolean {
    val wordsA = a.normalized().split(' ')
    val wordsB = b.normalized().split(' ')
    if (wordsA.size != wordsB.size || wordsA.joinToString("").isEmpty()) return false
    return wordsA.zip(wordsB).all { (wordA, wordB) -> wordA.forms().any { it in wordB.forms() } }
}

/** A word as it is and without a final "s" or "es", so singular and plural share a form. */
private fun String.forms(): Set<String> = setOf(this, removeSuffix("s"), removeSuffix("es"))
