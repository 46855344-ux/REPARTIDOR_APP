package com.example.crocanti_chiken_s5.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crocanti_chiken_s5.util.ReglasRepartidor
import java.util.Locale

/** Etiqueta de estado del pedido con el mismo criterio de color en toda la app. */
@Composable
fun EstadoChip(estado: String, modifier: Modifier = Modifier) {
    val normalizado = estado.uppercase(Locale.getDefault())
    val colorFondo = when {
        normalizado.startsWith("ENTREGADO") -> MaterialTheme.colorScheme.primaryContainer
        normalizado == "CANCELADO" || normalizado == "NO_ENTREGADO" ->
            MaterialTheme.colorScheme.errorContainer
        normalizado == "EN_CAMINO" || normalizado == "LISTO" ->
            MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val colorTexto = when {
        normalizado.startsWith("ENTREGADO") -> MaterialTheme.colorScheme.onPrimaryContainer
        normalizado == "CANCELADO" || normalizado == "NO_ENTREGADO" ->
            MaterialTheme.colorScheme.onErrorContainer
        normalizado == "EN_CAMINO" || normalizado == "LISTO" ->
            MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = colorFondo
    ) {
        Text(
            text = etiquetaEstado(estado),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colorTexto
        )
    }
}

fun etiquetaEstado(estado: String): String = ReglasRepartidor.etiquetaEstado(estado)
