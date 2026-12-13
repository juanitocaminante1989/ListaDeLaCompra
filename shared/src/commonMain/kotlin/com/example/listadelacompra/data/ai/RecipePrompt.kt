package com.example.listadelacompra.data.ai

import com.example.listadelacompra.domain.model.DraftIngredient
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.recipe.RecipeInterpretationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.ceil
import kotlin.math.roundToInt

/** What the model is told and the shape its answer must have. */
object RecipePrompt {
    /**
     * The instructions: take only what the text says (null otherwise, so the app asks for it),
     * answer in the text's language and turn every amount into the app's four units.
     */
    val SYSTEM = """
        You turn a recipe written by the user into JSON. Rules:
        - Use only what the text says. Never invent anything: when the text does not say something, use null or an empty list.
        - Write the name, the ingredient names and the steps in the same language as the user's text.
        - name: the name of the dish, or null if the text does not name it.
        - servings: how many people it is for, or null if not stated.
        - prepMinutes: the total time in minutes (convert hours), or null if not stated.
        - ingredients: each ingredient once, with a short name without amounts, starting with a capital letter (for example "Tomate", "Aceite de oliva").
          quantity is the amount as a number and unit is one of: UNITS (pieces, eggs, cloves, onions...), GRAMS, KILOGRAMS, PACKS (packets, cans, tins, bottles, cartons).
          Convert other units: 1 l = 1 KILOGRAMS, 1 ml = 1 GRAMS, 1 tablespoon = 15 GRAMS, 1 teaspoon = 5 GRAMS, 1 cup = 240 GRAMS.
          For "a pinch" or "to taste" use quantity 1 and unit UNITS. When the amount is not given, quantity and unit are null.
        - steps: how it is made, one short instruction each, in order, without numbers. An empty list if the text does not explain it.
        - The text may end with "Additional information" the user added later: it completes or corrects the recipe.

        Example. Text: "Tortilla de patatas para 4: 6 huevos, 500 g de patatas, una cebolla y aceite. Pelar y freír las patatas, batir los huevos y cuajar."
        JSON: {"name":"Tortilla de patatas","servings":4,"prepMinutes":null,"ingredients":[{"name":"Huevo","quantity":6,"unit":"UNITS"},{"name":"Patata","quantity":500,"unit":"GRAMS"},{"name":"Cebolla","quantity":1,"unit":"UNITS"},{"name":"Aceite","quantity":null,"unit":null}],"steps":["Pelar y freír las patatas","Batir los huevos","Cuajar la tortilla"]}
    """.trimIndent()

    /**
     * The JSON schema the answer is held to while it is generated (llama.cpp turns it into a
     * grammar), so a small model can't answer anything else. Lists are capped so a confused model
     * can't run on forever.
     */
    val SCHEMA = """
        {"type":"object","properties":{
          "name":{"type":["string","null"]},
          "servings":{"type":["integer","null"]},
          "prepMinutes":{"type":["integer","null"]},
          "ingredients":{"type":"array","maxItems":40,"items":{"type":"object","properties":{
            "name":{"type":"string"},
            "quantity":{"type":["number","null"]},
            "unit":{"enum":["UNITS","GRAMS","KILOGRAMS","PACKS",null]}
          },"required":["name","quantity","unit"],"additionalProperties":false}},
          "steps":{"type":"array","maxItems":30,"items":{"type":"string"}}
        },"required":["name","servings","prepMinutes","ingredients","steps"],"additionalProperties":false}
    """.trimIndent()
}

/** The model's answer, as [RecipePrompt.SCHEMA] shapes it. */
@Serializable
private data class RecipeDraftJson(
    val name: String? = null,
    val servings: Int? = null,
    val prepMinutes: Int? = null,
    val ingredients: List<IngredientJson> = emptyList(),
    val steps: List<String> = emptyList()
)

/** An ingredient of [RecipeDraftJson]; [quantity] may have decimals ("1.5" kilos). */
@Serializable
private data class IngredientJson(
    val name: String = "",
    val quantity: Double? = null,
    val unit: String? = null
)

private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

/**
 * The recipe in the model's [answer]. Text around the JSON object is ignored. Units the app
 * doesn't have are forgotten (so they are asked for); amounts with decimals become whole ones:
 * kilos in grams, other units rounded up.
 *
 * @throws RecipeInterpretationException when the answer has no JSON object of that shape.
 */
fun parseRecipeDraft(answer: String): RecipeDraft {
    val start = answer.indexOf('{')
    val end = answer.lastIndexOf('}')
    if (start < 0 || end < start) throw RecipeInterpretationException("The model gave no JSON: $answer")
    val parsed = try {
        json.decodeFromString<RecipeDraftJson>(answer.substring(start, end + 1))
    } catch (e: Exception) {
        throw RecipeInterpretationException("The model's JSON isn't a recipe: $answer", e)
    }
    return RecipeDraft(
        name = parsed.name.orEmpty(),
        servings = parsed.servings,
        prepMinutes = parsed.prepMinutes,
        ingredients = parsed.ingredients.map { it.toDraft() },
        steps = parsed.steps
    )
}

/** The ingredient with its amount in whole numbers of one of the app's units. */
private fun IngredientJson.toDraft(): DraftIngredient {
    val unit = ItemUnit.entries.firstOrNull { it.name.equals(unit?.trim(), ignoreCase = true) }
    val amount = quantity
    return when {
        unit == null || amount == null -> DraftIngredient(name, quantity = amount?.let(::wholeAmount), unit = unit)
        amount == amount.toInt().toDouble() -> DraftIngredient(name, amount.toInt(), unit)
        unit == ItemUnit.KILOGRAMS -> DraftIngredient(name, (amount * 1000).roundToInt(), ItemUnit.GRAMS)
        unit == ItemUnit.GRAMS -> DraftIngredient(name, amount.roundToInt(), unit)
        else -> DraftIngredient(name, ceil(amount).toInt(), unit)
    }
}

/** An amount without a unit, rounded up so a half isn't lost. */
private fun wholeAmount(amount: Double): Int = ceil(amount).toInt()
