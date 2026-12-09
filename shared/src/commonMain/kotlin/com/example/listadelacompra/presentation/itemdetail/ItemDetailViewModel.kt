package com.example.listadelacompra.presentation.itemdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.model.StoreProduct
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
import com.example.listadelacompra.domain.usecase.price.SearchPriceProductsUseCase
import com.example.listadelacompra.domain.usecase.price.SearchSupermarketPricesUseCase
import com.example.listadelacompra.domain.usecase.price.SetItemPriceUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetItemReminderUseCase
import com.example.listadelacompra.domain.usecase.store.LinkStoreProductUseCase
import com.example.listadelacompra.domain.usecase.store.RefreshStoreProductsUseCase
import com.example.listadelacompra.domain.usecase.store.SearchStoreProductsUseCase
import com.example.listadelacompra.domain.usecase.store.UnlinkStoreProductUseCase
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
 * and its nutrition values and prices. It can be moved between lists, its purchase records deleted,
 * linked to an Open Food Facts product and given a price in each supermarket, typed or from Open
 * Prices, or linked there to an EasyCompra product that keeps its price and nutrition values up to
 * date: they are refreshed from it every time the detail is opened.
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
    private val searchSupermarketPrices: SearchSupermarketPricesUseCase,
    private val searchPriceProducts: SearchPriceProductsUseCase,
    private val setItemPrice: SetItemPriceUseCase,
    private val searchStoreProducts: SearchStoreProductsUseCase,
    private val linkStoreProduct: LinkStoreProductUseCase,
    private val unlinkStoreProduct: UnlinkStoreProductUseCase,
    refreshStoreProducts: RefreshStoreProductsUseCase,
    private val clock: Clock
) : ViewModel() {

    private val _nutritionSearch = MutableStateFlow(NutritionSearchState())
    val nutritionSearch: StateFlow<NutritionSearchState> = _nutritionSearch.asStateFlow()
    private var searchJob: Job? = null

    private val _isLinkingNutrition = MutableStateFlow(false)
    /** True while the chosen product is being read and saved. */
    val isLinkingNutrition: StateFlow<Boolean> = _isLinkingNutrition.asStateFlow()

    private val _priceSearch = MutableStateFlow(PriceSearchState())
    val priceSearch: StateFlow<PriceSearchState> = _priceSearch.asStateFlow()
    private var priceJob: Job? = null

    private val _storeSearch = MutableStateFlow(StoreSearchState())
    val storeSearch: StateFlow<StoreSearchState> = _storeSearch.asStateFlow()
    private var storeJob: Job? = null

    init {
        // What is linked to EasyCompra is brought up to date as soon as the detail opens.
        viewModelScope.launch { refreshStoreProducts(listOf(itemId)) }
    }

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
                itemSupermarkets.map { NutritionSource(it.id, it.name, catalogItem?.supermarketNutrition?.get(it.id)) },
            prices = itemSupermarkets.map {
                PriceSource(
                    supermarketId = it.id,
                    supermarketName = it.name,
                    price = catalogItem?.supermarketPrices?.get(it.id),
                    productCode = catalogItem?.productCodeIn(it.id),
                    storeLink = catalogItem?.supermarketStoreLinks?.get(it.id)
                )
            }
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

    /**
     * Looks up on Open Prices what the item costs in the supermarket [supermarketId], by its linked
     * product, dropping any look-up still running. With no product linked there is nothing to look
     * up by yet: the state only tells which supermarket it is for, and a product is searched by
     * name with [onPriceProductSearch].
     */
    fun onPriceSearch(supermarketId: Long) {
        priceJob?.cancel()
        val source = uiState.value.prices.firstOrNull { it.supermarketId == supermarketId }
        _priceSearch.value = PriceSearchState(supermarketId)
        if (source != null && source.storeLink == null) {
            startStoreSearch(supermarketId, source.supermarketName, uiState.value.item?.name.orEmpty(), source.productCode)
        }
        val code = source?.productCode ?: return
        lookUpPrices(code, source.supermarketName)
    }

    /** Searches Open Prices for products called like [query], dropping any search still running. */
    fun onPriceProductSearch(query: String) {
        priceJob?.cancel()
        priceJob = viewModelScope.launch {
            _priceSearch.update { it.copy(isSearchingProducts = true, productsFailed = false, pickedProduct = null, results = null) }
            val found = try {
                searchPriceProducts(query)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            _priceSearch.update { it.copy(isSearchingProducts = false, products = found, productsFailed = found == null) }
        }
    }

    /** Shows the prices of [product], found by name, in the supermarket of the open look-up. */
    fun onPriceProductPicked(product: PriceProduct) {
        val source = uiState.value.prices.firstOrNull { it.supermarketId == _priceSearch.value.supermarketId } ?: return
        priceJob?.cancel()
        _priceSearch.update { it.copy(pickedProduct = product) }
        lookUpPrices(product.code, source.supermarketName)
    }

    /** Goes back from the prices of the product found by name to the products found. */
    fun onPriceProductCleared() {
        priceJob?.cancel()
        _priceSearch.update { it.copy(pickedProduct = null, isSearching = false, results = null, failed = false) }
    }

    private fun lookUpPrices(code: String, supermarketName: String) {
        priceJob = viewModelScope.launch {
            _priceSearch.update { it.copy(isSearching = true, results = null, failed = false) }
            val results = try {
                searchSupermarketPrices(code, supermarketName)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            _priceSearch.update { it.copy(isSearching = false, results = results, failed = results == null) }
        }
    }

    /** Forgets the last look-up of prices, so the next one starts clean. */
    fun onPriceSearchClosed() {
        priceJob?.cancel()
        _priceSearch.value = PriceSearchState()
        storeJob?.cancel()
        _storeSearch.value = StoreSearchState()
    }

    /** Searches the EasyCompra catalog of the supermarket of the open look-up for [query]. */
    fun onStoreSearch(query: String) {
        val source = uiState.value.prices.firstOrNull { it.supermarketId == _priceSearch.value.supermarketId } ?: return
        startStoreSearch(source.supermarketId, source.supermarketName, query, source.productCode)
    }

    /**
     * Searches the catalog of the chain the supermarket [supermarketName] is for [query], with the
     * product of the item's [barcode] first, dropping any search still running.
     */
    private fun startStoreSearch(supermarketId: Long, supermarketName: String, query: String, barcode: String?) {
        storeJob?.cancel()
        storeJob = viewModelScope.launch {
            val known = _storeSearch.value.takeIf { it.supermarketId == supermarketId }?.chain
            _storeSearch.value = StoreSearchState(supermarketId, known, isSearching = true)
            _storeSearch.value = try {
                val chain = known ?: searchStoreProducts.chainOf(supermarketName)
                if (chain == null) {
                    StoreSearchState(supermarketId, noChain = true)
                } else {
                    StoreSearchState(supermarketId, chain, results = searchStoreProducts(chain, query, barcode))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                StoreSearchState(supermarketId, known, failed = true)
            }
        }
    }

    /** Links the item in the supermarket [supermarketId] to the EasyCompra [product]. */
    fun onLinkStoreProduct(supermarketId: Long, product: StoreProduct) {
        onPriceSearchClosed()
        viewModelScope.launch { linkStoreProduct(itemId, supermarketId, product) }
    }

    /** Unlinks the item in the supermarket [supermarketId] from its EasyCompra product. */
    fun onUnlinkStoreProduct(supermarketId: Long) {
        onPriceSearchClosed()
        viewModelScope.launch { unlinkStoreProduct(itemId, supermarketId) }
    }

    /** Gives the item [price], one found on Open Prices, in the supermarket [supermarketId]. */
    fun onPickPrice(supermarketId: Long, price: ItemPrice) {
        onPriceSearchClosed()
        viewModelScope.launch { setItemPrice(itemId, supermarketId, price) }
    }

    /** Gives the item a price the user typed in the supermarket [supermarketId], as of today. */
    fun onTypePrice(supermarketId: Long, amount: Double, grams: Double?) {
        onPriceSearchClosed()
        viewModelScope.launch { setItemPrice.typed(itemId, supermarketId, amount, grams) }
    }

    fun onRemovePrice(supermarketId: Long) {
        onPriceSearchClosed()
        viewModelScope.launch { setItemPrice(itemId, supermarketId, null) }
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
