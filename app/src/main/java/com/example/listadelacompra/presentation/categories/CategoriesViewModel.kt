package com.example.listadelacompra.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.usecase.category.CreateCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.DeleteCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.category.RenameCategoryUseCase
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A category together with how many items (across all lists) use it. */
data class CategoryEntry(
    val category: Category,
    val itemCount: Int
)

class CategoriesViewModel(
    getCategories: GetCategoriesUseCase,
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    private val createCategory: CreateCategoryUseCase,
    private val renameCategory: RenameCategoryUseCase,
    private val deleteCategory: DeleteCategoryUseCase
) : ViewModel() {

    val categories: StateFlow<List<CategoryEntry>> = combine(
        getCategories(),
        getAllShoppingItems()
    ) { categories, items ->
        val counts = items.groupingBy { it.categoryId }.eachCount()
        categories.map { CategoryEntry(it, counts[it.id] ?: 0) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun create(name: String) {
        viewModelScope.launch { createCategory(name) }
    }

    fun rename(id: Long, name: String) {
        viewModelScope.launch { renameCategory(id, name) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { deleteCategory(id) }
    }
}
