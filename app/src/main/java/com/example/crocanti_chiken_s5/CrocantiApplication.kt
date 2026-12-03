package com.example.crocanti_chiken_s5

import android.app.Application
import com.example.crocanti_chiken_s5.data.remote.RetrofitRepartidor
import com.example.crocanti_chiken_s5.data.remote.TokenStore
import com.example.crocanti_chiken_s5.di.AppContainer

class CrocantiApplication : Application() {

    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        TokenStore.actualizar(container.sessionManager.obtenerToken())
    }
}
