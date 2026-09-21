package com.example.listadelacompra.presentation.lists

import com.example.listadelacompra.domain.model.ShoppingList

data class ShoppingListsUiState(
    val shoppingLists: List<ShoppingList> = emptyList()
)
