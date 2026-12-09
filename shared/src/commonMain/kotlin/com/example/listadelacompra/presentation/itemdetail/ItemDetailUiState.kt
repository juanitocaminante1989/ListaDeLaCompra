package com.example.listadelacompra.presentation.itemdetail

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.model.StoreChain
import com.example.listadelacompra.domain.model.StoreLink
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.model.SupermarketPrices

/** A time the item was bought; [listName] is null when that list was deleted. */
data class PurchaseRecord(
    val id: Long,
    val purchasedAt: Long,
    val listName: String?
)

/** A list and whether the item is in it; [isCurrent] is the list the detail was opened from. */
data class ListMembership(
    val listId: Long,
    val name: String,
    val inList: Boolean,
    val isCurrent: Boolean
)

/**
 * Where the item can have nutrition values: in general ([supermarketId] null) or in one of the
 * supermarkets where it is sold, called [supermarketName]. [product] is null when not linked there.
 */
data class NutritionSource(
    val supermarketId: Long?,
    val supermarketName: String?,
    val product: NutritionProduct?
)

/**
 * A product found in Open Food Facts and the supermarket of the item that, by Open Food Facts'
 * shops, sells it ([suggestedSupermarketId]; null when none or unclear).
 */
data class NutritionSearchResult(
    val product: NutritionProduct,
    val suggestedSupermarketId: Long?
)

/**
 * A search of Open Food Facts from the item detail. [results] is null until a search ends, and
 * [failed] tells that the last one couldn't be done (usually, no connection).
 */
data class NutritionSearchState(
    val isSearching: Boolean = false,
    val results: List<NutritionSearchResult>? = null,
    val failed: Boolean = false
)

/**
 * What the item costs in one of the supermarkets where it is sold: [price] is null when it has
 * none, and [productCode] is the barcode its price is looked up by on Open Prices (its product
 * there or its general one); null when it isn't linked to any. [storeLink] is the EasyCompra
 * product it is linked to there, which keeps its price up to date; null when it isn't linked.
 */
data class PriceSource(
    val supermarketId: Long,
    val supermarketName: String,
    val price: ItemPrice?,
    val productCode: String?,
    val storeLink: StoreLink? = null
)

/**
 * A search of the EasyCompra catalog of the supermarket [supermarketId] for a product to link the
 * item to. [chain] is the chain that supermarket is, and [noChain] tells that EasyCompra has none
 * like it (only known once the chains were read). [results] is null until a search ends, and
 * [failed] tells that it couldn't be done (usually, no connection).
 */
data class StoreSearchState(
    val supermarketId: Long? = null,
    val chain: StoreChain? = null,
    val noChain: Boolean = false,
    val isSearching: Boolean = false,
    val results: List<StoreProduct>? = null,
    val failed: Boolean = false
)

/**
 * A look-up of Open Prices for the item in the supermarket [supermarketId]. [results] is null until
 * it ends, and [failed] tells that it couldn't be done (usually, no connection).
 *
 * When the item isn't linked to any product, its prices are looked up by a product searched by
 * name: [products] are those found (null until a search ends; [productsFailed] when it couldn't be
 * done) and [pickedProduct] the one whose prices are shown, which is never kept.
 */
data class PriceSearchState(
    val supermarketId: Long? = null,
    val isSearching: Boolean = false,
    val results: SupermarketPrices? = null,
    val failed: Boolean = false,
    val isSearchingProducts: Boolean = false,
    val products: List<PriceProduct>? = null,
    val productsFailed: Boolean = false,
    val pickedProduct: PriceProduct? = null
)

/**
 * What the item detail shows: the item (and its quantity, when opened from a list), its lists, purchases, when it is
 * due again and its nutrition values.
 */
data class ItemDetailUiState(
    /** False until the data is first read, so a missing [item] isn't taken for a removed one. */
    val isLoaded: Boolean = false,
    /**
     * The item; null once it is deleted or, when the detail was opened from a list, no longer in
     * that list.
     */
    val item: Item? = null,
    /** Its quantity in the list the detail was opened from; null when opened from the items tab. */
    val quantity: Int? = null,
    val listName: String = "",
    /** Null when the item has no category. */
    val categoryName: String? = null,
    /** Sorted by name; empty when the item is in no supermarket. */
    val supermarketNames: List<String> = emptyList(),
    /** Every time the item was bought, in any list, the most recent first. */
    val purchases: List<PurchaseRecord> = emptyList(),
    /** When it is due again; null until it has been bought often enough to tell. */
    val forecast: ItemForecast? = null,
    /** Purchases in each of the last [PURCHASE_WEEKS] weeks, the oldest first. */
    val weeklyPurchases: List<Int> = emptyList(),
    /** Every list, in their order, with whether the item is in it. */
    val lists: List<ListMembership> = emptyList(),
    /** Offered when editing the item. */
    val categories: List<Category> = emptyList(),
    /** Every supermarket, offered when editing the item from the items tab. */
    val supermarkets: List<Supermarket> = emptyList(),
    /** In general first, then each supermarket where the item is sold, by name. */
    val nutritionSources: List<NutritionSource> = listOf(NutritionSource(null, null, null)),
    /** Each supermarket where the item is sold, by name, with its price there. */
    val prices: List<PriceSource> = emptyList()
) {
    val lastPurchase: PurchaseRecord?
        get() = purchases.firstOrNull()
}
