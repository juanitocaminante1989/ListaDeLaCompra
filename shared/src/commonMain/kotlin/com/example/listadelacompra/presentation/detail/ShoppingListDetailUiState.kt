package com.example.listadelacompra.presentation.detail

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.price.ListTotal
import com.example.listadelacompra.domain.price.SupermarketItemPrice
import com.example.listadelacompra.presentation.common.CategoryFilter
import com.example.listadelacompra.presentation.common.SortOrder
import com.example.listadelacompra.presentation.common.SupermarketFilter

/**
 * Items of one category; [category] is null for items without category.
 * [checkedCount] and [totalCount] count every item of the category in the list, ignoring the filters.
 */
data class CategoryGroup(
    val category: Category?,
    val items: List<ShoppingItem>,
    val checkedCount: Int = 0,
    val totalCount: Int = items.size
)

/**
 * What the list detail screen shows: the visible items (flat or in [groups]), the filters with
 * their options, and the counters of the whole list.
 */
data class ShoppingListDetailUiState(
    /**
     * Items already filtered by [searchQuery] (item or category name), [checkedFilter],
     * [categoryFilter] and [supermarketFilter], and sorted by [sortOrder].
     */
    val items: List<ShoppingItem> = emptyList(),
    val groups: List<CategoryGroup> = emptyList(),
    val categories: List<Category> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.ASCENDING,
    val checkedFilter: CheckedFilter = CheckedFilter.ALL,
    /** Selected category options; empty means all categories. */
    val categoryFilter: Set<CategoryFilter> = emptySet(),
    /** Categories offered by the category filter: those used by some item of the list. */
    val filterCategories: List<Category> = emptyList(),
    /** Whether the list has items without category, so that option is offered. */
    val hasUncategorized: Boolean = false,
    /** Selected supermarket options; empty means all supermarkets. */
    val supermarketFilter: Set<SupermarketFilter> = emptySet(),
    /** Supermarkets offered by the supermarket filter: those that have some item of the list. */
    val filterSupermarkets: List<Supermarket> = emptyList(),
    /** Whether the list has items in no supermarket, so that option is offered. */
    val hasWithoutSupermarket: Boolean = false,
    /** Names of the supermarkets of each item of the list, by item id, sorted; missing if it has none. */
    val supermarketNames: Map<Long, List<String>> = emptyMap(),
    /**
     * Prices of each item of the list in its supermarkets, by item id, in the order shown: those of
     * the filtered supermarkets first, then the cheapest; missing if it has none.
     */
    val prices: Map<Long, List<SupermarketItemPrice>> = emptyMap(),
    /** List of supermarkets ordered by name. */
    val supermarkets: List<Supermarket> = emptyList(),
    /** Whether the filter chips are shown; they start hidden to keep the screen light. */
    val filtersVisible: Boolean = false,
    val viewMode: ViewMode = ViewMode.FLAT,
    /**
     * Category ids whose group is expanded in [ViewMode.BY_CATEGORY]; null stands for the
     * uncategorized group. Groups start collapsed.
     */
    val expandedCategoryIds: Set<Long?> = emptySet(),
    /** Counts over the whole list, ignoring [searchQuery] and the filters. */
    val totalCount: Int = 0,
    val checkedCount: Int = 0,
    /** Every item of the list still to buy, by name, ignoring [searchQuery] and the filters; what is shared. */
    val pendingItems: List<ShoppingItem> = emptyList(),
    /**
     * What [pendingItems] are reckoned to cost, ignoring [searchQuery] and the filters; items without
     * price are left out and counted apart.
     */
    val pendingTotal: ListTotal = ListTotal(0.0, 0, 0),
    /** Existing items not in this list, offered when adding an item. */
    val suggestions: List<Item> = emptyList(),
    /** Every item, sorted by name, offered when creating a supermarket. */
    val catalogItems: List<Item> = emptyList(),
    /** Whether purchase reminders are on, so each item's menu offers to notify it or not. */
    val notificationsEnabled: Boolean = false,
    /** Ids of the items the user chose not to be notified about; the rest are notified. */
    val mutedItemIds: Set<Long> = emptySet()
) {
    /** Whether the item [itemId] is notified, or null while reminders are off and it can't be chosen. */
    fun notifiedOf(itemId: Long): Boolean? = if (notificationsEnabled) itemId !in mutedItemIds else null

    /**
     * How many of the filters behind the filters button (category, supermarket) are narrowing the
     * list; the bought-state chips are always shown, so they don't count.
     */
    val activeFilterCount: Int
        get() = listOf(categoryFilter.isNotEmpty(), supermarketFilter.isNotEmpty()).count { it }

    /** Whether every group shown is expanded, so the shortcut collapses them instead. */
    val allGroupsExpanded: Boolean
        get() = groups.isNotEmpty() && groups.all { it.category?.id in expandedCategoryIds }

    /** Whether the search or any filter may be hiding items. */
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() || checkedFilter != CheckedFilter.ALL ||
            categoryFilter.isNotEmpty() || supermarketFilter.isNotEmpty()
}
