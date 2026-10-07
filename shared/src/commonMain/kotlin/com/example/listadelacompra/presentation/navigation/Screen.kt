package com.example.listadelacompra.presentation.navigation

import com.example.listadelacompra.presentation.catalog.CatalogTab
import kotlinx.serialization.Serializable

/** Type-safe navigation routes; arguments are encoded by the navigation library on every platform. */
sealed interface Screen {
    /** Lists, categories, supermarkets and items, one tab each; [tab] is the name of the [CatalogTab] to open. */
    @Serializable
    data class Catalog(val tab: String = CatalogTab.LISTS.name) : Screen

    @Serializable
    data class ShoppingListDetail(val listId: Long, val listName: String) : Screen

    @Serializable
    data class ItemDetail(val listId: Long, val itemId: Long) : Screen

    @Serializable
    data object Settings : Screen
}
