package com.example.listadelacompra.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.list.CreateShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val RECENT_LISTS_LIMIT = 3

class HomeViewModel(
    getShoppingLists: GetShoppingListsUseCase,
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    private val createShoppingList: CreateShoppingListUseCase
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        getShoppingLists(),
        getAllShoppingItems()
    ) { lists, items ->
        HomeUiState(
            listCount = lists.size,
            pendingItemCount = items.count { !it.isChecked },
            recentLists = lists.sortedByDescending { it.createdAt }.take(RECENT_LISTS_LIMIT)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun createList(name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = createShoppingList(name)
            onCreated(id)
        }
    }
}
