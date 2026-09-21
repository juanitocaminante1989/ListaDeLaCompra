package com.example.listadelacompra

import android.app.Application
import com.example.listadelacompra.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class ListaDelaCompraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@ListaDelaCompraApp)
            modules(appModules)
        }
    }
}
