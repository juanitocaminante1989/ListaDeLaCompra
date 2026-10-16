package com.example.listadelacompra.presentation.missing

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.recipe.IngredientNeed
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.domain.recipe.NeedSource
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class RecipeNeedsTest {

    private val monday = LocalDate(2026, 10, 12)
    private val friday = LocalDate(2026, 10, 16)
    private val lentils = NeedSource(1, "Lentejas", listOf(friday))
    private val omelette = NeedSource(2, "Tortilla", listOf(monday, friday))

    private fun need(id: Long, name: String, status: IngredientStatus, vararg sources: NeedSource) =
        IngredientNeed(id, name, ItemUnit.UNITS, null, 1, status, sources.toList())

    @Test
    fun `needs are grouped by recipe in the order of the week, an item under every recipe that needs it`() {
        val onion = need(1, "Cebolla", IngredientStatus.BOUGHT, lentils, omelette)
        val eggs = need(2, "Huevos", IngredientStatus.MISSING, omelette)
        val pepper = need(3, "Pimentón", IngredientStatus.IN_LIST, lentils)

        val groups = needsByRecipe(listOf(onion, eggs, pepper))

        assertEquals(listOf("Tortilla", "Lentejas"), groups.map { it.recipeName })
        // Missing first, then in the list, then bought.
        assertEquals(listOf("Huevos", "Cebolla"), groups[0].needs.map { it.name })
        assertEquals(listOf("Pimentón", "Cebolla"), groups[1].needs.map { it.name })
        assertEquals(listOf(monday, friday), groups[0].dates)
    }
}
