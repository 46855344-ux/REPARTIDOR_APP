package com.example.crocanti_chiken_s5.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter

/**
 * QR real de cobro generado con ZXing. Codifica exactamente el payload
 * `BANCO-ANDINO|referencia|monto|numero_orden` para que la app CLIENTE
 * pueda leerlo con su cámara o desde una captura de la galería.
 */
@Composable
fun QrReal(
    payload: String,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(payload) { generarQrBitmap(payload) }

    if (bitmap == null) {
        Box(
            modifier = modifier
                .size(240.dp)
                .background(
                    MaterialTheme.colorScheme.errorContainer,
                    RoundedCornerShape(12.dp)
                )
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "No se pudo generar el QR. Revisa el monto y la referencia del pago.",
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "QR real de cobro Banco Andino",
        modifier = modifier
            .size(240.dp)
            .background(Color.White, RoundedCornerShape(12.dp))
            .border(2.dp, Color(0xFF1B5E20), RoundedCornerShape(12.dp))
            .padding(12.dp)
    )
}

private fun generarQrBitmap(payload: String): Bitmap? {
    if (payload.isBlank()) return null
    return try {
        val tamano = 720
        val matriz = MultiFormatWriter().encode(
            payload,
            BarcodeFormat.QR_CODE,
            tamano,
            tamano,
            mapOf(
                EncodeHintType.MARGIN to 4,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
        )
        val ancho = matriz.width
        val alto = matriz.height
        val pixeles = IntArray(ancho * alto)
        for (y in 0 until alto) {
            for (x in 0 until ancho) {
                pixeles[y * ancho + x] = if (matriz.get(x, y)) {
                    android.graphics.Color.BLACK
                } else {
                    android.graphics.Color.WHITE
                }
            }
        }
        Bitmap.createBitmap(pixeles, ancho, alto, Bitmap.Config.ARGB_8888)
    } catch (_: Exception) {
        null
    }
}
