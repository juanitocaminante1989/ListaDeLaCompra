package com.example.listadelacompra.presentation.purchases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.usecase.item.GetAllPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** An item that was bought at least once: how many times and when it was bought last (epoch millis). */
data class ItemPurchasesSummary(
    val itemId: Long,
    val name: String,
    val purchaseCount: Int,
    val lastPurchasedAt: Long
)

/** How the purchase records are ordered: by name, or by how many times each item was bought. */
enum class PurchaseRecordsSort { NAME_ASCENDING, NAME_DESCENDING, MOST_PURCHASES, FEWEST_PURCHASES }

/** Orders the items as this sort says; those bought the same number of times go by name. */
fun PurchaseRecordsSort.comparator(): Comparator<ItemPurchasesSummary> {
    val byName = compareBy(String.CASE_INSENSITIVE_ORDER, ItemPurchasesSummary::name)
    return when (this) {
        PurchaseRecordsSort.NAME_ASCENDING -> byName
        PurchaseRecordsSort.NAME_DESCENDING -> byName.reversed()
        PurchaseRecordsSort.MOST_PURCHASES -> compareByDescending(ItemPurchasesSummary::purchaseCount).then(byName)
        PurchaseRecordsSort.FEWEST_PURCHASES -> compareBy(ItemPurchasesSummary::purchaseCount).then(byName)
    }
}

/** What the purchase records screen shows. */
data class PurchaseRecordsUiState(
    /** False until the data is first read, so the empty message doesn't flash. */
    val isLoaded: Boolean = false,
    /** Every item with some purchase record, in the [sort] order. */
    val items: List<ItemPurchasesSummary> = emptyList(),
    val sort: PurchaseRecordsSort = PurchaseRecordsSort.NAME_ASCENDING
)

/**
 * State of the purchase records screen: every item that has been bought, by name or by how many
 * times it was bought. The order is kept only while the screen is open.
 */
class PurchaseRecordsViewModel(
    getItems: GetItemsUseCase,
    getAllPurchases: GetAllPurchasesUseCase
) : ViewModel() {

    private val sort = MutableStateFlow(PurchaseRecordsSort.NAME_ASCENDING)

    val uiState: StateFlow<PurchaseRecordsUiState> = combine(
        getItems(),
        getAllPurchases(),
        sort
    ) { items, purchases, sort ->
        val purchasesByItem = purchases.groupBy { it.itemId }
        PurchaseRecordsUiState(
            isLoaded = true,
            sort = sort,
            items = items
                .mapNotNull { item ->
                    val itemPurchases = purchasesByItem[item.id] ?: return@mapNotNull null
                    ItemPurchasesSummary(
                        itemId = item.id,
                        name = item.name,
                        purchaseCount = itemPurchases.size,
                        lastPurchasedAt = itemPurchases.maxOf { it.purchasedAt }
                    )
                }
                .sortedWith(sort.comparator())
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PurchaseRecordsUiState())

    fun onSortChange(sort: PurchaseRecordsSort) {
        this.sort.value = sort
    }
}
