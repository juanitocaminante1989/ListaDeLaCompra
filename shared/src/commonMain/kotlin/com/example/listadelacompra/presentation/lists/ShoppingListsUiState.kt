package com.example.listadelacompra.presentation.lists

import com.example.listadelacompra.domain.model.ShoppingList

/** A list together with how many of its items there are and how many are already bought. */
data class ShoppingListEntry(
    val shoppingList: ShoppingList,
    val itemCount: Int,
    val checkedCount: Int
)

data class ShoppingListsUiState(
    val shoppingLists: List<ShoppingListEntry> = emptyList()
)
