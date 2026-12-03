package com.example.crocanti_chiken_s5.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Convierte la foto elegida desde la galería a Base64 para enviarla al
 * backend. Se reduce el tamaño para no superar el límite de 6 MB de la API
 * ni consumir datos móviles innecesarios.
 */
object ImagenUtil {

    private const val LADO_MAXIMO = 1024
    private const val CALIDAD_JPEG = 75

    suspend fun uriABase64(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val original = context.contentResolver.openInputStream(uri)?.use { entrada ->
                    BitmapFactory.decodeStream(entrada)
                } ?: return@withContext null

                val mayor = max(original.width, original.height)
                val escala = if (mayor > LADO_MAXIMO) {
                    LADO_MAXIMO.toFloat() / mayor.toFloat()
                } else {
                    1f
                }

                val reducido = if (escala < 1f) {
                    Bitmap.createScaledBitmap(
                        original,
                        max(1, (original.width * escala).toInt()),
                        max(1, (original.height * escala).toInt()),
                        true
                    )
                } else {
                    original
                }

                val salida = ByteArrayOutputStream()
                reducido.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida)
                val bytes = salida.toByteArray()

                if (reducido !== original) reducido.recycle()
                original.recycle()

                if (bytes.isEmpty()) null
                else Base64.encodeToString(bytes, Base64.NO_WRAP)
            } catch (_: Exception) {
                null
            }
        }

    fun base64ABitmap(base64: String): Bitmap? {
        return try {
            val limpio = if (base64.contains(',')) base64.substringAfter(',') else base64
            val bytes = Base64.decode(limpio, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun pesoAproximadoKb(base64: String): Int {
        val largo = if (base64.contains(',')) base64.substringAfter(',').length else base64.length
        return ((largo * 3 / 4) / 1024).coerceAtLeast(1)
    }

    fun escalaMinima(valor: Int): Int = min(valor, LADO_MAXIMO)
}
