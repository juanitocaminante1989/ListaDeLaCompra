package com.example.listadelacompra.di

import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

/** Platform bindings: database builder, settings DataStore and [com.example.listadelacompra.data.local.AppLocaleStore]. */
expect val platformModule: Module

val appModules = listOf(
    platformModule,
    databaseModule,
    repositoryModule,
    useCaseModule,
    viewModelModule
)

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(appModules)
    }
}
