package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.DraftIngredient
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.model.RecipeGap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecipeDraftsTest {

    private val complete = RecipeDraft(
        name = "Tortilla",
        servings = 4,
        prepMinutes = 30,
        ingredients = listOf(DraftIngredient("Huevo", 6, ItemUnit.UNITS)),
        steps = listOf("Batir", "Cuajar")
    )

    @Test
    fun `cleaning trims texts and forgets what a recipe can't hold`() {
        val draft = RecipeDraft(
            name = "  Tortilla ",
            servings = 0,
            prepMinutes = 10_000,
            ingredients = listOf(
                DraftIngredient(" Huevo ", 6, ItemUnit.UNITS),
                DraftIngredient("  ", 2, ItemUnit.UNITS),
                DraftIngredient("Sal", 0, ItemUnit.GRAMS)
            ),
            steps = listOf(" Batir ", "", "  ")
        ).cleaned()

        assertEquals("Tortilla", draft.name)
        assertNull(draft.servings)
        assertNull(draft.prepMinutes)
        assertEquals(listOf(DraftIngredient("Huevo", 6, ItemUnit.UNITS), DraftIngredient("Sal", null, ItemUnit.GRAMS)), draft.ingredients)
        assertEquals(listOf("Batir"), draft.steps)
    }

    @Test
    fun `cleaning keeps only the first ingredient of the same name, ignoring case, accents and plural`() {
        val draft = RecipeDraft(
            ingredients = listOf(
                DraftIngredient("Limón", 1, ItemUnit.UNITS),
                DraftIngredient("limones", 2, ItemUnit.UNITS),
                DraftIngredient("Tomates", 3, ItemUnit.UNITS),
                DraftIngredient("tomate", 4, ItemUnit.UNITS)
            )
        ).cleaned()

        assertEquals(listOf("Limón", "Tomates"), draft.ingredients.map { it.name })
    }

    @Test
    fun `linking reuses the catalogue item of the same name, its name and, when missing, its unit`() {
        val items = listOf(
            Item(id = 7, name = "Tomate", unit = ItemUnit.KILOGRAMS),
            Item(id = 9, name = "Aceite de oliva", unit = ItemUnit.PACKS)
        )
        val draft = RecipeDraft(
            ingredients = listOf(
                DraftIngredient("tomates", 500, ItemUnit.GRAMS),
                DraftIngredient("aceite de olivá", null, null),
                DraftIngredient("Ajo", 2, ItemUnit.UNITS)
            )
        ).linkedTo(items)

        assertEquals(
            listOf(
                DraftIngredient("Tomate", 500, ItemUnit.GRAMS, itemId = 7),
                DraftIngredient("Aceite de oliva", null, ItemUnit.PACKS, itemId = 9),
                DraftIngredient("Ajo", 2, ItemUnit.UNITS)
            ),
            draft.ingredients
        )
    }

    @Test
    fun `linking keeps one ingredient per item`() {
        val draft = RecipeDraft(
            ingredients = listOf(DraftIngredient("Tomate", 1, ItemUnit.UNITS), DraftIngredient("Tomates", 2, ItemUnit.UNITS))
        ).linkedTo(listOf(Item(id = 7, name = "Tomate")))

        assertEquals(listOf(DraftIngredient("Tomate", 1, ItemUnit.UNITS, itemId = 7)), draft.ingredients)
    }

    @Test
    fun `a complete draft has no gaps`() {
        assertTrue(complete.gaps().isEmpty())
    }

    @Test
    fun `every missing part is a gap, in the order they are asked`() {
        assertEquals(
            listOf(RecipeGap.NAME, RecipeGap.INGREDIENTS, RecipeGap.SERVINGS, RecipeGap.PREP_MINUTES, RecipeGap.STEPS),
            RecipeDraft().gaps()
        )
    }

    @Test
    fun `an ingredient without quantity or unit asks for quantities`() {
        val draft = complete.copy(
            ingredients = listOf(DraftIngredient("Huevo", 6, ItemUnit.UNITS), DraftIngredient("Sal", null, null), DraftIngredient("Patata", 3, null))
        )

        assertEquals(listOf(RecipeGap.QUANTITIES), draft.gaps())
        assertEquals(listOf("Sal", "Patata"), draft.ingredientsWithoutAmount().map { it.name })
    }

    @Test
    fun `skipped gaps aren't asked again`() {
        assertEquals(listOf(RecipeGap.NAME, RecipeGap.INGREDIENTS), RecipeDraft().gaps(skipped = setOf(RecipeGap.SERVINGS, RecipeGap.PREP_MINUTES, RecipeGap.STEPS)))
    }

    @Test
    fun `answers follow the text, labelled, leaving blank ones out`() {
        val text = textWithAnswers(
            "Tortilla con huevos\n",
            mapOf(RecipeGap.SERVINGS to " 4 ", RecipeGap.NAME to "Tortilla de patatas", RecipeGap.STEPS to "  ")
        )

        assertEquals(
            "Tortilla con huevos\n\nAdditional information:\n- Recipe name: Tortilla de patatas\n- Servings (people): 4",
            text
        )
    }

    @Test
    fun `without answers the text stays as it is`() {
        assertEquals("Tortilla", textWithAnswers("Tortilla", mapOf(RecipeGap.NAME to "")))
    }
}
