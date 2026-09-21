package com.example.listadelacompra.presentation.detail

import com.example.listadelacompra.domain.model.ShoppingItem

data class ShoppingListDetailUiState(
    val items: List<ShoppingItem> = emptyList()
)
