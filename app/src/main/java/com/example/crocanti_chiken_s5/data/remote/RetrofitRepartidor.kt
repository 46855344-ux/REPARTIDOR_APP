package com.example.crocanti_chiken_s5.data.remote

import com.example.crocanti_chiken_s5.BuildConfig
import com.example.crocanti_chiken_s5.data.remote.api.ApiService
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitRepartidor {
    // Android 17 (targetSdk 37) bloquea las IP de red local (10.0.2.2, 192.168.x.x)
    // si la app no tiene el permiso ACCESS_LOCAL_NETWORK.
    // Emulador o celular por USB: ejecuta `adb reverse tcp:3000 tcp:3000`
    // y usa 127.0.0.1 (loopback no está bloqueado por esa restricción).
    // La URL se define en build.gradle.kts y se puede cambiar con -PbaseUrl.
    //private val BASE_URL = BuildConfig.BASE_URL
    private val BASE_URL = "https://crocanti-ml-eta-pbi-api-backend.onrender.com/"

    // Adjunta el JWT de la sesión a todas las peticiones.
    private val clienteHttp: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val constructor = chain.request().newBuilder()
            TokenStore.token?.let { token ->
                constructor.header("Authorization", "Bearer $token")
            }
            chain.proceed(constructor.build())
        }
        .build()

    val apiService: ApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(clienteHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)
}
