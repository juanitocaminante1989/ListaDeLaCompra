package com.example.listadelacompra.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.price.SupermarketItemPrice
import com.example.listadelacompra.domain.price.orderedPrices
import com.example.listadelacompra.domain.price.pendingTotal
import com.example.listadelacompra.domain.usecase.category.CreateCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.AddShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.RemoveShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.SetAllShoppingItemsCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.ToggleShoppingItemCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetNotificationSettingsUseCase
import com.example.listadelacompra.domain.usecase.reminder.ObserveMutedReminderItemsUseCase
import com.example.listadelacompra.domain.usecase.reminder.SetItemNotifiedUseCase
import com.example.listadelacompra.domain.usecase.settings.GetItemsViewModeUseCase
import com.example.listadelacompra.domain.usecase.settings.SetItemsViewModeUseCase
import com.example.listadelacompra.domain.usecase.share.ShareListUseCase
import com.example.listadelacompra.domain.usecase.supermarket.CreateSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.presentation.common.CategoryFilter
import com.example.listadelacompra.presentation.common.ItemFilterOptions
import com.example.listadelacompra.presentation.common.SortOrder
import com.example.listadelacompra.presentation.common.SupermarketFilter
import com.example.listadelacompra.presentation.detail.components.ItemInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the user typed and chose to find items in the list, combined with the data to build the state. */
private data class Filters(
    val query: String,
    val order: SortOrder,
    val checked: CheckedFilter,
    val categories: Set<CategoryFilter>,
    val supermarkets: Set<SupermarketFilter>
)

/**
 * State and actions of the list [listId]: combines its items with the filters, search and view
 * mode, and runs the use cases that change them.
 */
class ShoppingListDetailViewModel(
    private val listId: Long,
    getShoppingItems: GetShoppingItemsUseCase,
    getItems: GetItemsUseCase,
    getCategories: GetCategoriesUseCase,
    getSupermarkets: GetSupermarketsUseCase,
    getItemsViewMode: GetItemsViewModeUseCase,
    private val setItemsViewMode: SetItemsViewModeUseCase,
    private val addShoppingItem: AddShoppingItemUseCase,
    private val updateShoppingItem: UpdateShoppingItemUseCase,
    private val toggleShoppingItemChecked: ToggleShoppingItemCheckedUseCase,
    private val setAllShoppingItemsChecked: SetAllShoppingItemsCheckedUseCase,
    private val removeShoppingItem: RemoveShoppingItemUseCase,
    private val createCategory: CreateCategoryUseCase,
    private val createSupermarket: CreateSupermarketUseCase,
    private val shareList: ShareListUseCase,
    getNotificationSettings: GetNotificationSettingsUseCase,
    observeMutedReminderItems: ObserveMutedReminderItemsUseCase,
    private val setItemNotified: SetItemNotifiedUseCase
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(SortOrder.ASCENDING)
    private val checkedFilter = MutableStateFlow(CheckedFilter.ALL)
    private val categoryFilter = MutableStateFlow<Set<CategoryFilter>>(emptySet())
    private val supermarketFilter = MutableStateFlow<Set<SupermarketFilter>>(emptySet())
    private val filtersVisible = MutableStateFlow(false)
    // Groups start collapsed; these are the ones the user opened.
    private val expandedCategoryIds = MutableStateFlow<Set<Long?>>(emptySet())
    // The search the groups were last opened for, so a group closed by hand while searching stays
    // closed until the search text changes.
    private var autoExpandedQuery = ""
    // The groups that were open when the search started, restored when it is cleared.
    private var expandedBeforeSearch: Set<Long?> = emptySet()

    private val filters = combine(searchQuery, sortOrder, checkedFilter, categoryFilter, supermarketFilter, ::Filters)

    private val listState = combine(
        getShoppingItems(listId),
        getCategories(),
        getSupermarkets(),
        filters,
        getItemsViewMode()
    ) { items, categories, supermarkets, (query, order, filter, requestedCategories, requestedSupermarkets), mode ->
        val comparator = compareBy<ShoppingItem, String>(
            String.CASE_INSENSITIVE_ORDER
        ) { it.name }
        val categoriesById = categories.associateBy { it.id }
        val supermarketsByItem = supermarketsByItem(supermarkets)
        val options = ItemFilterOptions(
            items, categories, supermarkets,
            categoryIdOf = { it.categoryId },
            supermarketIdsOf = { supermarketsByItem[it.id].orEmpty() }
        )
        fun ShoppingItem.validCategoryId() = options.validCategoryId(this)
        val selectedCategories = options.availableCategories(requestedCategories)
        val selectedSupermarkets = options.availableSupermarkets(requestedSupermarkets)

        // The search matches the item name or the name of its category.
        val q = query.trim()
        val visible = items
            .filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.validCategoryId()?.let { id -> categoriesById.getValue(id).name.contains(q, ignoreCase = true) } == true
            }
            .filter {
                when (filter) {
                    CheckedFilter.ALL -> true
                    CheckedFilter.PENDING -> !it.isChecked
                    CheckedFilter.CHECKED -> it.isChecked
                }
            }
            .filter { options.matches(it, selectedCategories, selectedSupermarkets) }
            .sortedWith(if (order == SortOrder.ASCENDING) comparator else comparator.reversed())

        // Categories come sorted by name from the DAO; items without category go last.
        val groups = if (mode == ViewMode.BY_CATEGORY) {
            val byCategory = visible.groupBy { it.validCategoryId() }
            val allByCategory = items.groupBy { it.validCategoryId() }
            fun group(category: Category?, groupItems: List<ShoppingItem>): CategoryGroup {
                val all = allByCategory[category?.id].orEmpty()
                return CategoryGroup(category, groupItems, all.count { it.isChecked }, all.size)
            }
            categories.mapNotNull { category ->
                byCategory[category.id]?.let { group(category, it) }
            } + listOfNotNull(byCategory[null]?.let { group(null, it) })
        } else {
            emptyList()
        }
        // Searching opens the groups that have results, so matches never hide in a collapsed group;
        // clearing the search closes them again, back to how they were before searching.
        // Only tracked in the by-category view, so switching to it in the middle of a search opens them too.
        if (mode == ViewMode.BY_CATEGORY && q != autoExpandedQuery) {
            val wasSearching = autoExpandedQuery.isNotEmpty()
            autoExpandedQuery = q
            if (q.isNotEmpty()) {
                if (!wasSearching) expandedBeforeSearch = expandedCategoryIds.value
                expandedCategoryIds.update { expanded -> expanded + groups.map { it.category?.id } }
            } else {
                expandedCategoryIds.value = expandedBeforeSearch
            }
        }

        ShoppingListDetailUiState(
            items = visible,
            groups = groups,
            categories = categories,
            searchQuery = query,
            sortOrder = order,
            checkedFilter = filter,
            categoryFilter = selectedCategories,
            filterCategories = options.filterCategories,
            hasUncategorized = options.hasUncategorized,
            supermarketFilter = selectedSupermarkets,
            filterSupermarkets = options.filterSupermarkets,
            hasWithoutSupermarket = options.hasWithoutSupermarket,
            // Supermarkets come sorted by name from the DAO, so the ids keep that order.
            supermarketNames = supermarkets.associate { it.id to it.name }.let { names ->
                supermarketsByItem.mapValues { (_, ids) -> ids.mapNotNull(names::get) }
            },
            viewMode = mode,
            totalCount = items.size,
            checkedCount = items.count { it.isChecked },
            pendingItems = items.filter { !it.isChecked }.sortedWith(comparator),
            supermarkets = supermarkets
        )
    }.onEach { state ->
        // Selected options that no longer have items are forgotten, not just hidden.
        categoryFilter.value = state.categoryFilter
        supermarketFilter.value = state.supermarketFilter
    }

    // Muted items only matter while reminders are on: otherwise no item is notified anyway.
    private val mutedItemIds = combine(
        getNotificationSettings(),
        observeMutedReminderItems()
    ) { settings, muted -> if (settings.enabled) muted else null }

    // Existing items not in this list yet are offered as suggestions when adding one; the whole
    // catalogue is offered when creating a supermarket from here.
    // The prices of the items come with them, so the total follows any change of item or price.
    val uiState: StateFlow<ShoppingListDetailUiState> = combine(
        listState,
        getItems(),
        filtersVisible,
        expandedCategoryIds,
        mutedItemIds
    ) { state, items, visible, expanded, muted ->
        state.copy(
            notificationsEnabled = muted != null,
            mutedItemIds = muted.orEmpty(),
            pendingTotal = pendingTotal(state.pendingItems, items),
            prices = listPrices(listId, items, state),
            suggestions = items.filter { listId !in it.listIds },
            catalogItems = items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }),
            filtersVisible = visible,
            expandedCategoryIds = expanded
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingListDetailUiState())

    /** Shows or hides the filter chips; hiding them keeps the filters applied. */
    fun toggleFiltersVisible() {
        filtersVisible.update { !it }
    }

    /** Expands the group of [categoryId] (null for uncategorized) in the by-category view, or collapses it again. */
    fun toggleCategoryExpanded(categoryId: Long?) {
        expandedCategoryIds.update { if (categoryId in it) it - categoryId else it + categoryId }
    }

    /** Expands every group shown, or collapses them all if they already were. */
    fun toggleAllCategoriesExpanded() {
        val shown = uiState.value.groups.mapTo(HashSet()) { it.category?.id }
        expandedCategoryIds.update { if (it.containsAll(shown)) it - shown else it + shown }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun toggleSortOrder() {
        sortOrder.update { if (it == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING }
    }

    fun onCheckedFilterChange(filter: CheckedFilter) {
        checkedFilter.value = filter
    }

    /** Selects [option], or deselects it if it was already selected. */
    fun toggleCategoryFilter(option: CategoryFilter) {
        categoryFilter.update { if (option in it) it - option else it + option }
    }

    fun clearCategoryFilter() {
        categoryFilter.value = emptySet()
    }

    /** Selects [option], or deselects it if it was already selected. */
    fun toggleSupermarketFilter(option: SupermarketFilter) {
        supermarketFilter.update { if (option in it) it - option else it + option }
    }

    fun clearSupermarketFilter() {
        supermarketFilter.value = emptySet()
    }

    /** Clears the search and every filter, so the whole list shows again. */
    fun clearFilters() {
        searchQuery.value = ""
        checkedFilter.value = CheckedFilter.ALL
        categoryFilter.value = emptySet()
        supermarketFilter.value = emptySet()
    }

    // The chosen view mode is persisted (DataStore) and shared by all lists.
    fun toggleViewMode() {
        val next = if (uiState.value.viewMode == ViewMode.FLAT) ViewMode.BY_CATEGORY else ViewMode.FLAT
        viewModelScope.launch { setItemsViewMode(next) }
    }

    fun addItem(input: ItemInput) {
        viewModelScope.launch {
            addShoppingItem(listId, input.existingItemId, input.name, input.quantity, input.unit, input.categoryId)
        }
    }

    fun updateItem(id: Long, input: ItemInput) {
        viewModelScope.launch { updateShoppingItem(listId, id, input.name, input.quantity, input.unit, input.categoryId) }
    }

    /** Whether the item [itemId] is notified when it's due again, wherever it is (it's the same item in every list). */
    fun setNotified(itemId: Long, notified: Boolean) {
        viewModelScope.launch { setItemNotified(itemId, notified) }
    }

    fun toggleChecked(id: Long, isChecked: Boolean) {
        viewModelScope.launch { toggleShoppingItemChecked(listId, id, isChecked) }
    }

    /**
     * Marks every item of the list as bought, or all as not bought if they already were.
     * Applies to the whole list, like the progress it sits next to, not only to the filtered items.
     */
    fun toggleAllChecked() {
        val state = uiState.value
        val allChecked = state.totalCount > 0 && state.checkedCount == state.totalCount
        viewModelScope.launch { setAllShoppingItemsChecked(listId, !allChecked) }
    }

    fun addCategory(name: String) {
        viewModelScope.launch { createCategory(name) }
    }

    fun addSupermarket(name: String, itemIds: Set<Long>) {
        viewModelScope.launch { createSupermarket(name, itemIds) }
    }

    /** Takes the item out of this list; it stays available in the items screen. */
    fun removeItem(id: Long) {
        viewModelScope.launch { removeShoppingItem(listId, id) }
    }

    /**
     * The link to share what is still to buy in the app's own format, like the text: every item not
     * bought, whatever the search and filters show.
     */
    suspend fun pendingShareLink(listName: String): String = shareList(listName, uiState.value.pendingItems)
}

/** The prices of each item of the list [listId] (by id) in the order shown; items without price are left out. */
private fun listPrices(
    listId: Long,
    items: List<Item>,
    state: ShoppingListDetailUiState
): Map<Long, List<SupermarketItemPrice>> {
    val names = state.supermarkets.associate { it.id to it.name }
    val preferred = state.supermarketFilter.filterIsInstance<SupermarketFilter.Of>().mapTo(HashSet()) { it.supermarketId }
    return items
        .filter { listId in it.listIds && it.supermarketPrices.isNotEmpty() }
        .associate { it.id to orderedPrices(it.supermarketPrices, names, preferred) }
        .filterValues { it.isNotEmpty() }
}

/** Ids of the supermarkets each item is in; items in no supermarket are left out. */
private fun supermarketsByItem(supermarkets: List<Supermarket>): Map<Long, List<Long>> =
    supermarkets
        .flatMap { supermarket -> supermarket.itemIds.map { itemId -> itemId to supermarket.id } }
        .groupBy({ it.first }, { it.second })
