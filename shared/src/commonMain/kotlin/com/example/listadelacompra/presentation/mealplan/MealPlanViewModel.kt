package com.example.listadelacompra.presentation.mealplan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealPlanView
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.domain.recipe.ingredientNeeds
import com.example.listadelacompra.domain.recipe.ingredientStatus
import com.example.listadelacompra.domain.recipe.referenceList
import com.example.listadelacompra.domain.recipe.startOfWeek
import com.example.listadelacompra.domain.recipe.today
import com.example.listadelacompra.domain.recipe.weekDays
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.mealplan.AddToMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanBetweenUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanViewUseCase
import com.example.listadelacompra.domain.usecase.mealplan.SetMealPlanViewUseCase
import com.example.listadelacompra.domain.usecase.mealplan.RemoveFromMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.StopRecurringMealUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipesUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetReferenceListIdUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.yearMonth
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plusMonth
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock

/** A day of the week strip and how many recipes it has. */
data class DaySummary(val date: LocalDate, val recipeCount: Int, val isToday: Boolean)

/**
 * A recipe planned for the selected day, through the diet [entry] (planned for that day or
 * repeated every week). [notBoughtCount] is how many of its ingredients aren't bought yet in
 * the reference list (missing in it or still to buy), null without list.
 */
data class PlannedRecipe(val entry: MealPlanEntry, val recipe: Recipe, val notBoughtCount: Int?)

/** The recipes of one meal of the selected day. */
data class MealSection(val meal: MealType, val recipes: List<PlannedRecipe>)

/** A day of the week in the agenda, with its meals that have recipes; [isPast] is before today. */
data class DayPlan(val date: LocalDate, val isToday: Boolean, val isPast: Boolean, val sections: List<MealSection>)

/** A day of the month calendar and how many recipes it has; [isToday] marks today. */
data class CalendarDay(val date: LocalDate, val recipeCount: Int, val isToday: Boolean)

/**
 * The month calendar of the diet: the days of [month], with a null for each blank cell before
 * the 1st so the weeks start on Monday, and the recipes of the [selectedDay].
 */
data class CalendarUiState(
    val month: YearMonth,
    val cells: List<CalendarDay?> = emptyList(),
    val selectedDay: DayPlan? = null,
    val isCurrentMonth: Boolean = true
)

/** What the diet tab shows: the week, its days and the recipes planned on the selected one. */
data class MealPlanUiState(
    val weekStart: LocalDate,
    val selectedDate: LocalDate,
    val days: List<DaySummary> = emptyList(),
    /** Meals of the selected day that have recipes, in the order they happen. */
    val sections: List<MealSection> = emptyList(),
    /** Every day of the week with its meals, Monday first. */
    val agenda: List<DayPlan> = emptyList(),
    val plannedCount: Int = 0,
    val isCurrentWeek: Boolean = true,
    /** The list the week's ingredients are compared with; null when there are no lists. */
    val referenceList: ShoppingList? = null,
    /** How many different items the week's recipes need that aren't bought in [referenceList] (missing or still to buy). */
    val missingCount: Int = 0,
    /** Every recipe, offered when adding recipes to a day. */
    val recipes: List<Recipe> = emptyList(),
    /** The days of this week each recipe is planned for, by recipe id. */
    val plannedDates: Map<Long, List<LocalDate>> = emptyMap()
)

/** State and actions of the diet tab: moves between weeks and plans or removes recipes. */
@OptIn(ExperimentalCoroutinesApi::class)
class MealPlanViewModel(
    private val getMealPlan: GetMealPlanUseCase,
    getMealPlanBetween: GetMealPlanBetweenUseCase,
    getRecipes: GetRecipesUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    getReferenceListId: GetReferenceListIdUseCase,
    private val addToMealPlan: AddToMealPlanUseCase,
    private val removeFromMealPlan: RemoveFromMealPlanUseCase,
    private val stopRecurringMeal: StopRecurringMealUseCase,
    getMealPlanView: GetMealPlanViewUseCase,
    private val setMealPlanView: SetMealPlanViewUseCase,
    clock: Clock
) : ViewModel() {

    private val today = clock.today()
    private val weekStart = MutableStateFlow(today.startOfWeek())
    private val selectedDate = MutableStateFlow(today)

    private val visibleMonth = MutableStateFlow(today.yearMonth)
    private val calendarMode = MutableStateFlow(false)

    /** Whether the diet is shown as a month calendar instead of the week agenda. */
    val isCalendar: StateFlow<Boolean> = calendarMode.asStateFlow()

    init {
        // Opens with the view the user chose last; today is selected, so both views start on it.
        viewModelScope.launch {
            calendarMode.value = getMealPlanView().first() == MealPlanView.CALENDAR
        }
    }

    private val entries = weekStart.flatMapLatest { getMealPlan(it) }
    private val monthEntries = visibleMonth.flatMapLatest { getMealPlanBetween(it.firstDay, it.lastDay) }
    private val allRecipes = getRecipes()

    private val reference = combine(getShoppingLists(), getReferenceListId(), getAllShoppingItems()) { lists, savedId, items ->
        val list = referenceList(lists, savedId)
        list to items.filter { it.listId == list?.id }
    }

    val uiState: StateFlow<MealPlanUiState> = combine(
        weekStart,
        selectedDate,
        entries,
        allRecipes,
        reference
    ) { start, selected, weekEntries, recipes, (list, listItems) ->
        val recipesById = recipes.associateBy { it.id }
        // Entries of recipes still loading or just deleted are left out.
        val planned = weekEntries.filter { it.recipeId in recipesById }
        fun sectionsOf(date: LocalDate) = sectionsOf(date, planned, recipesById, list, listItems)
        MealPlanUiState(
            weekStart = start,
            selectedDate = selected,
            days = start.weekDays().map { day ->
                DaySummary(day, planned.count { it.date == day }, isToday = day == today)
            },
            sections = sectionsOf(selected),
            agenda = start.weekDays().map { day ->
                DayPlan(day, isToday = day == today, isPast = day < today, sections = sectionsOf(day))
            },
            plannedCount = planned.size,
            isCurrentWeek = start == today.startOfWeek(),
            referenceList = list,
            missingCount = ingredientNeeds(planned, recipes, listItems).count { it.status != IngredientStatus.BOUGHT },
            recipes = recipes,
            plannedDates = planned.groupBy({ it.recipeId }, { it.date })
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        MealPlanUiState(weekStart = today.startOfWeek(), selectedDate = today)
    )

    val calendarState: StateFlow<CalendarUiState> = combine(
        visibleMonth,
        selectedDate,
        monthEntries,
        allRecipes,
        reference
    ) { month, selected, entries, recipes, (list, listItems) ->
        val recipesById = recipes.associateBy { it.id }
        val planned = entries.filter { it.recipeId in recipesById }
        val countByDate = planned.groupingBy { it.date }.eachCount()
        val blanks = month.firstDay.dayOfWeek.isoDayNumber - 1
        CalendarUiState(
            month = month,
            cells = List(blanks) { null } + month.days.map { day ->
                CalendarDay(day, countByDate[day] ?: 0, isToday = day == today)
            },
            selectedDay = selected.takeIf { it.yearMonth == month }?.let { day ->
                DayPlan(day, isToday = day == today, isPast = day < today, sections = sectionsOf(day, planned, recipesById, list, listItems))
            },
            isCurrentMonth = month == today.yearMonth
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CalendarUiState(month = today.yearMonth)
    )

    /** The recipes of [planned] for [date] grouped by meal, with what each still needs from the reference [list]. */
    private fun sectionsOf(
        date: LocalDate,
        planned: List<MealPlanEntry>,
        recipesById: Map<Long, Recipe>,
        list: ShoppingList?,
        listItems: List<ShoppingItem>
    ): List<MealSection> {
        val itemsInList = listItems.associateBy { it.id }
        fun Recipe.notBoughtCount() = if (list == null) {
            null
        } else {
            ingredients.count { ingredientStatus(it.itemId, itemsInList) != IngredientStatus.BOUGHT }
        }
        return MealType.entries.mapNotNull { meal ->
            planned
                .filter { it.date == date && it.meal == meal }
                .map { PlannedRecipe(it, recipesById.getValue(it.recipeId), recipesById.getValue(it.recipeId).notBoughtCount()) }
                .takeIf { it.isNotEmpty() }
                ?.let { MealSection(meal, it) }
        }
    }

    /**
     * Switches between the week agenda and the month calendar, keeping the selected day: the
     * calendar opens on its month and the agenda on its week.
     */
    fun toggleCalendar() {
        val selected = selectedDate.value
        if (calendarMode.value) {
            weekStart.value = selected.startOfWeek()
        } else {
            visibleMonth.value = selected.yearMonth
        }
        calendarMode.value = !calendarMode.value
        val view = if (calendarMode.value) MealPlanView.CALENDAR else MealPlanView.WEEK
        viewModelScope.launch { setMealPlanView(view) }
    }

    fun previousMonth() = showMonth(visibleMonth.value.minusMonth())

    fun nextMonth() = showMonth(visibleMonth.value.plusMonth())

    fun currentMonth() = showMonth(today.yearMonth)

    /** Shows [month] in the calendar, selecting today if it is in it and its 1st otherwise. */
    private fun showMonth(month: YearMonth) {
        visibleMonth.value = month
        selectedDate.value = if (today.yearMonth == month) today else month.firstDay
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun previousWeek() = showWeek(weekStart.value.minus(DatePeriod(days = 7)))

    fun nextWeek() = showWeek(weekStart.value.plus(DatePeriod(days = 7)))

    fun currentWeek() = showWeek(today.startOfWeek())

    /** Shows the week starting on [start], selecting today if it is in it and its Monday otherwise. */
    private fun showWeek(start: LocalDate) {
        weekStart.value = start
        selectedDate.value = if (today.startOfWeek() == start) today else start
    }

    /**
     * Plans the recipes [recipeIds] for the [meal] of the selected day; with [repeatWeekly], for
     * that meal of the same day of every week from then on.
     */
    fun addRecipes(meal: MealType, recipeIds: Set<Long>, repeatWeekly: Boolean) {
        val date = selectedDate.value
        viewModelScope.launch { addToMealPlan(date, meal, recipeIds, repeatWeekly) }
    }

    /** Takes [entry] out of its day; a recurring one keeps repeating on the other weeks. */
    fun removeEntry(entry: MealPlanEntry) {
        viewModelScope.launch { removeFromMealPlan(entry) }
    }

    /** Stops repeating the recurring [entry] from its day on; the weeks before keep it. */
    fun stopRepeating(entry: MealPlanEntry) {
        val recurringId = entry.recurringId ?: return
        viewModelScope.launch { stopRecurringMeal(recurringId, entry.date) }
    }
}
