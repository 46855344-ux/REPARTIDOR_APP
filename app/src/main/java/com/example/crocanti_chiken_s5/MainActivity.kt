package com.example.crocanti_chiken_s5

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.example.crocanti_chiken_s5.ui.navigation.AppNavigation
import com.example.crocanti_chiken_s5.ui.theme.CrocantiTheme
import com.example.crocanti_chiken_s5.util.NotificationHelper
import com.example.crocanti_chiken_s5.util.PedidoNotificador
import com.example.crocanti_chiken_s5.util.UbicacionProvider
import com.example.crocanti_chiken_s5.viewmodel.AuthViewModel
import com.example.crocanti_chiken_s5.viewmodel.PedidoViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var syncJob: Job? = null

    private val appContainer by lazy {
        (application as CrocantiApplication).container
    }

    private val ubicacionProvider by lazy { UbicacionProvider(this) }

    private val authViewModel by lazy {
        AuthViewModel(appContainer.authRepository)
    }

    private val pedidoViewModel by lazy {
        PedidoViewModel(appContainer.pedidoRepository, appContainer.sessionManager)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NotificationHelper.crearCanal(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1002)
        }

        // Variante LAN: Android 17 exige permiso de red local para conectarse
        // a la IP de la PC. En el build loopback (127.0.0.1) no se solicita.
        if (Build.VERSION.SDK_INT >= 37 && BuildConfig.RED_LOCAL &&
            ContextCompat.checkSelfPermission(
                this,
                "android.permission.ACCESS_LOCAL_NETWORK"
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf("android.permission.ACCESS_LOCAL_NETWORK"),
                1003
            )
        }

        val notificador = PedidoNotificador(this)
        lifecycleScope.launch {
            appContainer.pedidoRepository.observarPedidos().collect { pedidos ->
                notificador.observar(pedidos)
            }
        }

        setContent {
            CrocantiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    AppNavigation(
                        navController = navController,
                        authViewModel = authViewModel,
                        pedidoViewModel = pedidoViewModel,
                        sessionManager = appContainer.sessionManager,
                        ubicacionProvider = ubicacionProvider
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (appContainer.sessionManager.haySesion()) {
            pedidoViewModel.cargarPerfil()
            pedidoViewModel.refrescarSilencioso()
        }
        iniciarSincronizacionAutomatica()
    }

    override fun onPause() {
        super.onPause()
        syncJob?.cancel()
        syncJob = null
    }

    // Sincronización en primer plano: sube la cola offline, descarga las
    // asignaciones y reporta la ubicación mientras el turno está activo.
    private fun iniciarSincronizacionAutomatica() {
        syncJob?.cancel()
        syncJob = lifecycleScope.launch {
            while (isActive) {
                val correo = appContainer.sessionManager.obtenerCorreo()
                if (correo != null) {
                    pedidoViewModel.refrescarSilencioso()

                    if (pedidoViewModel.uiState.turnoActivo) {
                        ubicacionProvider.ultimaUbicacion()?.let { (lat, lng) ->
                            appContainer.pedidoRepository.enviarUbicacion(correo, lat, lng)
                        }
                    }
                }
                delay(INTERVALO_SINCRONIZACION_MS)
            }
        }
    }

    private companion object {
        const val INTERVALO_SINCRONIZACION_MS = 5_000L
    }
}
