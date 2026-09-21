package com.example.listadelacompra.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.usecase.item.AddShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.DeleteShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.ToggleShoppingItemCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShoppingListDetailViewModel(
    private val listId: Long,
    getShoppingItems: GetShoppingItemsUseCase,
    private val addShoppingItem: AddShoppingItemUseCase,
    private val updateShoppingItem: UpdateShoppingItemUseCase,
    private val toggleShoppingItemChecked: ToggleShoppingItemCheckedUseCase,
    private val deleteShoppingItem: DeleteShoppingItemUseCase
) : ViewModel() {

    val uiState: StateFlow<ShoppingListDetailUiState> = getShoppingItems(listId)
        .map { ShoppingListDetailUiState(items = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingListDetailUiState())

    fun addItem(name: String, quantity: Int, unit: ItemUnit) {
        viewModelScope.launch { addShoppingItem(listId, name, quantity, unit) }
    }

    fun updateItem(id: Long, name: String, quantity: Int, unit: ItemUnit) {
        viewModelScope.launch { updateShoppingItem(id, name, quantity, unit) }
    }

    fun toggleChecked(id: Long, isChecked: Boolean) {
        viewModelScope.launch { toggleShoppingItemChecked(id, isChecked) }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch { deleteShoppingItem(id) }
    }
}
