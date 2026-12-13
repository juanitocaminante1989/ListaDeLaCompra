package com.example.listadelacompra.data.ai

import com.example.listadelacompra.domain.model.DraftIngredient
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.recipe.RecipeInterpretationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RecipePromptTest {

    @Test
    fun `reads the model's answer as a draft`() {
        val draft = parseRecipeDraft(
            """{"name":"Tortilla","servings":4,"prepMinutes":null,"ingredients":[{"name":"Huevo","quantity":6,"unit":"UNITS"},{"name":"Aceite","quantity":null,"unit":null}],"steps":["Batir","Cuajar"]}"""
        )

        assertEquals(
            RecipeDraft(
                name = "Tortilla",
                servings = 4,
                prepMinutes = null,
                ingredients = listOf(DraftIngredient("Huevo", 6, ItemUnit.UNITS), DraftIngredient("Aceite", null, null)),
                steps = listOf("Batir", "Cuajar")
            ),
            draft
        )
    }

    @Test
    fun `ignores text around the JSON and a null name`() {
        val draft = parseRecipeDraft("Here it is: {\"name\":null,\"ingredients\":[],\"steps\":[]} done")

        assertEquals(RecipeDraft(), draft)
    }

    @Test
    fun `turns decimal amounts into whole ones`() {
        val draft = parseRecipeDraft(
            """{"name":"x","ingredients":[
              {"name":"Patata","quantity":1.5,"unit":"KILOGRAMS"},
              {"name":"Harina","quantity":250.4,"unit":"GRAMS"},
              {"name":"Huevo","quantity":1.5,"unit":"UNITS"},
              {"name":"Sal","quantity":0.5,"unit":null}
            ]}"""
        )

        assertEquals(
            listOf(
                DraftIngredient("Patata", 1500, ItemUnit.GRAMS),
                DraftIngredient("Harina", 250, ItemUnit.GRAMS),
                DraftIngredient("Huevo", 2, ItemUnit.UNITS),
                DraftIngredient("Sal", 1, null)
            ),
            draft.ingredients
        )
    }

    @Test
    fun `forgets a unit the app doesn't have`() {
        val draft = parseRecipeDraft("""{"ingredients":[{"name":"Leche","quantity":1,"unit":"LITERS"}]}""")

        assertEquals(listOf(DraftIngredient("Leche", 1, null)), draft.ingredients)
    }

    @Test
    fun `an answer without a recipe fails`() {
        assertFailsWith<RecipeInterpretationException> { parseRecipeDraft("Sorry, I can't") }
        assertFailsWith<RecipeInterpretationException> { parseRecipeDraft("""{"ingredients":"many"}""") }
    }

    @Test
    fun `the schema is valid JSON`() {
        assertTrue(Json.parseToJsonElement(RecipePrompt.SCHEMA) is JsonObject)
    }
}
