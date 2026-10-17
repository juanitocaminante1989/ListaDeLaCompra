package com.example.listadelacompra.presentation.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.list.CreateShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.DeleteShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.GetPinnedListIdUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.list.RenameShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.SetPinnedListIdUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * State and actions of the lists tab: every list with its progress, and creating, renaming,
 * pinning and deleting them.
 */
class ShoppingListsViewModel(
    getShoppingLists: GetShoppingListsUseCase,
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    getPinnedListId: GetPinnedListIdUseCase,
    private val setPinnedListId: SetPinnedListIdUseCase,
    private val createShoppingList: CreateShoppingListUseCase,
    private val renameShoppingList: RenameShoppingListUseCase,
    private val deleteShoppingList: DeleteShoppingListUseCase
) : ViewModel() {

    val uiState: StateFlow<ShoppingListsUiState> = combine(
        getShoppingLists(),
        getAllShoppingItems(),
        getPinnedListId()
    ) { lists, items, pinnedId ->
        ShoppingListsUiState(shoppingLists = shoppingListEntries(lists, items, pinnedId))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingListsUiState())

    fun createList(name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = createShoppingList(name)
            onCreated(id)
        }
    }

    /** Pins the list [id] to be always featured, or unpins it if it already was. */
    fun togglePinned(id: Long) {
        val pinned = uiState.value.shoppingLists.any { it.shoppingList.id == id && it.isPinned }
        viewModelScope.launch { setPinnedListId(if (pinned) null else id) }
    }

    fun renameList(id: Long, name: String) {
        viewModelScope.launch { renameShoppingList(id, name) }
    }

    fun deleteList(id: Long) {
        viewModelScope.launch { deleteShoppingList(id) }
    }
}
