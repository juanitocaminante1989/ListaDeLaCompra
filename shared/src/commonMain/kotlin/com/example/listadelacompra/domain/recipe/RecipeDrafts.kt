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
 * This draft with each ingredient linked to the catalogue item it surely is ([itemFor]), so saving
 * reuses "Tomate" for "tomates maduros" instead of creating a second item. A linked ingredient
 * takes the item's name and, when it has none, its unit. An ingredient that only might be an item
 * stays new, with that item among its suggestions ([suggestedItemsFor]).
 *
 * Two ingredients of the same name keep only the first. Otherwise none is lost: when its item is
 * already taken by another ingredient, it stays new.
 */
fun RecipeDraft.linkedTo(items: List<Item>): RecipeDraft {
    val matches = ingredients.map { itemFor(it.name, items) }
    // Exact names claim their item first, so "Tomate maduro" never takes it from "Tomate".
    val owners = mutableMapOf<Long, Int>()
    ingredients.indices.sortedBy { index -> matches[index]?.let { !sameName(it.name, ingredients[index].name) } ?: true }
        .forEach { index -> matches[index]?.let { if (it.id !in owners) owners[it.id] = index } }
    val linked = ingredients.mapIndexedNotNull { index, ingredient ->
        val item = matches[index]
        val owner = item?.let { owners.getValue(it.id) }
        when {
            item == null -> ingredient.copy(
                suggestedItemIds = suggestedItemsFor(ingredient.name, items).map { it.id }.filterNot { it in owners }
            )
            owner == index -> ingredient.copy(name = item.name, unit = ingredient.unit ?: item.unit, itemId = item.id)
            sameName(ingredients[owner!!].name, ingredient.name) -> null
            else -> ingredient
        }
    }
    return copy(ingredients = linked)
}

/** The item of that name, ignoring case, accents and plural, or null. */
fun itemNamed(name: String, items: List<Item>): Item? =
    items.firstOrNull { it.name.normalized() == name.normalized() }
        ?: items.firstOrNull { sameName(it.name, name) }

/**
 * The item [name] surely stands for, or null: the one of the same name ([itemNamed]) or, failing
 * that, the only one that differs just in words that don't change the product ("maduro",
 * "grande"…). Only for what the assistant read: what the user types is at most asked about.
 */
fun itemFor(name: String, items: List<Item>): Item? =
    itemNamed(name, items)
        ?: items.filter { sameName(it.name.withoutQualifiers(), name.withoutQualifiers()) }.singleOrNull()

/**
 * Up to [MAX_SUGGESTIONS] items [name] might be, closest first: those whose name is the start or
 * the end of it, or the other way round ("Tomate frito" and "Tomate", "Aceite" and "Aceite de
 * oliva"). The end doesn't count after "de", "con"…: coconut milk ("Leche de coco") isn't coconut.
 */
fun suggestedItemsFor(name: String, items: List<Item>): List<Item> {
    val words = name.withoutQualifiers().normalized().split(' ').filter { it.isNotEmpty() }
    return items
        .mapNotNull { item ->
            val other = item.name.withoutQualifiers().normalized().split(' ').filter { it.isNotEmpty() }
            val (short, long) = if (words.size <= other.size) words to other else other to words
            if (short.isEmpty()) return@mapNotNull null
            val atStart = short.size < long.size && sameWords(short, long.take(short.size))
            val atEnd = short.size < long.size && sameWords(short, long.takeLast(short.size)) &&
                long[long.size - short.size - 1] !in LINKING_WORDS
            val closest = sameWords(short, long)
            if (atStart || atEnd || closest) item to long.size - short.size else null
        }
        .sortedWith(compareBy({ it.second }, { it.first.name }))
        .take(MAX_SUGGESTIONS)
        .map { it.first }
}

private const val MAX_SUGGESTIONS = 3

private val LINKING_WORDS = setOf("de", "del", "con", "sin", "en", "of", "with")

/** Words that say how a product comes without making it another one. Kept short on purpose. */
private val QUALIFIERS = setOf(
    "maduro", "madura", "grande", "pequeno", "pequena", "mediano", "mediana",
    "ripe", "large", "small", "medium"
)

/** This name without its [QUALIFIERS], or as it is when it has nothing else. */
private fun String.withoutQualifiers(): String =
    normalized().split(' ')
        .filterNot { word -> word.forms().any { it in QUALIFIERS } }
        .joinToString(" ")
        .ifEmpty { this }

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

/** True when [a] and [b] name the same thing, ignoring case, accents and plural. */
private fun sameName(a: String, b: String): Boolean =
    sameWords(a.normalized().split(' '), b.normalized().split(' '))

private fun sameWords(a: List<String>, b: List<String>): Boolean {
    if (a.size != b.size || a.joinToString("").isEmpty()) return false
    return a.zip(b).all { (wordA, wordB) -> wordA.forms().any { it in wordB.forms() } }
}

/**
 * A word as it is and as its singular could be: without a final "s" or "es", and with "ces" turned
 * into "z" (nueces) or "ies" into "y" (berries), so singular and plural share a form.
 */
private fun String.forms(): Set<String> = buildSet {
    val word = this@forms
    add(word)
    add(word.removeSuffix("s"))
    add(word.removeSuffix("es"))
    if (word.endsWith("ces")) add(word.removeSuffix("ces") + "z")
    if (word.endsWith("ies")) add(word.removeSuffix("ies") + "y")
}
