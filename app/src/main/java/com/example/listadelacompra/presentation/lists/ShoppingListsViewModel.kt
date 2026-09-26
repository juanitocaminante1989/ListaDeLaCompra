package com.example.listadelacompra.presentation.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.usecase.category.CreateCategoryUseCase
import com.example.listadelacompra.domain.usecase.list.CreateShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.DeleteShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.list.RenameShoppingListUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShoppingListsViewModel(
    getShoppingLists: GetShoppingListsUseCase,
    private val createShoppingList: CreateShoppingListUseCase,
    private val createCategory: CreateCategoryUseCase,
    private val renameShoppingList: RenameShoppingListUseCase,
    private val deleteShoppingList: DeleteShoppingListUseCase
) : ViewModel() {

    val uiState: StateFlow<ShoppingListsUiState> = getShoppingLists()
        .map { ShoppingListsUiState(shoppingLists = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingListsUiState())

    fun createList(name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = createShoppingList(name)
            onCreated(id)
        }
    }

    fun createCategory(name: String) {
        viewModelScope.launch { createCategory.invoke(name) }
    }

    fun renameList(id: Long, name: String) {
        viewModelScope.launch { renameShoppingList(id, name) }
    }

    fun deleteList(id: Long) {
        viewModelScope.launch { deleteShoppingList(id) }
    }
}
