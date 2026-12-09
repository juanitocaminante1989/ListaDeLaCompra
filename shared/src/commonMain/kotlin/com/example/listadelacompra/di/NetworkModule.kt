package com.example.listadelacompra.di

import com.example.listadelacompra.data.remote.EasyCompraApi
import com.example.listadelacompra.data.remote.OpenFoodFactsApi
import com.example.listadelacompra.data.remote.OpenPricesApi
import com.example.listadelacompra.data.remote.debugLogging
import com.example.listadelacompra.data.remote.openFoodFactsDefaults
import io.ktor.client.HttpClient
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * The HTTP client, with the engine of each platform (OkHttp on Android, Darwin on iOS), shared by
 * Open Food Facts, Open Prices (which is part of it) and EasyCompra. Debug builds log every call and its answer.
 */
val networkModule = module {
    single {
        HttpClient {
            openFoodFactsDefaults()
            if (get<BuildMode>().isDebug) debugLogging()
        }
    }
    singleOf(::OpenFoodFactsApi)
    singleOf(::OpenPricesApi)
    singleOf(::EasyCompraApi)
}
