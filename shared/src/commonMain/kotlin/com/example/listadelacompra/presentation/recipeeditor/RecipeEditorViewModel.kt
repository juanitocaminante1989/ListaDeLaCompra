package com.example.listadelacompra.presentation.recipeeditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.DEFAULT_SERVINGS
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.RecipeIngredientInput
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.model.UpcomingPlan
import com.example.listadelacompra.domain.recipe.itemNamed
import com.example.listadelacompra.domain.recipe.suggestedItemsFor
import com.example.listadelacompra.domain.recipe.today
import com.example.listadelacompra.domain.recipe.validServings
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetUpcomingPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.RemoveRecipeFromMealPlanUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipesUseCase
import com.example.listadelacompra.domain.usecase.recipe.SaveRecipeUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.presentation.detail.components.ItemInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * An ingredient being edited. [key] tells drafts apart while editing; [itemId] is the existing
 * item it stands for, or null for one that will be created when the recipe is saved.
 * [suggestedItemIds] are items it might be, which the editor asks about, and [isUnitAssumed] tells
 * that [unit] was filled in because the assistant's text didn't say it.
 */
data class IngredientDraft(
    val key: Long,
    val itemId: Long?,
    val name: String,
    val quantity: Int,
    val unit: ItemUnit,
    val categoryId: Long?,
    val supermarketIds: Set<Long> = emptySet(),
    val suggestedItemIds: List<Long> = emptyList(),
    val isUnitAssumed: Boolean = false
)

/** What the user typed so far. [prepMinutes] is kept as text so the field can be empty. */
private data class RecipeForm(
    val name: String = "",
    val prepMinutes: String = "",
    val servings: Int = DEFAULT_SERVINGS,
    val instructions: String = "",
    val ingredients: List<IngredientDraft> = emptyList()
)

/** What the recipe editor shows. */
data class RecipeEditorUiState(
    val isNew: Boolean = true,
    /** False while an existing recipe is being read, so the form isn't shown empty. */
    val isLoaded: Boolean = false,
    val name: String = "",
    val prepMinutes: String = "",
    /** How many people the ingredients' quantities are for. */
    val servings: Int = DEFAULT_SERVINGS,
    val instructions: String = "",
    val ingredients: List<IngredientDraft> = emptyList(),
    /** Every item, suggested when adding an ingredient. */
    val items: List<Item> = emptyList(),
    val categories: List<Category> = emptyList(),
    val supermarkets: List<Supermarket> = emptyList(),
    /**
     * Set while asking, before saving an edited recipe, whether to keep it in the diet where it
     * is planned from today on.
     */
    val planQuestion: UpcomingPlan? = null,
    /** Set once the recipe is saved (or found deleted when editing it), so the screen can close. */
    val isSaved: Boolean = false
) {
    val canSave: Boolean get() = isLoaded && name.isNotBlank()
}

/**
 * Creates a recipe ([recipeId] 0) or edits an existing one. A new recipe starts filled in with
 * [draft] when the assistant read one; nothing is saved until the user does.
 */
class RecipeEditorViewModel(
    private val recipeId: Long,
    draft: RecipeDraft? = null,
    getRecipes: GetRecipesUseCase,
    getItems: GetItemsUseCase,
    getCategories: GetCategoriesUseCase,
    getSupermarkets: GetSupermarketsUseCase,
    private val saveRecipe: SaveRecipeUseCase,
    private val getUpcomingPlan: GetUpcomingPlanUseCase,
    private val removeRecipeFromMealPlan: RemoveRecipeFromMealPlanUseCase,
    private val clock: Clock
) : ViewModel() {

    private val form = MutableStateFlow(RecipeForm())
    private val loaded = MutableStateFlow(recipeId == 0L)
    private val saved = MutableStateFlow(false)
    private val planQuestion = MutableStateFlow<UpcomingPlan?>(null)
    private var nextKey = 0L

    init {
        if (recipeId == 0L && draft != null) form.value = draftForm(draft)
        if (recipeId != 0L) {
            viewModelScope.launch {
                val recipe = getRecipes().first().firstOrNull { it.id == recipeId }
                // Deleted meanwhile: there is nothing left to edit, so the screen closes.
                if (recipe == null) saved.value = true
                if (recipe != null) {
                    form.value = RecipeForm(
                        name = recipe.name,
                        prepMinutes = recipe.prepMinutes?.toString().orEmpty(),
                        servings = recipe.servings,
                        instructions = recipe.instructions,
                        ingredients = recipe.ingredients.map {
                            IngredientDraft(nextKey++, it.itemId, it.name, it.quantity, it.unit, it.categoryId)
                        }
                    )
                }
                loaded.value = true
            }
        }
    }

    /**
     * The form filled in with what the assistant read. What it didn't say stays as in a new
     * recipe: default servings, and an ingredient without amount takes 1 in its unit (or units),
     * for the user to correct.
     */
    private fun draftForm(draft: RecipeDraft) = RecipeForm(
        name = draft.name,
        prepMinutes = draft.prepMinutes?.toString().orEmpty(),
        servings = draft.servings?.let(::validServings) ?: DEFAULT_SERVINGS,
        instructions = draft.steps.joinToString("\n"),
        ingredients = draft.ingredients.map {
            IngredientDraft(
                key = nextKey++,
                itemId = it.itemId,
                name = it.name,
                quantity = it.quantity ?: 1,
                unit = it.unit ?: ItemUnit.UNITS,
                categoryId = null,
                suggestedItemIds = it.suggestedItemIds,
                isUnitAssumed = it.unit == null
            )
        }
    )

    private val catalog = combine(getItems(), getCategories(), getSupermarkets(), ::Triple)

    val uiState: StateFlow<RecipeEditorUiState> = combine(form, loaded, saved, planQuestion, catalog) {
            current, isLoaded, isSaved, question, (items, categories, supermarkets) ->
        RecipeEditorUiState(
            isNew = recipeId == 0L,
            isLoaded = isLoaded,
            name = current.name,
            prepMinutes = current.prepMinutes,
            servings = current.servings,
            instructions = current.instructions,
            ingredients = current.ingredients,
            items = items,
            categories = categories,
            supermarkets = supermarkets,
            planQuestion = question,
            isSaved = isSaved
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipeEditorUiState(isNew = recipeId == 0L))

    fun onNameChange(name: String) = form.update { it.copy(name = name) }

    /** Only digits are kept, so the time is always a whole number of minutes. */
    fun onPrepMinutesChange(text: String) {
        if (text.all { it.isDigit() } && text.length <= 4) form.update { it.copy(prepMinutes = text) }
    }

    fun onServingsChange(servings: Int) = form.update { it.copy(servings = validServings(servings)) }

    fun onInstructionsChange(instructions: String) = form.update { it.copy(instructions = instructions) }

    /**
     * Adds the ingredient entered in the item sheet, or replaces the draft [replacingKey] with it.
     * An ingredient that is the same item as another draft replaces that one too, so an item is
     * never twice in a recipe.
     */
    fun saveIngredient(replacingKey: Long?, input: ItemInput) {
        form.update { current ->
            val previous = current.ingredients.firstOrNull { it.key == replacingKey }
            val isRenamed = previous == null || !previous.name.equals(input.name, ignoreCase = true)
            val items = uiState.value.items
            val kept = input.existingItemId
                // Editing without renaming keeps the item; the sheet only remembers picked suggestions.
                ?: previous?.itemId?.takeUnless { isRenamed }
            // An item whose name only differs in accents or plural isn't taken from another ingredient, which would be lost.
            val match = if (kept != null) null else itemNamed(input.name, items)?.takeIf { item ->
                item.name.equals(input.name, ignoreCase = true) ||
                    current.ingredients.none { it.key != replacingKey && it.itemId == item.id }
            }
            val itemId = kept ?: match?.id
            val name = match?.name ?: input.name
            val draft = IngredientDraft(
                key = replacingKey ?: nextKey++,
                itemId = itemId,
                name = name,
                quantity = input.quantity,
                unit = input.unit,
                categoryId = input.categoryId,
                supermarketIds = input.supermarketIds,
                suggestedItemIds = when {
                    itemId != null -> emptyList()
                    // Already answered ones aren't asked again while the name stays.
                    !isRenamed -> previous?.suggestedItemIds.orEmpty()
                    else -> suggestedItemsFor(input.name, items).map { it.id }
                }
            )
            val others = current.ingredients.filterNot {
                it.key == replacingKey || (itemId != null && it.itemId == itemId) || it.name.equals(name, ignoreCase = true)
            }
            val position = current.ingredients.indexOfFirst { it.key == replacingKey }.takeIf { it >= 0 } ?: others.size
            current.copy(ingredients = others.toMutableList().apply { add(position.coerceAtMost(size), draft) })
        }
    }

    /**
     * Answers that the draft [key] is the item [itemId]: it takes the item's name and, when the
     * unit was only assumed, its unit.
     */
    fun acceptSuggestion(key: Long, itemId: Long) {
        val item = uiState.value.items.firstOrNull { it.id == itemId } ?: return
        form.update { current ->
            if (current.ingredients.any { it.itemId == itemId }) return@update current
            current.copy(ingredients = current.ingredients.map {
                if (it.key != key) {
                    it
                } else {
                    it.copy(
                        itemId = item.id,
                        name = item.name,
                        unit = if (it.isUnitAssumed) item.unit else it.unit,
                        suggestedItemIds = emptyList(),
                        isUnitAssumed = false
                    )
                }
            })
        }
    }

    /** Answers that the draft [key] isn't the item [itemId], so the next suggestion is asked about. */
    fun rejectSuggestion(key: Long, itemId: Long) = form.update { current ->
        current.copy(ingredients = current.ingredients.map {
            if (it.key == key) it.copy(suggestedItemIds = it.suggestedItemIds - itemId) else it
        })
    }

    fun removeIngredient(key: Long) = form.update { current ->
        current.copy(ingredients = current.ingredients.filterNot { it.key == key })
    }

    /** Saves the recipe; an edited one planned from today on asks first whether to keep it in the diet. */
    fun save() {
        if (!uiState.value.canSave) return
        viewModelScope.launch {
            if (recipeId != 0L) {
                val plan = getUpcomingPlan(recipeId, clock.today())
                if (!plan.isEmpty) {
                    planQuestion.value = plan
                    return@launch
                }
            }
            persist(removeFromPlan = false)
        }
    }

    /** Answers [RecipeEditorUiState.planQuestion]: saves, taking the recipe out of the diet from today on if [removeFromPlan]. */
    fun answerPlanQuestion(removeFromPlan: Boolean) {
        if (planQuestion.value == null) return
        planQuestion.value = null
        viewModelScope.launch { persist(removeFromPlan) }
    }

    /** Closes [RecipeEditorUiState.planQuestion] without saving, to keep editing. */
    fun dismissPlanQuestion() {
        planQuestion.value = null
    }

    private suspend fun persist(removeFromPlan: Boolean) {
        val current = form.value
        saveRecipe(
            id = recipeId,
            name = current.name,
            instructions = current.instructions,
            prepMinutes = current.prepMinutes.toIntOrNull(),
            servings = current.servings,
            ingredients = current.ingredients.map {
                RecipeIngredientInput(it.itemId, it.name, it.quantity, it.unit, it.categoryId, it.supermarketIds)
            }
        )
        if (removeFromPlan) removeRecipeFromMealPlan(recipeId, clock.today())
        saved.value = true
    }
}
