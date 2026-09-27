package com.example.listadelacompra

import android.app.Application
import com.example.listadelacompra.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class ListaDelaCompraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidLogger()
            androidContext(this@ListaDelaCompraApp)
        }
    }
}
