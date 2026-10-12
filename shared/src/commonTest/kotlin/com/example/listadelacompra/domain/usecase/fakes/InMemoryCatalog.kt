package com.example.listadelacompra.domain.usecase.fakes

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ThemePalette
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository
import com.example.listadelacompra.domain.repository.CategoryRepository
import com.example.listadelacompra.domain.repository.ShoppingListRepository
import com.example.listadelacompra.domain.repository.SupermarketRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class InMemoryShoppingLists : ShoppingListRepository {
    val lists = MutableStateFlow<List<ShoppingList>>(emptyList())

    override fun getShoppingLists(): Flow<List<ShoppingList>> = lists

    override suspend fun createShoppingList(name: String): Long {
        val id = (lists.value.maxOfOrNull { it.id } ?: 0L) + 1
        lists.update { it + ShoppingList(id = id, name = name, createdAt = 0) }
        return id
    }

    override suspend fun renameShoppingList(id: Long, name: String) =
        lists.update { all -> all.map { if (it.id == id) it.copy(name = name) else it } }

    override suspend fun deleteShoppingList(id: Long) = lists.update { all -> all.filterNot { it.id == id } }
}

class InMemoryCategories : CategoryRepository {
    val categories = MutableStateFlow<List<Category>>(emptyList())

    override fun getCategories(): Flow<List<Category>> = categories

    override suspend fun createCategory(name: String): Long {
        val id = (categories.value.maxOfOrNull { it.id } ?: 0L) + 1
        categories.update { it + Category(id = id, name = name) }
        return id
    }

    override suspend fun renameCategory(id: Long, name: String) =
        categories.update { all -> all.map { if (it.id == id) it.copy(name = name) else it } }

    override suspend fun deleteCategory(id: Long) = categories.update { all -> all.filterNot { it.id == id } }
}

class InMemorySupermarkets : SupermarketRepository {
    val supermarkets = MutableStateFlow<List<Supermarket>>(emptyList())

    override fun getSupermarkets(): Flow<List<Supermarket>> = supermarkets

    override suspend fun createSupermarket(name: String, itemIds: Set<Long>): Long {
        val id = (supermarkets.value.maxOfOrNull { it.id } ?: 0L) + 1
        supermarkets.update { it + Supermarket(id = id, name = name, itemIds = itemIds) }
        return id
    }

    override suspend fun updateSupermarket(id: Long, name: String, itemIds: Set<Long>) =
        supermarkets.update { all -> all.map { if (it.id == id) it.copy(name = name, itemIds = itemIds) else it } }

    override suspend fun deleteSupermarket(id: Long) = supermarkets.update { all -> all.filterNot { it.id == id } }
}

class InMemoryAppearance : AppearanceSettingsRepository {
    val themeMode = MutableStateFlow(ThemeMode.LIGHT)
    val themePalette = MutableStateFlow(ThemePalette.DEFAULT)
    val viewMode = MutableStateFlow(ViewMode.FLAT)
    val language = MutableStateFlow(AppLanguage.SPANISH)

    override fun getThemeMode(): Flow<ThemeMode> = themeMode
    override suspend fun setThemeMode(themeMode: ThemeMode) {
        this.themeMode.value = themeMode
    }

    override fun getThemePalette(): Flow<ThemePalette> = themePalette
    override suspend fun setThemePalette(palette: ThemePalette) {
        themePalette.value = palette
    }

    override fun getItemsViewMode(): Flow<ViewMode> = viewMode
    override suspend fun setItemsViewMode(viewMode: ViewMode) {
        this.viewMode.value = viewMode
    }

    override fun getLanguage(): StateFlow<AppLanguage> = language
    override fun setLanguage(language: AppLanguage) {
        this.language.value = language
    }
}
