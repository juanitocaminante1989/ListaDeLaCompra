package com.example.listadelacompra.presentation.purchases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.usecase.item.GetAllPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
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

/** What the purchase records screen shows. */
data class PurchaseRecordsUiState(
    /** False until the data is first read, so the empty message doesn't flash. */
    val isLoaded: Boolean = false,
    /** Every item with some purchase record, sorted by name. */
    val items: List<ItemPurchasesSummary> = emptyList()
)

/** State of the purchase records screen: every item that has been bought, by name. */
class PurchaseRecordsViewModel(
    getItems: GetItemsUseCase,
    getAllPurchases: GetAllPurchasesUseCase
) : ViewModel() {

    val uiState: StateFlow<PurchaseRecordsUiState> = combine(
        getItems(),
        getAllPurchases()
    ) { items, purchases ->
        val purchasesByItem = purchases.groupBy { it.itemId }
        PurchaseRecordsUiState(
            isLoaded = true,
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
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PurchaseRecordsUiState())
}
