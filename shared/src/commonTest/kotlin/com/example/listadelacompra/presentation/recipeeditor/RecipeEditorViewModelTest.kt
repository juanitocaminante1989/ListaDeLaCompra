package com.example.listadelacompra.presentation.recipeeditor

import com.example.listadelacompra.domain.model.DraftIngredient
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.repository.MealPlanRepository
import com.example.listadelacompra.domain.repository.RecipeRepository
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.fakes.DirectTransactionRunner
import com.example.listadelacompra.domain.usecase.fakes.FakeClock
import com.example.listadelacompra.domain.usecase.fakes.InMemoryCategories
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.fakes.InMemoryShoppingLists
import com.example.listadelacompra.domain.usecase.fakes.InMemorySupermarkets
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetUpcomingPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.RemoveRecipeFromMealPlanUseCase
import com.example.listadelacompra.domain.usecase.recipe.CreateRecipeListUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipesUseCase
import com.example.listadelacompra.domain.usecase.recipe.SaveRecipeUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.presentation.detail.components.ItemInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private object NoRecipes : RecipeRepository {
    override fun getRecipes(): Flow<List<Recipe>> = flowOf(emptyList())
    override suspend fun saveRecipe(id: Long, name: String, instructions: String, prepMinutes: Int?, servings: Int, ingredients: Map<Long, Int>) = 1L
    override suspend fun setRecipeList(recipeId: Long, listId: Long) = Unit
    override suspend fun deleteRecipe(id: Long) = Unit
}

/** A new recipe is never in the diet, so none of this is called. */
private object UnusedMealPlan : MealPlanRepository {
    override fun getEntries(from: LocalDate, to: LocalDate): Flow<List<MealPlanEntry>> = error("unused")
    override suspend fun addEntries(date: LocalDate, meal: MealType, recipeIds: Collection<Long>, repeatWeekly: Boolean) = error("unused")
    override suspend fun removeEntry(entry: MealPlanEntry) = error("unused")
    override suspend fun getRecurringStart(recurringId: Long): LocalDate? = error("unused")
    override suspend fun endRecurring(recurringId: Long, lastDate: LocalDate) = error("unused")
    override suspend fun deleteRecurring(recurringId: Long) = error("unused")
    override suspend fun countEntriesFrom(recipeId: Long, from: LocalDate): Int = error("unused")
    override suspend fun deleteEntriesFrom(recipeId: Long, from: LocalDate) = error("unused")
    override suspend fun getRecurringIdsFrom(recipeId: Long, from: LocalDate): List<Long> = error("unused")
}

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeEditorViewModelTest {

    private val items = InMemoryItems()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.editor(vararg ingredients: DraftIngredient): RecipeEditorViewModel {
        val lists = InMemoryShoppingLists()
        val viewModel = RecipeEditorViewModel(
            recipeId = 0,
            draft = RecipeDraft(ingredients = ingredients.toList()),
            getRecipes = GetRecipesUseCase(NoRecipes),
            getItems = GetItemsUseCase(items),
            getCategories = GetCategoriesUseCase(InMemoryCategories()),
            getSupermarkets = GetSupermarketsUseCase(InMemorySupermarkets()),
            saveRecipe = SaveRecipeUseCase(NoRecipes, items, CreateRecipeListUseCase(NoRecipes, lists, items, DirectTransactionRunner), DirectTransactionRunner),
            getUpcomingPlan = GetUpcomingPlanUseCase(UnusedMealPlan),
            removeRecipeFromMealPlan = RemoveRecipeFromMealPlanUseCase(UnusedMealPlan, DirectTransactionRunner),
            clock = FakeClock()
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val RecipeEditorViewModel.ingredients get() = uiState.value.ingredients

    private fun typed(name: String) = ItemInput(
        name = name, quantity = 1, unit = ItemUnit.UNITS, categoryId = null, listIds = emptySet(), supermarketIds = emptySet(), existingItemId = null
    )

    @Test
    fun `accepting takes the item's name and, only if the text said none, its unit`() = runTest {
        val tomato = items.addItem("Tomate", ItemUnit.KILOGRAMS)
        val pepper = items.addItem("Pimiento", ItemUnit.KILOGRAMS)
        val viewModel = editor(
            DraftIngredient("Tomate frito", suggestedItemIds = listOf(tomato)),
            DraftIngredient("Pimiento rojo", 2, ItemUnit.UNITS, suggestedItemIds = listOf(pepper))
        )

        viewModel.acceptSuggestion(viewModel.ingredients[0].key, tomato)
        viewModel.acceptSuggestion(viewModel.ingredients[1].key, pepper)

        assertEquals(listOf("Tomate", "Pimiento"), viewModel.ingredients.map { it.name })
        assertEquals(listOf(tomato, pepper), viewModel.ingredients.map { it.itemId })
        assertEquals(listOf(ItemUnit.KILOGRAMS, ItemUnit.UNITS), viewModel.ingredients.map { it.unit })
    }

    @Test
    fun `an item another ingredient already is can't be accepted`() = runTest {
        val pepper = items.addItem("Pimiento")
        val viewModel = editor(
            DraftIngredient("Pimiento rojo", suggestedItemIds = listOf(pepper)),
            DraftIngredient("Pimiento verde", suggestedItemIds = listOf(pepper))
        )

        viewModel.acceptSuggestion(viewModel.ingredients[0].key, pepper)
        viewModel.acceptSuggestion(viewModel.ingredients[1].key, pepper)

        assertEquals(listOf("Pimiento", "Pimiento verde"), viewModel.ingredients.map { it.name })
        assertNull(viewModel.ingredients[1].itemId)
    }

    @Test
    fun `rejecting leaves the next suggestion`() = runTest {
        val viewModel = editor(DraftIngredient("Aceite", suggestedItemIds = listOf(1, 2)))

        viewModel.rejectSuggestion(viewModel.ingredients.single().key, 1)

        assertEquals(listOf(2L), viewModel.ingredients.single().suggestedItemIds)
    }

    @Test
    fun `what is typed by hand keeps its name and is asked about`() = runTest {
        val egg = items.addItem("Huevo")
        val viewModel = editor()

        viewModel.saveIngredient(null, typed("Huevo grande"))

        val ingredient = viewModel.ingredients.single()
        assertEquals("Huevo grande", ingredient.name)
        assertNull(ingredient.itemId)
        assertEquals(listOf(egg), ingredient.suggestedItemIds)
    }

    @Test
    fun `typing the plural of an item is that item`() = runTest {
        val walnut = items.addItem("Nuez")
        val viewModel = editor()

        viewModel.saveIngredient(null, typed("nueces"))

        assertEquals("Nuez", viewModel.ingredients.single().name)
        assertEquals(walnut, viewModel.ingredients.single().itemId)
    }
}
