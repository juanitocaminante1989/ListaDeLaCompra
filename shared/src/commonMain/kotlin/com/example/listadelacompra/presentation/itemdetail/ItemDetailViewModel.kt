package com.example.listadelacompra.presentation.itemdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.nutrition.suggestedSupermarket
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.DeleteItemUseCase
import com.example.listadelacompra.domain.usecase.item.DeletePurchaseUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.RemoveShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.SetItemListsUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateItemUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.nutrition.LinkItemNutritionUseCase
import com.example.listadelacompra.domain.usecase.nutrition.SearchNutritionProductsUseCase
import com.example.listadelacompra.domain.usecase.nutrition.UnlinkItemNutritionUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetItemReminderUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.presentation.detail.components.ItemInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

/**
 * Detail of the item [itemId]: when it is due again, how often it was bought, which lists it is in
 * and its nutrition values. It can be moved between lists, its purchase records deleted, and linked
 * to an Open Food Facts product.
 *
 * Opened from the list [listId], it shows the item as it is there: its quantity, edited with it,
 * and it can be taken out of that list. Opened from the items tab ([listId] null), it is the item
 * of the catalogue: edited with its lists and supermarkets, and it can be deleted.
 */
class ItemDetailViewModel(
    private val listId: Long?,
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
    private val updateItem: UpdateItemUseCase,
    private val deleteItem: DeleteItemUseCase,
    private val searchNutritionProducts: SearchNutritionProductsUseCase,
    private val linkItemNutrition: LinkItemNutritionUseCase,
    private val unlinkItemNutrition: UnlinkItemNutritionUseCase,
    private val clock: Clock
) : ViewModel() {

    private val _nutritionSearch = MutableStateFlow(NutritionSearchState())
    val nutritionSearch: StateFlow<NutritionSearchState> = _nutritionSearch.asStateFlow()
    private var searchJob: Job? = null

    private val _isLinkingNutrition = MutableStateFlow(false)
    /** True while the chosen product is being read and saved. */
    val isLinkingNutrition: StateFlow<Boolean> = _isLinkingNutrition.asStateFlow()

    private val catalog = combine(getShoppingLists(), getCategories(), getSupermarkets(), getItems(), ::Catalog)

    val uiState: StateFlow<ItemDetailUiState> = combine(
        listId?.let { getShoppingItems(it) } ?: flowOf(null),
        catalog,
        getItemPurchases(itemId),
        getItemReminder(itemId)
    ) { listItems, (lists, categories, supermarkets, allItems), purchases, reminder ->
        // From a list, the item counts as gone once it leaves that list; otherwise, once deleted.
        val inList = listItems?.firstOrNull { it.id == itemId }
        val catalogItem = allItems.firstOrNull { it.id == itemId }
        val item = catalogItem?.takeIf { listId == null || inList != null }
        val listIds = catalogItem?.listIds.orEmpty()
        val itemSupermarkets = supermarkets.filter { itemId in it.itemIds }
        val listNames = lists.associate { it.id to it.name }
        val now = clock.now().toEpochMilliseconds()
        ItemDetailUiState(
            isLoaded = true,
            item = item,
            quantity = inList?.quantity,
            listName = listId?.let(listNames::get).orEmpty(),
            // An item pointing to a deleted category counts as uncategorized.
            categoryName = item?.categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name },
            // Supermarkets come sorted by name from the DAO.
            supermarketNames = itemSupermarkets.map { it.name },
            purchases = purchases.map { PurchaseRecord(it.id, it.purchasedAt, it.listId?.let(listNames::get)) },
            forecast = reminder?.let { itemForecast(it, now) },
            weeklyPurchases = weeklyPurchaseCounts(purchases.map { it.purchasedAt }, now),
            lists = lists.map { ListMembership(it.id, it.name, it.id in listIds, it.id == listId) },
            categories = categories,
            supermarkets = supermarkets,
            nutritionSources = listOf(NutritionSource(null, null, catalogItem?.nutrition)) +
                itemSupermarkets.map { NutritionSource(it.id, it.name, catalogItem?.supermarketNutrition?.get(it.id)) }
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

    /**
     * From a list, changes the item and its quantity there; from the items tab, the item with its
     * lists and supermarkets.
     */
    fun onEdit(input: ItemInput) {
        viewModelScope.launch {
            if (listId != null) {
                updateShoppingItem(listId, itemId, input.name, input.quantity, input.unit, input.categoryId)
            } else {
                updateItem(itemId, input.name, input.unit, input.categoryId, input.listIds, input.supermarketIds)
            }
        }
    }

    /** Takes the item out of the list it was opened from; the screen then goes back by itself. */
    fun onRemoveFromList() {
        val listId = listId ?: return
        viewModelScope.launch { removeShoppingItem(listId, itemId) }
    }

    /** Deletes the item from everywhere; the screen then goes back by itself. */
    fun onDelete() {
        viewModelScope.launch { deleteItem(itemId) }
    }

    /**
     * Searches Open Food Facts for [query], dropping the results of any search still running. Each
     * result comes with the item's supermarket that sells it, if Open Food Facts tells.
     */
    fun onNutritionSearch(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _nutritionSearch.update { it.copy(isSearching = true, failed = false) }
            val itemSupermarkets = uiState.value.nutritionSources.mapNotNull { source ->
                source.supermarketId?.let { Supermarket(it, source.supermarketName.orEmpty()) }
            }
            _nutritionSearch.value = try {
                val products = searchNutritionProducts(query)
                NutritionSearchState(
                    results = products.map { NutritionSearchResult(it, suggestedSupermarket(it.stores, itemSupermarkets)?.id) }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                NutritionSearchState(failed = true)
            }
        }
    }

    /** Forgets the last search, so the next one starts clean. */
    fun onNutritionSearchClosed() {
        searchJob?.cancel()
        _nutritionSearch.value = NutritionSearchState()
    }

    /**
     * Links the item to [product], in general or in the supermarket [supermarketId]; its values
     * then show up in [uiState].
     */
    fun onLinkNutrition(product: NutritionProduct, supermarketId: Long?) {
        onNutritionSearchClosed()
        viewModelScope.launch {
            _isLinkingNutrition.value = true
            try {
                linkItemNutrition(itemId, supermarketId, product)
            } finally {
                _isLinkingNutrition.value = false
            }
        }
    }

    fun onUnlinkNutrition(supermarketId: Long?) {
        viewModelScope.launch { unlinkItemNutrition(itemId, supermarketId) }
    }
}

/**
 * The list id that stands for "opened from the items tab", since Koin's parameters can't be null.
 * Room never gives 0 as an id.
 */
const val NO_LIST = 0L

/** The lists, categories, supermarkets and items the item detail needs, read together. */
private data class Catalog(
    val lists: List<ShoppingList>,
    val categories: List<Category>,
    val supermarkets: List<Supermarket>,
    val items: List<Item>
)

private suspend fun GetItemsUseCase.current(itemId: Long) =
    invoke().first().firstOrNull { it.id == itemId }
