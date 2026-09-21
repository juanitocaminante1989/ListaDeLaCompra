package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.repository.ShoppingListRepository
import com.example.listadelacompra.domain.usecase.list.CreateShoppingListUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private class FakeShoppingListRepository : ShoppingListRepository {
    var lastCreatedName: String? = null

    override fun getShoppingLists(): Flow<List<ShoppingList>> = flowOf(emptyList())

    override suspend fun createShoppingList(name: String): Long {
        lastCreatedName = name
        return 42L
    }

    override suspend fun renameShoppingList(id: Long, name: String) = Unit
    override suspend fun deleteShoppingList(id: Long) = Unit
}

class CreateShoppingListUseCaseTest {

    @Test
    fun `invoke trims the name before creating the list`() = runTest {
        val repository = FakeShoppingListRepository()
        val useCase = CreateShoppingListUseCase(repository)

        val id = useCase("  Supermercado  ")

        assertEquals("Supermercado", repository.lastCreatedName)
        assertEquals(42L, id)
    }
}
