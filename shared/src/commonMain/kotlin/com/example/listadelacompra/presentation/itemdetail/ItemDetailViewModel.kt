package com.example.listadelacompra.presentation.itemdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.DeletePurchaseUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.RemoveShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.SetItemListsUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetItemReminderUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.presentation.detail.components.ItemInput
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * Detail of the item [itemId] as it is in the list [listId]: when it is due again, how often it
 * was bought and which lists it is in. It can be edited, moved between lists or taken out of this
 * one, and its purchase records deleted.
 */
class ItemDetailViewModel(
    private val listId: Long,
    private val itemId: Long,
    getShoppingItems: GetShoppingItemsUseCase,
    private val getItems: GetItemsUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getCategories: GetCategoriesUseCase,
    getSupermarkets: GetSupermarketsUseCase,
    getItemPurchases: GetItemPurchasesUseCase,
    getItemReminder: GetItemReminderUseCase,
    private val deletePurchase: DeletePurchaseUseCase,
    private val setItemLists: SetItemListsUseCase,
    private val updateShoppingItem: UpdateShoppingItemUseCase,
    private val removeShoppingItem: RemoveShoppingItemUseCase,
    private val clock: Clock
) : ViewModel() {

    private val catalog = combine(getShoppingLists(), getCategories(), getSupermarkets(), getItems(), ::Catalog)

    val uiState: StateFlow<ItemDetailUiState> = combine(
        getShoppingItems(listId),
        catalog,
        getItemPurchases(itemId),
        getItemReminder(itemId)
    ) { items, (lists, categories, supermarkets, allItems), purchases, reminder ->
        val item = items.firstOrNull { it.id == itemId }
        val listIds = allItems.firstOrNull { it.id == itemId }?.listIds.orEmpty()
        val listNames = lists.associate { it.id to it.name }
        val now = clock.now().toEpochMilliseconds()
        ItemDetailUiState(
            isLoaded = true,
            item = item,
            listName = listNames[listId].orEmpty(),
            // An item pointing to a deleted category counts as uncategorized.
            categoryName = item?.categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name },
            // Supermarkets come sorted by name from the DAO.
            supermarketNames = supermarkets.filter { itemId in it.itemIds }.map { it.name },
            purchases = purchases.map { PurchaseRecord(it.id, it.purchasedAt, it.listId?.let(listNames::get)) },
            forecast = reminder?.let { itemForecast(it, now) },
            weeklyPurchases = weeklyPurchaseCounts(purchases.map { it.purchasedAt }, now),
            lists = lists.map { ListMembership(it.id, it.name, it.id in listIds, it.id == listId) },
            categories = categories
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ItemDetailUiState())

    fun onDeletePurchase(id: Long) {
        viewModelScope.launch { deletePurchase(id) }
    }

    /** Puts the item in the list [otherListId] or takes it out of it. */
    fun onListToggle(otherListId: Long, inList: Boolean) {
        viewModelScope.launch {
            val item = getItems.current(itemId) ?: return@launch
            setItemLists(item, if (inList) item.listIds + otherListId else item.listIds - otherListId)
        }
    }

    fun onEdit(input: ItemInput) {
        viewModelScope.launch { updateShoppingItem(listId, itemId, input.name, input.quantity, input.unit, input.categoryId) }
    }

    /** Takes the item out of this list; the screen then goes back by itself. */
    fun onRemoveFromList() {
        viewModelScope.launch { removeShoppingItem(listId, itemId) }
    }
}

/** The lists, categories, supermarkets and items the item detail needs, read together. */
private data class Catalog(
    val lists: List<ShoppingList>,
    val categories: List<Category>,
    val supermarkets: List<Supermarket>,
    val items: List<Item>
)

private suspend fun GetItemsUseCase.current(itemId: Long) =
    invoke().first().firstOrNull { it.id == itemId }
