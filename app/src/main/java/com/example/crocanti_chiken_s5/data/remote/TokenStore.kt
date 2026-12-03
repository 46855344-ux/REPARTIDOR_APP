package com.example.crocanti_chiken_s5.data.remote

/**
 * Token JWT de la sesión del repartidor.
 * Se restaura desde SharedPreferences al iniciar la aplicación.
 */
object TokenStore {

    @Volatile
    var token: String? = null
        private set

    fun actualizar(valor: String?) {
        token = valor?.takeIf { it.isNotBlank() }
    }

    fun limpiar() {
        token = null
    }

    fun hayToken(): Boolean = !token.isNullOrBlank()
}
