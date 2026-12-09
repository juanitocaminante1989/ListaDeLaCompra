package com.example.listadelacompra.domain.usecase.store

import com.example.listadelacompra.domain.repository.ItemRepository

/**
 * Unlinks the item [itemId] in the supermarket [supermarketId] from its EasyCompra product. Its
 * price and nutrition values there stay as they were, but are no longer refreshed.
 */
class UnlinkStoreProductUseCase(
    private val items: ItemRepository
) {
    suspend operator fun invoke(itemId: Long, supermarketId: Long) =
        items.setStoreLink(itemId, supermarketId, null)
}
