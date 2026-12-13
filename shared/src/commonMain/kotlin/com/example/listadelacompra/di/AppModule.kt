package com.example.listadelacompra.di

import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Platform bindings: database builder, settings DataStore, [com.example.listadelacompra.data.local.AppLocaleStore]
 * and [com.example.listadelacompra.domain.reminder.ReminderScheduler].
 */
expect val platformModule: Module

/** The time everything is stamped with, so it can be replaced in tests. */
val clockModule = module {
    single<Clock> { Clock.System }
}

val appModules = listOf(
    platformModule,
    clockModule,
    databaseModule,
    networkModule,
    aiModule,
    repositoryModule,
    useCaseModule,
    viewModelModule
)

/**
 * Starts Koin with every module of the app. [config] lets each platform add its own setup
 * (Android context and logger).
 */
fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(appModules)
    }
}
