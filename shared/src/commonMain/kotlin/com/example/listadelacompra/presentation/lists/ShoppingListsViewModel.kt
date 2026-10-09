package com.example.listadelacompra.presentation.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.list.CreateShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.DeleteShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.list.RenameShoppingListUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShoppingListsViewModel(
    getShoppingLists: GetShoppingListsUseCase,
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    private val createShoppingList: CreateShoppingListUseCase,
    private val renameShoppingList: RenameShoppingListUseCase,
    private val deleteShoppingList: DeleteShoppingListUseCase
) : ViewModel() {

    val uiState: StateFlow<ShoppingListsUiState> = combine(
        getShoppingLists(),
        getAllShoppingItems()
    ) { lists, items ->
        val itemsByList = items.groupBy { it.listId }
        ShoppingListsUiState(
            shoppingLists = lists.map { list ->
                val listItems = itemsByList[list.id].orEmpty()
                ShoppingListEntry(
                    shoppingList = list,
                    itemCount = listItems.size,
                    checkedCount = listItems.count { it.isChecked },
                    pendingPreview = listItems.asSequence().filterNot { it.isChecked }.take(MAX_PENDING_PREVIEW).toList()
                )
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingListsUiState())

    fun createList(name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = createShoppingList(name)
            onCreated(id)
        }
    }

    fun renameList(id: Long, name: String) {
        viewModelScope.launch { renameShoppingList(id, name) }
    }

    fun deleteList(id: Long) {
        viewModelScope.launch { deleteShoppingList(id) }
    }
}
