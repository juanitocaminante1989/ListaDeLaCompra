package com.example.listadelacompra.presentation.common

/** One option of the category filter; several can be selected at once. */
sealed interface CategoryFilter {
    /** Items without category (or whose category no longer exists). */
    data object Uncategorized : CategoryFilter
    data class Of(val categoryId: Long) : CategoryFilter
}
