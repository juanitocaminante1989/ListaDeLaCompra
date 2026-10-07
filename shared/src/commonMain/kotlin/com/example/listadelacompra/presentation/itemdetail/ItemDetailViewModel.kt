package com.example.listadelacompra.presentation.itemdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.DeletePurchaseUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Detail of the item [itemId] as it is in the list [listId]; only its purchase records can be deleted here. */
class ItemDetailViewModel(
    private val listId: Long,
    private val itemId: Long,
    getShoppingItems: GetShoppingItemsUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getCategories: GetCategoriesUseCase,
    getSupermarkets: GetSupermarketsUseCase,
    getItemPurchases: GetItemPurchasesUseCase,
    private val deletePurchase: DeletePurchaseUseCase
) : ViewModel() {

    val uiState: StateFlow<ItemDetailUiState> = combine(
        getShoppingItems(listId),
        getShoppingLists(),
        getCategories(),
        getSupermarkets(),
        getItemPurchases(itemId)
    ) { items, lists, categories, supermarkets, purchases ->
        val item = items.firstOrNull { it.id == itemId }
        val listNames = lists.associate { it.id to it.name }
        ItemDetailUiState(
            isLoaded = true,
            item = item,
            listName = listNames[listId].orEmpty(),
            // An item pointing to a deleted category counts as uncategorized.
            categoryName = item?.categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name },
            // Supermarkets come sorted by name from the DAO.
            supermarketNames = supermarkets.filter { itemId in it.itemIds }.map { it.name },
            purchases = purchases.map { PurchaseRecord(it.id, it.purchasedAt, it.listId?.let(listNames::get)) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ItemDetailUiState())

    fun onDeletePurchase(id: Long) {
        viewModelScope.launch { deletePurchase(id) }
    }
}
