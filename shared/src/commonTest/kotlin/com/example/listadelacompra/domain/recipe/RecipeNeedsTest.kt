package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeIngredient
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecipeNeedsTest {

    private val monday = LocalDate(2026, 10, 5)
    private val sunday = LocalDate(2026, 10, 11)

    private val carrot = RecipeIngredient(itemId = 1, name = "Zanahoria", quantity = 2)
    private val lentils = RecipeIngredient(itemId = 2, name = "Lentejas", quantity = 400, unit = ItemUnit.GRAMS)
    private val eggs = RecipeIngredient(itemId = 3, name = "Huevos", quantity = 6)

    private val stew = Recipe(id = 10, name = "Lentejas estofadas", ingredients = listOf(carrot, lentils))
    private val omelette = Recipe(id = 11, name = "Tortilla", ingredients = listOf(eggs, carrot.copy(quantity = 1)))

    private fun inList(itemId: Long, checked: Boolean = false) =
        ShoppingItem(id = itemId, listId = 1, name = "", quantity = 1, isChecked = checked)

    @Test
    fun `status depends on whether the item is in the list and bought`() {
        val items = listOf(inList(2), inList(3, checked = true)).associateBy { it.id }

        assertEquals(IngredientStatus.MISSING, ingredientStatus(1, items))
        assertEquals(IngredientStatus.IN_LIST, ingredientStatus(2, items))
        assertEquals(IngredientStatus.BOUGHT, ingredientStatus(3, items))
    }

    @Test
    fun `quantities add up across recipes and repeated days`() {
        val entries = listOf(
            MealPlanEntry(id = 1, date = monday, meal = MealType.LUNCH, recipeId = 10),
            MealPlanEntry(id = 2, date = sunday, meal = MealType.LUNCH, recipeId = 10),
            MealPlanEntry(id = 3, date = sunday, meal = MealType.DINNER, recipeId = 11)
        )

        val needs = ingredientNeeds(entries, listOf(stew, omelette), listItems = emptyList()).associateBy { it.itemId }

        assertEquals(5, needs.getValue(1).quantity)
        assertEquals(800, needs.getValue(2).quantity)
        assertEquals(6, needs.getValue(3).quantity)
        val carrotSources = needs.getValue(1).sources.associateBy { it.recipeId }
        assertEquals(listOf(monday, sunday), carrotSources.getValue(10).dates)
        assertEquals(listOf(sunday), carrotSources.getValue(11).dates)
    }

    @Test
    fun `needs are compared with the list items`() {
        val entries = listOf(MealPlanEntry(id = 1, date = monday, meal = MealType.LUNCH, recipeId = 10))

        val needs = ingredientNeeds(entries, listOf(stew), listOf(inList(2))).associateBy { it.itemId }

        assertEquals(IngredientStatus.MISSING, needs.getValue(1).status)
        assertEquals(IngredientStatus.IN_LIST, needs.getValue(2).status)
    }

    @Test
    fun `entries of unknown recipes are ignored`() {
        val entries = listOf(MealPlanEntry(id = 1, date = monday, meal = MealType.LUNCH, recipeId = 99))

        assertEquals(emptyList(), ingredientNeeds(entries, listOf(stew), emptyList()))
    }

    @Test
    fun `reference list is the saved one, else the first, else none`() {
        val lists = listOf(ShoppingList(id = 1, name = "Semana", createdAt = 2), ShoppingList(id = 2, name = "Fiesta", createdAt = 1))

        assertEquals(2L, referenceList(lists, savedId = 2)?.id)
        assertEquals(1L, referenceList(lists, savedId = 7)?.id)
        assertEquals(1L, referenceList(lists, savedId = null)?.id)
        assertNull(referenceList(emptyList(), savedId = 2))
    }

    @Test
    fun `what a recipe is missing counts every ingredient not bought in its list`() {
        val omelette = Recipe(id = 11, name = "Tortilla", ingredients = listOf(carrot, lentils, eggs))
        val listItems = listOf(
            ShoppingItem(id = 1, listId = 5, name = "Zanahoria", quantity = 2, isChecked = true),
            ShoppingItem(id = 2, listId = 5, name = "Lentejas", quantity = 400)
        ).associateBy { it.id }

        // Lentils are in the list but not bought, eggs aren't in it.
        assertEquals(2, notBoughtCount(omelette, listItems))
        assertEquals(3, notBoughtCount(omelette, emptyMap()))
    }

    @Test
    fun `a recipe is compared with its own list, else with the shared reference list`() {
        val lists = listOf(
            ShoppingList(id = 1, name = "Semana", createdAt = 3),
            ShoppingList(id = 2, name = "Lentejas", createdAt = 2),
            ShoppingList(id = 3, name = "Paella", createdAt = 1)
        )

        assertEquals(2L, recipeList(lists, recipeListId = 2, savedId = 1)?.id)
        assertEquals(3L, recipeList(lists, recipeListId = 3, savedId = 1)?.id)
        assertEquals(1L, recipeList(lists, recipeListId = null, savedId = 1)?.id)
        // Its list was deleted: back to the shared one.
        assertEquals(1L, recipeList(lists, recipeListId = 9, savedId = 1)?.id)
    }
}
