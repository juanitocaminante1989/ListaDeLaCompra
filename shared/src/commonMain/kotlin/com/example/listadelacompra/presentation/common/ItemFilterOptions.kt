package com.example.listadelacompra.presentation.common

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Supermarket

/**
 * The category and supermarket filters over [items], shared by the list detail and the items
 * screen: which options are offered, and whether an item passes the selected ones.
 *
 * Items pointing to a category that no longer exists count as uncategorized, and supermarkets
 * that no longer exist are ignored.
 *
 * @param categories every category, in the order the options are offered.
 * @param supermarkets every supermarket, in the order the options are offered.
 */
class ItemFilterOptions<T>(
    items: List<T>,
    categories: List<Category>,
    supermarkets: List<Supermarket>,
    private val categoryIdOf: (T) -> Long?,
    private val supermarketIdsOf: (T) -> Collection<Long>
) {
    private val categoryIds = categories.mapTo(HashSet()) { it.id }
    private val supermarketIds = supermarkets.mapTo(HashSet()) { it.id }

    private val usedCategoryIds = items.mapNotNullTo(HashSet()) { validCategoryId(it) }
    private val usedSupermarketIds = items.flatMapTo(HashSet()) { validSupermarketIds(it) }

    /** Categories offered by the filter: those used by some item. */
    val filterCategories: List<Category> = categories.filter { it.id in usedCategoryIds }

    /** Whether some item has no category, so that option is offered. */
    val hasUncategorized: Boolean = items.any { validCategoryId(it) == null }

    /** Supermarkets offered by the filter: those that have some item. */
    val filterSupermarkets: List<Supermarket> = supermarkets.filter { it.id in usedSupermarketIds }

    /** Whether some item is in no supermarket, so that option is offered. */
    val hasWithoutSupermarket: Boolean = items.any { validSupermarketIds(it).isEmpty() }

    /** The item's category, or null if it has none or it no longer exists. */
    fun validCategoryId(item: T): Long? = categoryIdOf(item)?.takeIf { it in categoryIds }

    private fun validSupermarketIds(item: T): Set<Long> = supermarketIdsOf(item).filterTo(HashSet()) { it in supermarketIds }

    /**
     * [selected] without the options that no longer have items (last one deleted, category
     * removed), so they don't silently come back when an item of that category is added again.
     */
    fun availableCategories(selected: Set<CategoryFilter>): Set<CategoryFilter> = selected.filterTo(HashSet()) {
        when (it) {
            is CategoryFilter.Of -> it.categoryId in usedCategoryIds
            CategoryFilter.Uncategorized -> hasUncategorized
        }
    }

    /** Like [availableCategories], for the supermarket options. */
    fun availableSupermarkets(selected: Set<SupermarketFilter>): Set<SupermarketFilter> = selected.filterTo(HashSet()) {
        when (it) {
            is SupermarketFilter.Of -> it.supermarketId in usedSupermarketIds
            SupermarketFilter.NoSupermarket -> hasWithoutSupermarket
        }
    }

    /**
     * Whether [item] passes the selected options; no option selected lets every item pass. An
     * item in several supermarkets passes if any of them is selected.
     */
    fun matches(item: T, categories: Set<CategoryFilter>, supermarkets: Set<SupermarketFilter>): Boolean {
        if (categories.isNotEmpty()) {
            val option = validCategoryId(item)?.let { CategoryFilter.Of(it) } ?: CategoryFilter.Uncategorized
            if (option !in categories) return false
        }
        if (supermarkets.isEmpty()) return true
        val ids = validSupermarketIds(item)
        return if (ids.isEmpty()) {
            SupermarketFilter.NoSupermarket in supermarkets
        } else {
            ids.any { SupermarketFilter.Of(it) in supermarkets }
        }
    }
}
