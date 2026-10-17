package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.repository.ItemRepository
import kotlinx.coroutines.flow.Flow

/** Every item with the lists and supermarkets it is in. */
class GetItemsUseCase(
    private val repository: ItemRepository
) {
    operator fun invoke(): Flow<List<Item>> = repository.getItems()
}
