package com.example.listadelacompra.presentation.common

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeIngredient
import com.example.listadelacompra.domain.model.ShoppingItem
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ShareTextTest {

    private val quantity: suspend (ItemUnit, Int) -> String = { unit, quantity -> "$quantity ${unit.name.lowercase()}" }

    @Test
    fun `a list is shared as its name and one line per item`() = runTest {
        val items = listOf(
            ShoppingItem(id = 1, listId = 1, name = "Leche", quantity = 2),
            ShoppingItem(id = 2, listId = 1, name = "Harina", quantity = 500, unit = ItemUnit.GRAMS)
        )

        assertEquals(
            "Mercadona\n- Leche (2 units)\n- Harina (500 grams)",
            shoppingListShareText("Mercadona", items, quantity)
        )
    }

    @Test
    fun `a recipe is shared with its time, every ingredient and numbered steps`() = runTest {
        val recipe = Recipe(
            name = "Tortilla",
            instructions = "1. Pela las patatas\n2. Bate los huevos",
            prepMinutes = 30,
            ingredients = listOf(
                RecipeIngredient(itemId = 1, name = "Patatas", quantity = 3),
                RecipeIngredient(itemId = 2, name = "Huevos", quantity = 4)
            )
        )

        assertEquals(
            "Tortilla\n30 min\nPara 4 personas\n\nIngredientes:\n- Patatas (3 units)\n- Huevos (4 units)\n\nPreparación:\n1. Pela las patatas\n2. Bate los huevos",
            recipeShareText(recipe, "30 min", "Para 4 personas", "Ingredientes", "Preparación", quantity)
        )
    }

    @Test
    fun `a recipe leaves out the parts it doesn't have`() = runTest {
        assertEquals("Tostada", recipeShareText(Recipe(name = "Tostada"), null, null, "Ingredientes", "Preparación", quantity))
    }
}
