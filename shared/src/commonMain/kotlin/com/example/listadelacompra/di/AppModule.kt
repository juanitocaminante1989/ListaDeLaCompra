package com.example.listadelacompra.di

import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

/**
 * Platform bindings: database builder, settings DataStore, [com.example.listadelacompra.data.local.AppLocaleStore]
 * and [com.example.listadelacompra.domain.reminder.ReminderScheduler].
 */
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
