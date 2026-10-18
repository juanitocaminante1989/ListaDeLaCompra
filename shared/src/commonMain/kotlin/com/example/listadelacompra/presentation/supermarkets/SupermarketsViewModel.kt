package com.example.listadelacompra.presentation.supermarkets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.CreateSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.DeleteSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.UpdateSupermarketUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** An item as seen from a supermarket, with the name of its category (null without one). */
data class StoreItem(val item: Item, val categoryName: String?)

/** What the supermarkets screen shows. */
data class SupermarketsUiState(
    /** Every supermarket, sorted by name. */
    val supermarkets: List<Supermarket> = emptyList(),
    /** Every item, sorted by name, to search and add to a supermarket. */
    val items: List<Item> = emptyList(),
    /** Every category, sorted by name, to group the items in the supermarket editor. */
    val categories: List<Category> = emptyList(),
    /** The supermarket whose items are shown: the one picked, or the first one. */
    val selected: Supermarket? = null,
    /** Whether the items it sells are shown, or those it doesn't. */
    val showingAdded: Boolean = true,
    val searchQuery: String = "",
    /** The items of [selected] on the side of [showingAdded], matching [searchQuery], by name. */
    val storeItems: List<StoreItem> = emptyList(),
    /** How many items [selected] sells and doesn't, ignoring the search. */
    val addedCount: Int = 0,
    val notAddedCount: Int = 0
) {
    /**
     * [storeItems] grouped by category name, the groups by name and the items without category
     * last; each group keeps the items in their order.
     */
    val storeGroups: List<Pair<String?, List<StoreItem>>>
        get() = storeItems.groupBy { it.categoryName }.entries
            .sortedWith(compareBy<Map.Entry<String?, List<StoreItem>>> { it.key == null }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.key.orEmpty() })
            .map { it.key to it.value }
}

/** What the user is looking at in the supermarkets screen: the selected supermarket, whether its added items are shown, and the search typed. */
private data class StoreView(val selectedId: Long?, val showingAdded: Boolean, val query: String)

/** State and actions of the supermarkets screen. */
class SupermarketsViewModel(
    getSupermarkets: GetSupermarketsUseCase,
    getItems: GetItemsUseCase,
    getCategories: GetCategoriesUseCase,
    private val createSupermarket: CreateSupermarketUseCase,
    private val updateSupermarket: UpdateSupermarketUseCase,
    private val deleteSupermarket: DeleteSupermarketUseCase
) : ViewModel() {

    private val selectedId = MutableStateFlow<Long?>(null)
    private val showingAdded = MutableStateFlow(true)
    private val searchQuery = MutableStateFlow("")
    private val view = combine(selectedId, showingAdded, searchQuery, ::StoreView)

    val uiState: StateFlow<SupermarketsUiState> = combine(
        getSupermarkets(),
        getItems(),
        getCategories(),
        view
    ) { supermarkets, items, categories, (pickedId, added, query) ->
        val sortedItems = items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        // A supermarket that was deleted falls back to the first one.
        val selected = supermarkets.firstOrNull { it.id == pickedId } ?: supermarkets.firstOrNull()
        val categoryNames = categories.associate { it.id to it.name }
        val sold = selected?.itemIds.orEmpty()
        SupermarketsUiState(
            supermarkets = supermarkets,
            items = sortedItems,
            categories = categories,
            selected = selected,
            showingAdded = added,
            searchQuery = query,
            storeItems = if (selected == null) {
                emptyList()
            } else {
                sortedItems
                    .filter { (it.id in sold) == added && it.name.contains(query.trim(), ignoreCase = true) }
                    .map { StoreItem(it, it.categoryId?.let(categoryNames::get)) }
            },
            addedCount = items.count { it.id in sold },
            notAddedCount = items.count { it.id !in sold }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SupermarketsUiState())

    fun select(id: Long) {
        selectedId.value = id
    }

    /** Shows the items the selected supermarket sells, or those it doesn't. */
    fun showAdded(added: Boolean) {
        showingAdded.value = added
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    /** Adds [itemId] to the items the selected supermarket sells, or takes it out. */
    fun toggleItem(itemId: Long) {
        val supermarket = uiState.value.selected ?: return
        val itemIds = if (itemId in supermarket.itemIds) supermarket.itemIds - itemId else supermarket.itemIds + itemId
        viewModelScope.launch { updateSupermarket(supermarket.id, supermarket.name, itemIds) }
    }

    /** Creates the supermarket and shows it. */
    fun create(name: String, itemIds: Set<Long>) {
        viewModelScope.launch { selectedId.value = createSupermarket(name, itemIds) }
    }

    /** Renames the supermarket [id]; the items it sells are left as they are. */
    fun rename(id: Long, name: String) {
        val supermarket = uiState.value.supermarkets.firstOrNull { it.id == id } ?: return
        viewModelScope.launch { updateSupermarket(id, name, supermarket.itemIds) }
    }

    /** Deletes the supermarket; its items stay. */
    fun delete(id: Long) {
        viewModelScope.launch { deleteSupermarket(id) }
    }
}
