package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.repository.SupermarketRepository
import com.example.listadelacompra.domain.usecase.supermarket.CreateSupermarketUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private class FakeSupermarketRepository : SupermarketRepository {
    var lastCreated: Pair<String, Set<Long>>? = null

    override fun getSupermarkets(): Flow<List<Supermarket>> = flowOf(emptyList())

    override suspend fun createSupermarket(name: String, itemIds: Set<Long>): Long {
        lastCreated = name to itemIds
        return 7L
    }

    override suspend fun updateSupermarket(id: Long, name: String, itemIds: Set<Long>) = Unit
    override suspend fun deleteSupermarket(id: Long) = Unit
}

class CreateSupermarketUseCaseTest {

    @Test
    fun `invoke trims the name and keeps the chosen items`() = runTest {
        val repository = FakeSupermarketRepository()
        val useCase = CreateSupermarketUseCase(repository)

        val id = useCase("  Mercado  ", setOf(1L, 3L))

        assertEquals("Mercado" to setOf(1L, 3L), repository.lastCreated)
        assertEquals(7L, id)
    }
}
