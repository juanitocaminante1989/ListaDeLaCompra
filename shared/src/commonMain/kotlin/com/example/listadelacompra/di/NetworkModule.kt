package com.example.listadelacompra.di

import com.example.listadelacompra.data.remote.OpenFoodFactsApi
import com.example.listadelacompra.data.remote.openFoodFactsDefaults
import io.ktor.client.HttpClient
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** The HTTP client, with the engine of each platform (OkHttp on Android, Darwin on iOS). */
val networkModule = module {
    single { HttpClient { openFoodFactsDefaults() } }
    singleOf(::OpenFoodFactsApi)
}
