package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.data.repository.SharedContentRepositoryImpl
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ReceivedShare
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.SharedItem
import com.example.listadelacompra.domain.model.SharedList
import com.example.listadelacompra.domain.model.SharedRecipe
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.repository.RecipeRepository
import com.example.listadelacompra.domain.usecase.fakes.DirectTransactionRunner
import com.example.listadelacompra.domain.usecase.fakes.InMemoryCategories
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.InMemoryShoppingLists
import com.example.listadelacompra.domain.usecase.fakes.ListEntry
import com.example.listadelacompra.domain.usecase.recipe.CreateRecipeListUseCase
import com.example.listadelacompra.domain.usecase.recipe.SaveRecipeUseCase
import com.example.listadelacompra.domain.usecase.share.AddSharedListUseCase
import com.example.listadelacompra.domain.usecase.share.GetReceivedShareUseCase
import com.example.listadelacompra.domain.usecase.share.ReceiveSharedFileUseCase
import com.example.listadelacompra.domain.usecase.share.SaveSharedRecipeUseCase
import com.example.listadelacompra.domain.usecase.share.ShareListUseCase
import com.example.listadelacompra.domain.usecase.share.shareFileName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private class SavedRecipes : RecipeRepository {
    var ingredients: Map<Long, Int> = emptyMap()
    val recipeLists = mutableMapOf<Long, Long>()

    override fun getRecipes(): Flow<List<Recipe>> = flowOf(emptyList())

    override suspend fun saveRecipe(id: Long, name: String, instructions: String, prepMinutes: Int?, ingredients: Map<Long, Int>): Long {
        this.ingredients = ingredients
        return 3L
    }

    override suspend fun setRecipeList(recipeId: Long, listId: Long) {
        recipeLists[recipeId] = listId
    }

    override suspend fun deleteRecipe(id: Long) = Unit
}

class SharedContentUseCasesTest {

    private val items = InMemoryItems()
    private val lists = InMemoryShoppingLists()
    private val categories = InMemoryCategories()
    private val sharedContent = SharedContentRepositoryImpl()
    private val addSharedList = AddSharedListUseCase(lists, items, items, categories, DirectTransactionRunner)

    @Test
    fun `the file name drops the characters file systems don't allow`() {
        assertEquals("Cena_ viernes.listacompra", shareFileName("Cena/ viernes"))
        assertEquals("compra.listacompra", shareFileName("  "))
    }

    @Test
    fun `a shared list carries the category names`() = runTest {
        categories.categories.value = listOf(Category(id = 4, name = "Lácteos"))

        val file = ShareListUseCase(categories, sharedContent)(
            "Cena",
            listOf(ShoppingItem(id = 1, listId = 1, name = "Leche", quantity = 2, categoryId = 4))
        )

        assertEquals("Cena.listacompra", file.fileName)
        assertEquals(SharedList("Cena", listOf(SharedItem("Leche", 2, ItemUnit.UNITS, "Lácteos"))), sharedContent.decode(file.content))
    }

    @Test
    fun `a received file waits to be added, or is marked unreadable`() = runTest {
        val receive = ReceiveSharedFileUseCase(sharedContent)
        val received = GetReceivedShareUseCase(sharedContent)
        val list = SharedList("Cena", emptyList())

        receive(sharedContent.encode(list))
        assertEquals(ReceivedShare.Content(list), received().first())

        receive("{}")
        assertEquals(ReceivedShare.Unreadable, received().first())
    }

    @Test
    fun `a shared list goes to a new list, reusing items by name`() = runTest {
        val milk = items.addItem("Leche", categoryId = 9)

        val listId = addSharedList(
            SharedList(" Cena ", listOf(SharedItem("leche", 2, ItemUnit.PACKS, "Bebidas"), SharedItem("Pan", 1, ItemUnit.UNITS, "Panadería"))),
            listId = null
        )

        assertEquals("Cena", lists.lists.value.single { it.id == listId }.name)
        val bread = items.findItemIdsByName("Pan").single()
        assertEquals(mapOf(milk to ListEntry(2), bread to ListEntry(1)), items.lists[listId]?.toMap())
        // The existing item keeps its category and only takes the unit.
        assertEquals(9L, items.item(milk).categoryId)
        assertEquals(ItemUnit.PACKS, items.item(milk).unit)
        // Only the new item needed a category.
        assertEquals(listOf("Panadería"), categories.categories.value.map { it.name })
        assertEquals(categories.categories.value.single().id, items.item(bread).categoryId)
    }

    @Test
    fun `a shared list can go to an existing list, keeping what it already has`() = runTest {
        val listId = lists.createShoppingList("Semana")
        val milk = items.addItem("Leche")
        items.putInList(listId, milk, quantity = 5)
        categories.categories.value = listOf(Category(id = 1, name = "Fruta"))

        addSharedList(
            SharedList("Cena", listOf(SharedItem("Leche", 2, ItemUnit.UNITS), SharedItem("Pera", 3, ItemUnit.UNITS, "fruta"))),
            listId = listId
        )

        val pear = items.findItemIdsByName("Pera").single()
        assertEquals(mapOf(milk to ListEntry(5), pear to ListEntry(3)), items.lists[listId]?.toMap())
        assertEquals(1, lists.lists.value.size)
        // The category is found by name, ignoring case.
        assertEquals(1L, items.item(pear).categoryId)
    }

    @Test
    fun `a shared recipe is saved as a new one with its own list`() = runTest {
        val recipes = SavedRecipes()
        val saveRecipe = SaveRecipeUseCase(recipes, items, CreateRecipeListUseCase(recipes, lists, items, DirectTransactionRunner), DirectTransactionRunner)
        val tomato = items.addItem("Tomate", categoryId = 2)

        val recipeId = SaveSharedRecipeUseCase(saveRecipe, items, categories)(
            SharedRecipe("Gazpacho", "Triturar", 10, listOf(SharedItem("tomate", 1, ItemUnit.KILOGRAMS, "Verdura"), SharedItem("Pepino", 2, ItemUnit.UNITS, "Verdura")))
        )

        val cucumber = items.findItemIdsByName("Pepino").single()
        assertEquals(3L, recipeId)
        assertEquals(mapOf(tomato to 1, cucumber to 2), recipes.ingredients)
        assertEquals(2L, items.item(tomato).categoryId)
        assertEquals(listOf("Verdura"), categories.categories.value.map { it.name })
        assertEquals(categories.categories.value.single().id, items.item(cucumber).categoryId)
        assertEquals(setOf(3L), recipes.recipeLists.keys)
    }
}
