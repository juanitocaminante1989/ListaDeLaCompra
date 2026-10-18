package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.data.remote.OpenFoodFactsApi
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.repository.NutritionRepository

/** Open Food Facts products over [OpenFoodFactsApi]; nothing is kept here, linking is done by items. */
class NutritionRepositoryImpl(
    private val api: OpenFoodFactsApi
) : NutritionRepository {

    override suspend fun searchProducts(query: String): List<NutritionProduct> =
        api.search(query).hits.mapNotNull { it.toDomain() }.distinctBy { it.code }

    override suspend fun getProduct(code: String): NutritionProduct? =
        api.product(code)?.toDomain()
}
