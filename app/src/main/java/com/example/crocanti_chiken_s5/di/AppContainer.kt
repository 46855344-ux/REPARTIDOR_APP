package com.example.crocanti_chiken_s5.di

import android.content.Context
import com.example.crocanti_chiken_s5.data.local.AppDatabase
import com.example.crocanti_chiken_s5.data.remote.RetrofitRepartidor
import com.example.crocanti_chiken_s5.data.repository.AuthRepository
import com.example.crocanti_chiken_s5.data.repository.PedidoRepository
import com.example.crocanti_chiken_s5.data.session.SessionManager

class AppContainer(private val context: Context) {

    val database: AppDatabase by lazy { AppDatabase.getDB(context) }

    val sessionManager: SessionManager by lazy { SessionManager(context) }

    val authRepository: AuthRepository by lazy {
        AuthRepository(RetrofitRepartidor.apiService, sessionManager)
    }

    val pedidoRepository: PedidoRepository by lazy {
        PedidoRepository(database, RetrofitRepartidor.apiService)
    }
}
