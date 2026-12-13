package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.DraftIngredient
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.usecase.fakes.FakeRecipeInterpreter
import com.example.listadelacompra.domain.usecase.fakes.FakeRecipeModelStore
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.recipe.DeleteRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.InterpretRecipeTextUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InterpretRecipeTextUseCaseTest {

    private val items = InMemoryItems()

    @Test
    fun `cleans what the model read and links it to the catalogue`() = runTest {
        items.items += Item(id = 3, name = "Huevo", unit = ItemUnit.UNITS)
        val interpreter = FakeRecipeInterpreter(
            RecipeDraft(
                name = " Tortilla ",
                servings = 200,
                ingredients = listOf(DraftIngredient("huevos", 6, ItemUnit.UNITS), DraftIngredient("Sal", 0, null))
            )
        )

        val draft = InterpretRecipeTextUseCase(interpreter, items)("  Tortilla con 6 huevos  ")

        assertEquals(listOf("Tortilla con 6 huevos"), interpreter.texts)
        assertEquals("Tortilla", draft.name)
        assertEquals(null, draft.servings)
        assertEquals(
            listOf(DraftIngredient("Huevo", 6, ItemUnit.UNITS, itemId = 3), DraftIngredient("Sal", null, null)),
            draft.ingredients
        )
    }

    @Test
    fun `deleting the model unloads it before removing the file`() = runTest {
        val interpreter = FakeRecipeInterpreter(RecipeDraft())
        val store = FakeRecipeModelStore()

        DeleteRecipeModelUseCase(interpreter, store)()

        assertTrue(interpreter.released)
        assertEquals(1, store.deletes)
    }
}
