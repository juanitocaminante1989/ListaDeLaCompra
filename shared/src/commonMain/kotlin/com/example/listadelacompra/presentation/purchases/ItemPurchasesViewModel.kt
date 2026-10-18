package com.example.listadelacompra.presentation.purchases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.DeleteItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.DeletePurchaseUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.presentation.itemdetail.PurchaseRecord
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the purchase records of one item show. */
data class ItemPurchasesUiState(
    /** False until the data is first read, so a missing [item] isn't taken for a deleted one. */
    val isLoaded: Boolean = false,
    /** Null once the item no longer exists. */
    val item: Item? = null,
    /** Null when the item has no category. */
    val categoryName: String? = null,
    /** Every time the item was bought, in any list, the most recent first. */
    val purchases: List<PurchaseRecord> = emptyList()
)

/** The purchase records of the item [itemId], to delete them one by one or all at once. */
class ItemPurchasesViewModel(
    private val itemId: Long,
    getItems: GetItemsUseCase,
    getCategories: GetCategoriesUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getItemPurchases: GetItemPurchasesUseCase,
    private val deletePurchase: DeletePurchaseUseCase,
    private val deleteItemPurchases: DeleteItemPurchasesUseCase
) : ViewModel() {

    val uiState: StateFlow<ItemPurchasesUiState> = combine(
        getItems(),
        getCategories(),
        getShoppingLists(),
        getItemPurchases(itemId)
    ) { items, categories, lists, purchases ->
        val item = items.firstOrNull { it.id == itemId }
        val listNames = lists.associate { it.id to it.name }
        ItemPurchasesUiState(
            isLoaded = true,
            item = item,
            categoryName = item?.categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name },
            purchases = purchases.map { PurchaseRecord(it.id, it.purchasedAt, it.listId?.let(listNames::get)) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ItemPurchasesUiState())

    fun onDeletePurchase(id: Long) {
        viewModelScope.launch { deletePurchase(id) }
    }

    fun onDeleteAll() {
        viewModelScope.launch { deleteItemPurchases(itemId) }
    }
}
