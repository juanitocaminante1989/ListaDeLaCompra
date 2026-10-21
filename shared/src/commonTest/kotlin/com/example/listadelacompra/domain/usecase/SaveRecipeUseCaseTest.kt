package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MAX_SERVINGS
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeIngredientInput
import com.example.listadelacompra.domain.repository.RecipeRepository
import com.example.listadelacompra.domain.usecase.fakes.DirectTransactionRunner
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.InMemoryShoppingLists
import com.example.listadelacompra.domain.usecase.fakes.ListEntry
import com.example.listadelacompra.domain.usecase.recipe.CreateRecipeListUseCase
import com.example.listadelacompra.domain.usecase.recipe.SaveRecipeUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeRecipeRepository : RecipeRepository {
    var name: String? = null
    var instructions: String? = null
    var prepMinutes: Int? = -1
    var servings: Int = -1
    var ingredients: Map<Long, Int> = emptyMap()
    /** Recipe id to the id of its shopping list. */
    val recipeLists = mutableMapOf<Long, Long>()

    override fun getRecipes(): Flow<List<Recipe>> = flowOf(emptyList())

    override suspend fun saveRecipe(
        id: Long,
        name: String,
        instructions: String,
        prepMinutes: Int?,
        servings: Int,
        ingredients: Map<Long, Int>
    ): Long {
        this.servings = servings
        this.name = name
        this.instructions = instructions
        this.prepMinutes = prepMinutes
        this.ingredients = ingredients
        return 7L
    }

    override suspend fun setRecipeList(recipeId: Long, listId: Long) {
        recipeLists[recipeId] = listId
    }

    override suspend fun deleteRecipe(id: Long) = Unit
}

class SaveRecipeUseCaseTest {

    private val recipes = FakeRecipeRepository()
    private val items = InMemoryItems()
    private val lists = InMemoryShoppingLists()
    private val createRecipeList = CreateRecipeListUseCase(recipes, lists, items, DirectTransactionRunner)
    private val saveRecipe = SaveRecipeUseCase(recipes, items, createRecipeList, DirectTransactionRunner)

    private fun ingredient(
        name: String,
        quantity: Int = 1,
        itemId: Long? = null,
        unit: ItemUnit = ItemUnit.UNITS,
        categoryId: Long? = null,
        supermarketIds: Set<Long> = emptySet()
    ) = RecipeIngredientInput(itemId, name, quantity, unit, categoryId, supermarketIds)

    @Test
    fun `invoke trims the texts and drops empty ingredients`() = runTest {
        val id = saveRecipe(
            id = 0,
            name = "  Gazpacho ",
            instructions = "\nTriturar todo\n",
            prepMinutes = 15, servings = 2,
            ingredients = listOf(ingredient(" Tomate "), ingredient("  "), ingredient("Pepino", quantity = 0))
        )

        assertEquals(7L, id)
        assertEquals("Gazpacho", recipes.name)
        assertEquals("Triturar todo", recipes.instructions)
        assertEquals(15, recipes.prepMinutes)
        assertEquals(listOf("Tomate"), items.items.map { it.name })
        assertEquals(mapOf(items.items.single().id to 1), recipes.ingredients)
    }

    @Test
    fun `a zero preparation time is saved as unknown`() = runTest {
        saveRecipe(id = 0, name = "Ensalada", instructions = "", prepMinutes = 0, servings = 2, ingredients = emptyList())

        assertNull(recipes.prepMinutes)
    }

    @Test
    fun `the people a recipe is for stay between 1 and the most allowed`() = runTest {
        saveRecipe(id = 0, name = "Ensalada", instructions = "", prepMinutes = null, servings = 0, ingredients = emptyList())
        assertEquals(1, recipes.servings)

        saveRecipe(id = 0, name = "Ensalada", instructions = "", prepMinutes = null, servings = 500, ingredients = emptyList())
        assertEquals(MAX_SERVINGS, recipes.servings)
    }

    @Test
    fun `an ingredient named like an existing item reuses it and only changes its unit`() = runTest {
        val tomato = items.addItem("Tomate", unit = ItemUnit.UNITS, categoryId = 3)

        saveRecipe(
            id = 0, name = "Salsa", instructions = "", prepMinutes = null, servings = 2,
            ingredients = listOf(ingredient("tomate", quantity = 500, unit = ItemUnit.GRAMS, categoryId = 9))
        )

        assertEquals(1, items.items.size)
        assertEquals(ItemUnit.GRAMS, items.item(tomato).unit)
        assertEquals(3L, items.item(tomato).categoryId)
        assertEquals(mapOf(tomato to 500), recipes.ingredients)
    }

    @Test
    fun `a new ingredient creates its item with its category and supermarkets`() = runTest {
        saveRecipe(
            id = 0, name = "Salsa", instructions = "", prepMinutes = null, servings = 2,
            ingredients = listOf(ingredient("Albahaca", categoryId = 4, supermarketIds = setOf(2L)))
        )

        val basil = items.items.single()
        assertEquals(4L, basil.categoryId)
        assertEquals(setOf(2L), basil.supermarketIds)
    }

    @Test
    fun `two ingredients of the same item keep the last quantity`() = runTest {
        saveRecipe(
            id = 0, name = "Salsa", instructions = "", prepMinutes = null, servings = 2,
            ingredients = listOf(ingredient("Ajo", quantity = 1), ingredient("ajo", quantity = 3))
        )

        assertEquals(1, items.items.size)
        assertEquals(mapOf(items.items.single().id to 3), recipes.ingredients)
    }

    @Test
    fun `a new recipe gets a shopping list named after it with its ingredients`() = runTest {
        val id = saveRecipe(
            id = 0, name = " Salsa ", instructions = "", prepMinutes = null, servings = 2,
            ingredients = listOf(ingredient("Tomate", quantity = 4), ingredient("Ajo", quantity = 2))
        )

        val list = lists.lists.value.single()
        assertEquals("Salsa", list.name)
        assertEquals(list.id, recipes.recipeLists[id])
        assertEquals(recipes.ingredients.mapValues { ListEntry(it.value) }, items.lists.getValue(list.id).toMap())
    }

    @Test
    fun `editing a recipe doesn't create another list`() = runTest {
        saveRecipe(id = 7, name = "Salsa", instructions = "", prepMinutes = null, servings = 2, ingredients = listOf(ingredient("Tomate")))

        assertTrue(lists.lists.value.isEmpty())
        assertTrue(recipes.recipeLists.isEmpty())
    }

    @Test
    fun `an ingredient bought in another list comes bought in the recipe list`() = runTest {
        val mince = items.addItem("Carne picada")
        val onion = items.addItem("Cebolla")
        items.putInList(listId = 99, itemId = mince, isChecked = true)
        items.putInList(listId = 99, itemId = onion)

        saveRecipe(
            id = 0, name = "Albóndigas", instructions = "", prepMinutes = null, servings = 2,
            ingredients = listOf(ingredient("Carne picada", quantity = 500), ingredient("Cebolla"))
        )

        val list = items.lists.getValue(lists.lists.value.single().id)
        assertEquals(ListEntry(500, isChecked = true), list[mince])
        assertEquals(ListEntry(1), list[onion])
        assertTrue(items.purchases.isEmpty())
    }
}
