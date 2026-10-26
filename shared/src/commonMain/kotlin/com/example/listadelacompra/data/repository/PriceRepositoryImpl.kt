package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.data.mapper.toPriceProduct
import com.example.listadelacompra.data.remote.OpenPricesApi
import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.model.StorePrice
import com.example.listadelacompra.domain.repository.PriceRepository

/** Open Prices prices over [OpenPricesApi]; nothing is kept here, the chosen price is kept by items. */
class PriceRepositoryImpl(
    private val api: OpenPricesApi
) : PriceRepository {

    override suspend fun getPrices(code: String): List<StorePrice> =
        api.prices(code).items.mapNotNull { it.toDomain() }

    override suspend fun searchProducts(query: String): List<PriceProduct> =
        api.products(query).items.mapNotNull { it.toPriceProduct() }.distinctBy { it.code }
}
