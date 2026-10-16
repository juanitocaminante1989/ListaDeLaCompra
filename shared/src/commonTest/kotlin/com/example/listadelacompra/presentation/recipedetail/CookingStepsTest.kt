package com.example.listadelacompra.presentation.recipedetail

import com.example.listadelacompra.domain.model.RecipeIngredient
import kotlin.test.Test
import kotlin.test.assertEquals

class CookingStepsTest {

    @Test
    fun `each line is a step, without its number or bullet`() {
        val steps = cookingSteps("1. Pica la cebolla.\n\n2) Sofríela.\n- Sirve caliente.\nPaso 4: Disfruta")

        assertEquals(listOf("Pica la cebolla.", "Sofríela.", "Sirve caliente.", "Disfruta"), steps)
    }

    @Test
    fun `steps numbered on a single line are split by their numbers`() {
        assertEquals(listOf("Pica la cebolla.", "Sofríela 10 minutos."), cookingSteps("1. Pica la cebolla. 2. Sofríela 10 minutos."))
    }

    @Test
    fun `text without numbers is a single step`() {
        assertEquals(listOf("Mezcla todo y hornea."), cookingSteps("Mezcla todo y hornea."))
    }

    @Test
    fun `a step mentions an ingredient by name or by its first word, ignoring accents and plurals`() {
        val lentils = RecipeIngredient(1, "Lentejas pardinas", 500)
        val paprika = RecipeIngredient(2, "Pimentón", 1)
        val onion = RecipeIngredient(3, "Cebolla", 1)
        val ingredients = listOf(lentils, paprika, onion)

        assertEquals(listOf(lentils, paprika), stepIngredients("Añade la lenteja y el pimenton.", ingredients))
        assertEquals(listOf(onion), stepIngredients("Pica las cebollas", ingredients))
    }
}
