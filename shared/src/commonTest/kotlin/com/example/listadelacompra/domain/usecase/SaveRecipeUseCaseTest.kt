package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeIngredientInput
import com.example.listadelacompra.domain.repository.RecipeRepository
import com.example.listadelacompra.domain.usecase.recipe.SaveRecipeUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private class FakeRecipeRepository : RecipeRepository {
    var name: String? = null
    var instructions: String? = null
    var prepMinutes: Int? = -1
    var ingredients: List<RecipeIngredientInput> = emptyList()

    override fun getRecipes(): Flow<List<Recipe>> = flowOf(emptyList())

    override suspend fun saveRecipe(
        id: Long,
        name: String,
        instructions: String,
        prepMinutes: Int?,
        ingredients: List<RecipeIngredientInput>
    ): Long {
        this.name = name
        this.instructions = instructions
        this.prepMinutes = prepMinutes
        this.ingredients = ingredients
        return 7L
    }

    override suspend fun deleteRecipe(id: Long) = Unit
}

class SaveRecipeUseCaseTest {

    private fun ingredient(name: String, quantity: Int = 1) =
        RecipeIngredientInput(itemId = null, name = name, quantity = quantity, unit = ItemUnit.UNITS, categoryId = null)

    @Test
    fun `invoke trims the texts and drops empty ingredients`() = runTest {
        val repository = FakeRecipeRepository()

        val id = SaveRecipeUseCase(repository)(
            id = 0,
            name = "  Gazpacho ",
            instructions = "\nTriturar todo\n",
            prepMinutes = 15,
            ingredients = listOf(ingredient(" Tomate "), ingredient("  "), ingredient("Pepino", quantity = 0))
        )

        assertEquals(7L, id)
        assertEquals("Gazpacho", repository.name)
        assertEquals("Triturar todo", repository.instructions)
        assertEquals(15, repository.prepMinutes)
        assertEquals(listOf("Tomate"), repository.ingredients.map { it.name })
    }

    @Test
    fun `a zero preparation time is saved as unknown`() = runTest {
        val repository = FakeRecipeRepository()

        SaveRecipeUseCase(repository)(id = 0, name = "Ensalada", instructions = "", prepMinutes = 0, ingredients = emptyList())

        assertNull(repository.prepMinutes)
    }
}
