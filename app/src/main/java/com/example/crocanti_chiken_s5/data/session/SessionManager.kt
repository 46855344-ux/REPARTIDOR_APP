package com.example.crocanti_chiken_s5.data.session

import android.content.Context
import com.example.crocanti_chiken_s5.data.remote.TokenStore

class SessionManager(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences("crocanti_sesion_repartidor", Context.MODE_PRIVATE)

    fun guardarSesion(
        correo: String,
        nombre: String,
        telefono: String = "",
        token: String? = null
    ) {
        preferences.edit()
            .putString(KEY_CORREO, correo)
            .putString(KEY_NOMBRE, nombre)
            .putString(KEY_TELEFONO, telefono)
            .putString(KEY_TOKEN, token.orEmpty())
            .apply()
        TokenStore.actualizar(token)
    }

    fun obtenerCorreo(): String? = preferences.getString(KEY_CORREO, null)

    fun obtenerNombre(): String = preferences.getString(KEY_NOMBRE, "") ?: ""

    fun obtenerTelefono(): String = preferences.getString(KEY_TELEFONO, "") ?: ""

    fun obtenerToken(): String? =
        preferences.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun haySesion(): Boolean = !obtenerCorreo().isNullOrBlank()

    fun cerrarSesion() {
        preferences.edit().clear().apply()
        TokenStore.limpiar()
    }

    companion object {
        private const val KEY_CORREO = "usuario_correo"
        private const val KEY_NOMBRE = "usuario_nombre"
        private const val KEY_TELEFONO = "usuario_telefono"
        private const val KEY_TOKEN = "usuario_token"
    }
}
