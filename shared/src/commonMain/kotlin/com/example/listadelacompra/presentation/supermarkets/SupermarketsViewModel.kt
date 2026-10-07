package com.example.listadelacompra.presentation.supermarkets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.CreateSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.DeleteSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.UpdateSupermarketUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SupermarketsUiState(
    /** Every supermarket, sorted by name. */
    val supermarkets: List<Supermarket> = emptyList(),
    /** Every item, sorted by name, to search and add to a supermarket. */
    val items: List<Item> = emptyList(),
    /** Every category, sorted by name, to group the items in the supermarket editor. */
    val categories: List<Category> = emptyList()
)

class SupermarketsViewModel(
    getSupermarkets: GetSupermarketsUseCase,
    getItems: GetItemsUseCase,
    getCategories: GetCategoriesUseCase,
    private val createSupermarket: CreateSupermarketUseCase,
    private val updateSupermarket: UpdateSupermarketUseCase,
    private val deleteSupermarket: DeleteSupermarketUseCase
) : ViewModel() {

    val uiState: StateFlow<SupermarketsUiState> = combine(
        getSupermarkets(),
        getItems(),
        getCategories()
    ) { supermarkets, items, categories ->
        SupermarketsUiState(
            supermarkets = supermarkets,
            items = items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }),
            categories = categories
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SupermarketsUiState())

    fun create(name: String, itemIds: Set<Long>) {
        viewModelScope.launch { createSupermarket(name, itemIds) }
    }

    fun update(id: Long, name: String, itemIds: Set<Long>) {
        viewModelScope.launch { updateSupermarket(id, name, itemIds) }
    }

    /** Deletes the supermarket; its items stay. */
    fun delete(id: Long) {
        viewModelScope.launch { deleteSupermarket(id) }
    }
}
