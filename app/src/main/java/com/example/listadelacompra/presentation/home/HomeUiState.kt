package com.example.listadelacompra.presentation.home

import com.example.listadelacompra.domain.model.ShoppingList

data class HomeUiState(
    val listCount: Int = 0,
    val pendingItemCount: Int = 0,
    /** Most recently created lists, newest first. */
    val recentLists: List<ShoppingList> = emptyList()
)
