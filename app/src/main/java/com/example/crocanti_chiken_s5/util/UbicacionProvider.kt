package com.example.crocanti_chiken_s5.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * Obtiene la última ubicación conocida sin agregar Google Play Services.
 * Mientras el turno está activo también escucha actualizaciones para que el
 * cliente vea al repartidor moverse en el mapa.
 */
class UbicacionProvider(private val context: Context) {

    private var ultima: Location? = null
    private var escuchando = false

    private val listener = LocationListener { location ->
        ultima = location
    }

    private fun iniciarEscucha(manager: LocationManager) {
        if (escuchando) return
        var iniciada = false
        listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).forEach { proveedor ->
            try {
                manager.requestLocationUpdates(
                    proveedor,
                    5_000L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
                iniciada = true
            } catch (_: SecurityException) {
                // Permiso revocado en tiempo de ejecución.
            } catch (_: Exception) {
                // Proveedor no disponible en este dispositivo.
            }
        }
        escuchando = iniciada
    }

    fun ultimaUbicacion(): Pair<Double, Double>? {
        val permisoFino = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val permisoGrueso = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!permisoFino && !permisoGrueso) return null

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        iniciarEscucha(manager)

        val proveedores = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var mejor: Location? = null
        for (proveedor in proveedores) {
            try {
                val location = manager.getLastKnownLocation(proveedor)
                if (location != null && (mejor == null || location.time > mejor!!.time)) {
                    mejor = location
                }
            } catch (_: SecurityException) {
                // Permiso revocado en tiempo de ejecución.
            } catch (_: Exception) {
                // Proveedor no disponible.
            }
        }

        val recibida = ultima
        if (recibida != null && (mejor == null || recibida.time > mejor!!.time)) {
            mejor = recibida
        }

        return mejor?.let { Pair(it.latitude, it.longitude) }
    }
}
