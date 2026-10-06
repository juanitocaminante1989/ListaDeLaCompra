package com.example.listadelacompra.presentation.navigation

import kotlinx.serialization.Serializable

/** Type-safe navigation routes; arguments are encoded by the navigation library on every platform. */
sealed interface Screen {
    @Serializable
    data object Home : Screen

    @Serializable
    data object ShoppingLists : Screen

    @Serializable
    data object Categories : Screen

    @Serializable
    data object AllItems : Screen

    @Serializable
    data object Supermarkets : Screen

    @Serializable
    data class ShoppingListDetail(val listId: Long, val listName: String) : Screen

    @Serializable
    data class ItemDetail(val listId: Long, val itemId: Long) : Screen

    @Serializable
    data object Settings : Screen
}
