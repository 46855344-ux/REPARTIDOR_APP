package com.example.crocanti_chiken_s5.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun RutaMapa(
    origenLat: Double,
    origenLng: Double,
    destinoLat: Double?,
    destinoLng: Double?,
    origenTitulo: String = "Tienda Crocanti",
    destinoTitulo: String = "Entrega",
    origenSnippet: String = "",
    destinoSnippet: String = "",
    mostrarMiUbicacion: Boolean = false,
    altura: Dp = 220.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (!apiKeyDisponible(context)) {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "Mapa listo para tu clave de Google Maps",
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    "Agrega tu API key en AndroidManifest.xml o en local.properties y vuelve a compilar. Mientras tanto, puedes usar el botón de ruta externa.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val ubicacionPermitida = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    val origen = LatLng(origenLat, origenLng)
    val destino = if (destinoLat != null && destinoLng != null) {
        LatLng(destinoLat, destinoLng)
    } else {
        null
    }
    val centro = if (destino != null) {
        LatLng(
            (origen.latitude + destino.latitude) / 2.0,
            (origen.longitude + destino.longitude) / 2.0
        )
    } else {
        origen
    }
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(centro, if (destino != null) 12f else 14f)
    }
    val origenState = remember(origen) { MarkerState(position = origen) }
    val destinoState = remember(destino) {
        destino?.let { MarkerState(position = it) }
    }

    LaunchedEffect(origen, destino) {
        if (destino != null) {
            val bounds = LatLngBounds.builder()
                .include(origen)
                .include(destino)
                .build()
            runCatching {
                camera.animate(
                    CameraUpdateFactory.newLatLngBounds(bounds, 120),
                    600
                )
            }
            runCatching { destinoState?.showInfoWindow() }
        } else {
            runCatching {
                camera.animate(
                    CameraUpdateFactory.newLatLngZoom(origen, 14f),
                    500
                )
            }
        }
    }

    GoogleMap(
        modifier = modifier
            .fillMaxWidth()
            .height(altura),
        cameraPositionState = camera,
        properties = MapProperties(
            isMyLocationEnabled = mostrarMiUbicacion && ubicacionPermitida
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = true,
            compassEnabled = true,
            myLocationButtonEnabled = mostrarMiUbicacion && ubicacionPermitida,
            mapToolbarEnabled = true
        )
    ) {
        Marker(
            state = origenState,
            title = origenTitulo,
            snippet = origenSnippet,
            icon = BitmapDescriptorFactory.defaultMarker(
                BitmapDescriptorFactory.HUE_ORANGE
            )
        )
        if (destino != null && destinoState != null) {
            Marker(
                state = destinoState,
                title = destinoTitulo,
                snippet = destinoSnippet,
                icon = BitmapDescriptorFactory.defaultMarker(
                    BitmapDescriptorFactory.HUE_RED
                )
            )
            Polyline(
                points = listOf(origen, destino),
                color = Color(0xFFE65100),
                width = 10f
            )
        }
    }
}

/**
 * Lee la clave desde el meta-data del manifiesto. Funciona tanto si se
 * escribe directamente en AndroidManifest.xml como si Gradle reemplaza
 * ${MAPS_API_KEY} desde local.properties.
 */
private fun apiKeyDisponible(context: Context): Boolean {
    return try {
        val info = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        val key = info.metaData
            ?.getString("com.google.android.geo.API_KEY")
            .orEmpty()
        key.isNotBlank() && !key.contains("\${")
    } catch (_: Exception) {
        false
    }
}
