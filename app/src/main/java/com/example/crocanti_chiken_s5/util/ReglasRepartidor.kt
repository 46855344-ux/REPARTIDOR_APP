package com.example.crocanti_chiken_s5.util

import java.util.Locale

/** Resultado de subir una operación al backend. */
enum class ResultadoEnvio {
    OK,
    REINTENTAR,
    DESCARTAR
}

/**
 * Reglas del repartidor: etiquetas de estado y clasificación de las
 * respuestas del backend para la cola offline. Sin dependencias de
 * Android para poder probarlas con JUnit.
 */
object ReglasRepartidor {

    fun normalizar(estado: String): String =
        estado.trim().uppercase(Locale.getDefault())

    fun etiquetaEstado(estado: String): String {
        return when (normalizar(estado)) {
            "PENDIENTE" -> "Pendiente"
            "RECIBIDO" -> "Recibido"
            "EN_COCINA" -> "En cocina"
            "LISTO" -> "Listo para salir"
            "EN_CAMINO" -> "En camino"
            "ENTREGADO" -> "Entregado"
            "ENTREGADO_PAGADO" -> "Entregado y pagado"
            "NO_ENTREGADO" -> "No entregado"
            "CANCELADO" -> "Cancelado"
            else -> estado.ifBlank { "Sin estado" }
        }
    }

    fun esFinal(estado: String): Boolean {
        val normalizado = normalizar(estado)
        return normalizado.startsWith("ENTREGADO") ||
            normalizado == "CANCELADO" ||
            normalizado == "NO_ENTREGADO"
    }

    /**
     * Clasificación para la cola offline:
     * - petición exitosa: se marca como sincronizada.
     * - 4xx: error de negocio, reintentar no sirve.
     * - red o 5xx: se conserva pendiente para el próximo intento.
     */
    fun clasificarRespuesta(exito: Boolean, codigo: Int): ResultadoEnvio {
        return when {
            exito -> ResultadoEnvio.OK
            codigo in 400..499 -> ResultadoEnvio.DESCARTAR
            else -> ResultadoEnvio.REINTENTAR
        }
    }
}
