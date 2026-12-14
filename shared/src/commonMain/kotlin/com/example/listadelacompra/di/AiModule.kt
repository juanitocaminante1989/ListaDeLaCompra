package com.example.listadelacompra.di

import com.example.listadelacompra.data.ai.DownloadedRecipeModelStore
import com.example.listadelacompra.data.ai.LlamaRecipeInterpreter
import com.example.listadelacompra.domain.recipe.RecipeInterpreter
import com.example.listadelacompra.domain.recipe.RecipeModelStore
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

/** The client that downloads the recipe model, kept apart from the API one. */
private val modelDownloadClient = named("modelDownload")

/**
 * The on-device recipe assistant: the model file, downloaded on demand into the platform's
 * [com.example.listadelacompra.data.ai.ModelDirectory] if the phone has the memory for it
 * ([com.example.listadelacompra.data.ai.DeviceMemory]), and the interpreter that runs it. The
 * download has its own HTTP client: no time limit for the whole call (it is over a gigabyte) and
 * no Debug logging, which would keep the whole file in memory.
 */
val aiModule = module {
    single(modelDownloadClient) {
        HttpClient {
            expectSuccess = true
            install(HttpTimeout) {
                connectTimeoutMillis = 30_000
                socketTimeoutMillis = 60_000
            }
        }
    }
    single { DownloadedRecipeModelStore(client = get(modelDownloadClient), directory = get(), deviceMemory = get()) } bind RecipeModelStore::class
    single<RecipeInterpreter> { LlamaRecipeInterpreter(store = get()) }
}
