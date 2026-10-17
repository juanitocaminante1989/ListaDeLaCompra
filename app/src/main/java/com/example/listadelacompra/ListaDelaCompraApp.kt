package com.example.listadelacompra

import android.app.Application
import com.example.listadelacompra.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

/** Android `Application`: starts Koin with the application context before any screen is created. */
class ListaDelaCompraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidLogger()
            androidContext(this@ListaDelaCompraApp)
        }
    }
}
