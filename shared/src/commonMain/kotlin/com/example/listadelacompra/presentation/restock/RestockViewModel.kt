package com.example.listadelacompra.presentation.restock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetRestockItemsUseCase
import com.example.listadelacompra.presentation.itemdetail.ItemForecast
import com.example.listadelacompra.presentation.itemdetail.itemForecast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock

/**
 * An item due again soon: when, and the names of the lists where it's already pending; [isBought]
 * when it is marked as bought in some list, so it is never shown as overdue.
 */
data class RestockRow(
    val itemId: Long,
    val name: String,
    val forecast: ItemForecast,
    val pendingListNames: List<String>,
    val isBought: Boolean = false
) {
    val isOverdue: Boolean get() = !isBought && forecast.daysLeft < 0
}

/** How the restock section orders its items: the soonest due first, or by name. */
enum class RestockSort { SOONEST_FIRST, NAME_ASCENDING, NAME_DESCENDING }

/**
 * [rows], as they come (the soonest due first), ordered as this sort says. Bought ones stay last in
 * every order; it only changes how the same items are shown, not which.
 */
fun RestockSort.sorted(rows: List<RestockRow>): List<RestockRow> {
    val byName = compareBy(String.CASE_INSENSITIVE_ORDER, RestockRow::name)
    return when (this) {
        RestockSort.SOONEST_FIRST -> rows
        RestockSort.NAME_ASCENDING -> rows.sortedWith(compareBy(RestockRow::isBought).then(byName))
        RestockSort.NAME_DESCENDING -> rows.sortedWith(compareBy(RestockRow::isBought).then(byName.reversed()))
    }
}

/** What the restock section shows. */
data class RestockUiState(
    /** False until the data is first read, so the empty message doesn't flash. */
    val isLoaded: Boolean = false,
    /** The items due again the soonest, in the [sort] order; bought ones always last. */
    val items: List<RestockRow> = emptyList(),
    val sort: RestockSort = RestockSort.SOONEST_FIRST
)

/**
 * State of the restock section: the items about to run out, by their purchase history. The order
 * is kept only while the screen is open.
 */
class RestockViewModel(
    getRestockItems: GetRestockItemsUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    private val clock: Clock
) : ViewModel() {

    private val sort = MutableStateFlow(RestockSort.SOONEST_FIRST)

    val uiState: StateFlow<RestockUiState> = combine(
        getRestockItems(),
        getShoppingLists(),
        sort
    ) { restockItems, lists, sort ->
        val listNames = lists.associate { it.id to it.name }
        val now = clock.now().toEpochMilliseconds()
        RestockUiState(
            isLoaded = true,
            sort = sort,
            items = sort.sorted(restockItems.map { item ->
                RestockRow(
                    itemId = item.reminder.itemId,
                    name = item.reminder.itemName,
                    forecast = itemForecast(item.reminder, now),
                    pendingListNames = item.pendingListIds.mapNotNull(listNames::get).sorted(),
                    isBought = item.isBought
                )
            })
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RestockUiState())

    fun onSortChange(sort: RestockSort) {
        this.sort.value = sort
    }
}
