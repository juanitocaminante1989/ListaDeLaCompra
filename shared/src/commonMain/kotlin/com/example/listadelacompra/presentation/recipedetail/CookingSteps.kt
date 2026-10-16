package com.example.listadelacompra.presentation.recipedetail

import com.example.listadelacompra.domain.model.RecipeIngredient

// A step number at the start of a step: "1.", "2)", "3 -", "Paso 4:"…
private val StepNumber = Regex("""^\s*(?:(?:paso|step)\s*)?\d+\s*[.):\-–]\s*""", RegexOption.IGNORE_CASE)
// Bullets at the start of a line.
private val Bullet = Regex("""^\s*[-•*·]\s*""")
// Where a step numbered inside a single line begins: " 2. ", " 3) ".
private val InlineStep = Regex("""\s+(?=\d+\s*[.)]\s)""")

/**
 * The steps of a recipe from its free-text [instructions]: one per line (or per number when they
 * are all on one line), without their numbers or bullets, and leaving out blank lines.
 */
fun cookingSteps(instructions: String): List<String> {
    val lines = instructions.lines().filter { it.isNotBlank() }
    val pieces = if (lines.size == 1) lines.single().split(InlineStep) else lines
    return pieces
        .map { it.replace(StepNumber, "").replace(Bullet, "").trim() }
        .filter { it.isNotEmpty() }
}

/**
 * The [ingredients] a [step] mentions, in their order: by their whole name, or by its first word
 * when it is long enough to be telling ("Lentejas pardinas" in "añade las lentejas"). Accents,
 * case and a final plural "s" don't matter.
 */
fun stepIngredients(step: String, ingredients: List<RecipeIngredient>): List<RecipeIngredient> {
    val words = step.normalized().split(Regex("""[^a-z0-9ñ]+""")).filter { it.isNotEmpty() }.map { it.singular() }.toSet()
    val text = step.normalized()
    return ingredients.filter { ingredient ->
        val name = ingredient.name.normalized()
        val first = name.split(' ').first().singular()
        name in text || (first.length >= 4 && first in words)
    }
}

private fun String.normalized(): String = lowercase()
    .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u').replace('ü', 'u')

private fun String.singular(): String = if (length > 4 && endsWith("s")) dropLast(1) else this
