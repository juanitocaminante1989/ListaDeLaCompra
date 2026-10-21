package com.example.listadelacompra.domain.usecase.share

import com.example.listadelacompra.domain.model.SharedItem
import com.example.listadelacompra.domain.model.SharedList
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.repository.CategoryRepository
import com.example.listadelacompra.domain.repository.SharedContentRepository

/** The link to share the list [listName] with [items] in the app's own format, in the order given. */
class ShareListUseCase(
    private val categoryRepository: CategoryRepository,
    private val sharedContentRepository: SharedContentRepository
) {
    suspend operator fun invoke(listName: String, items: List<ShoppingItem>): String {
        val categories = categoryRepository.namesById()
        val content = SharedList(
            name = listName,
            items = items.map { SharedItem(it.name, it.quantity, it.unit, it.categoryId?.let(categories::get)) }
        )
        return sharedContentRepository.encodeLink(content)
    }
}
