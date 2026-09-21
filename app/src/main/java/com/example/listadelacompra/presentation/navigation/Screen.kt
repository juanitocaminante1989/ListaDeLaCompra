package com.example.listadelacompra.presentation.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    data object ShoppingLists : Screen("shopping_lists")

    data object ShoppingListDetail : Screen("shopping_list_detail/{listId}/{listName}") {
        fun createRoute(listId: Long, listName: String): String =
            "shopping_list_detail/$listId/${Uri.encode(listName)}"
    }

    data object Settings : Screen("settings")
}
