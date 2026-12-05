package com.example.crocanti_chiken_s5.data.repository

import androidx.room.withTransaction
import com.example.crocanti_chiken_s5.data.local.AppDatabase
import com.example.crocanti_chiken_s5.data.local.entities.OperacionPendiente
import com.example.crocanti_chiken_s5.data.local.entities.PedidoAsignado
import com.example.crocanti_chiken_s5.data.remote.api.ApiService
import com.example.crocanti_chiken_s5.data.remote.dto.CambiarEstadoRequest
import com.example.crocanti_chiken_s5.data.remote.dto.ConfirmarPagoResponse
import com.example.crocanti_chiken_s5.data.remote.dto.EntregaRequest
import com.example.crocanti_chiken_s5.data.remote.dto.EtaDto
import com.example.crocanti_chiken_s5.data.remote.dto.PagoQrRequest
import com.example.crocanti_chiken_s5.data.remote.dto.PagoQrResponse
import com.example.crocanti_chiken_s5.data.remote.dto.PedidoRemotoDto
import com.example.crocanti_chiken_s5.data.remote.dto.PerfilRepartidorDto
import com.example.crocanti_chiken_s5.data.remote.dto.TurnoRequest
import com.example.crocanti_chiken_s5.data.remote.dto.UbicacionRequest
import com.example.crocanti_chiken_s5.util.ReglasRepartidor
import com.example.crocanti_chiken_s5.util.ResultadoEnvio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.Response
import java.util.UUID

class PedidoRepository(
    private val database: AppDatabase,
    private val apiService: ApiService
) {
    private val pedidoDao = database.pedidoDao()
    private val operacionDao = database.operacionDao()

    fun observarPedidos(): Flow<List<PedidoAsignado>> = pedidoDao.observarTodos()

    fun observarPendientes(): Flow<Int> = operacionDao.observarPendientes()

    suspend fun obtenerPedido(id: Int): PedidoAsignado? = pedidoDao.obtenerPorId(id)

    suspend fun obtenerEta(id: Int): Result<EtaDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.obtenerEta(id)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(Exception("No se pudo calcular el ETA (código ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión: no se pudo calcular el ETA."))
        }
    }

    suspend fun obtenerPerfil(correo: String): Result<PerfilRepartidorDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.obtenerPerfil(correo)
                if (response.isSuccessful) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception("No se pudo cargar el perfil"))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Sin conexión"))
            }
        }

    // ---------------------------------------------------------
    // 1. SINCRONIZACIÓN: subir cola y descargar asignaciones
    // ---------------------------------------------------------
    suspend fun sincronizar(correo: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            subirPendientes(correo)

            val response = apiService.obtenerPedidos(correo)
            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    Exception("No se pudieron cargar los pedidos (código ${response.code()})")
                )
            }

            val remotos = response.body().orEmpty()
            val entidades = remotos.map { it.toEntity() }

            database.withTransaction {
                if (entidades.isEmpty()) {
                    pedidoDao.eliminarTodos()
                } else {
                    pedidoDao.guardarTodos(entidades)
                    pedidoDao.eliminarLosQueNoEstan(entidades.map { it.idRemoto })
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión. Se muestran los pedidos guardados."))
        }
    }

    // ---------------------------------------------------------
    // 2. CAMBIO DE ESTADO (optimista + cola offline)
    // ---------------------------------------------------------
    suspend fun cambiarEstado(
        correo: String,
        pedidoId: Int,
        nuevoEstado: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val anterior = pedidoDao.obtenerPorId(pedidoId)?.estado
            operacionDao.limpiarErroresPorPedido(pedidoId)
            pedidoDao.actualizarEstado(pedidoId, nuevoEstado, null)
            encolarEstado(correo, pedidoId, nuevoEstado)
            subirPendientes(correo)

            // Si el servidor rechazó la transición (por ejemplo, un pedido
            // que aún no está LISTO o un QR sin confirmar), se revierte el
            // estado local para no mostrar un entregado que Neon no tiene.
            if (operacionDao.obtenerErrorPorPedido(pedidoId) != null) {
                if (anterior != null) {
                    pedidoDao.actualizarEstado(pedidoId, anterior, null)
                }
                return@withContext Result.failure(
                    Exception(
                        "El servidor rechazó el cambio de estado. " +
                            "Revisa que el pedido esté LISTO y el pago confirmado."
                    )
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("No se pudo cambiar el estado: ${e.localizedMessage}"))
        }
    }

    // ---------------------------------------------------------
    // 3. ENTREGA CON FOTO (primero evidencia, luego estado)
    // ---------------------------------------------------------
    suspend fun entregar(
        correo: String,
        pedidoId: Int,
        fotoBase64: String,
        estadoFinal: String,
        latitud: Double?,
        longitud: Double?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val anterior = pedidoDao.obtenerPorId(pedidoId)?.estado
            operacionDao.limpiarErroresPorPedido(pedidoId)
            val payloadEntrega = JSONObject().apply {
                put("pedidoId", pedidoId)
                put("usuarioCorreo", correo)
                put("fotoBase64", fotoBase64)
                put("latitud", latitud ?: JSONObject.NULL)
                put("longitud", longitud ?: JSONObject.NULL)
            }.toString()

            operacionDao.insertar(
                OperacionPendiente(
                    uuid = UUID.randomUUID().toString(),
                    tipo = "ENTREGA",
                    pedidoId = pedidoId,
                    payloadJson = payloadEntrega
                )
            )

            pedidoDao.actualizarEstado(pedidoId, estadoFinal, null)
            encolarEstado(correo, pedidoId, estadoFinal)
            subirPendientes(correo)

            if (operacionDao.obtenerErrorPorPedido(pedidoId) != null) {
                if (anterior != null) {
                    pedidoDao.actualizarEstado(pedidoId, anterior, null)
                }
                return@withContext Result.failure(
                    Exception(
                        "El servidor rechazó la entrega. " +
                            "Revisa la foto, el estado del pedido y el pago QR."
                    )
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("No se pudo registrar la entrega: ${e.localizedMessage}"))
        }
    }

    // ---------------------------------------------------------
    // 4. PAGO QR SIMULADO (requiere conexión)
    // ---------------------------------------------------------
    suspend fun crearPagoQr(pedidoId: Int, monto: Double): Result<PagoQrResponse> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.crearPagoQr(
                    PagoQrRequest(pedidoId = pedidoId, monto = monto)
                )
                if (response.isSuccessful) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception("No se pudo generar el QR (código ${response.code()})"))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Sin conexión: no se pudo generar el QR."))
            }
        }

    suspend fun confirmarPago(pedidoId: Int, pagoId: Int): Result<ConfirmarPagoResponse> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.confirmarPago(pagoId)
                if (response.isSuccessful) {
                    pedidoDao.actualizarEstado(
                        pedidoId,
                        pedidoDao.obtenerPorId(pedidoId)?.estado ?: "EN_CAMINO",
                        "CONFIRMADO"
                    )
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(mensajeErrorPago(response)))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Sin conexión: no se pudo confirmar el pago."))
            }
        }

    private fun mensajeErrorPago(response: Response<*>): String {
        val detalle = runCatching { response.errorBody()?.string() }.getOrNull()
        val mensaje = detalle?.let { texto ->
            runCatching { JSONObject(texto).optString("error") }.getOrNull()
        }
        return mensaje?.takeIf { it.isNotBlank() }
            ?: "No se pudo confirmar el pago (código ${response.code()})"
    }

    // ---------------------------------------------------------
    // 5. TURNO Y UBICACIÓN
    // ---------------------------------------------------------
    suspend fun actualizarTurno(
        correo: String,
        activo: Boolean,
        latitud: Double?,
        longitud: Double?
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.actualizarTurno(
                TurnoRequest(correo, activo, latitud, longitud)
            )
            if (response.isSuccessful) {
                Result.success(response.body()?.turnoActivo ?: activo)
            } else {
                Result.failure(Exception("No se pudo cambiar el turno (código ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión: no se pudo cambiar el turno."))
        }
    }

    suspend fun enviarUbicacion(correo: String, latitud: Double, longitud: Double) {
        withContext(Dispatchers.IO) {
            try {
                apiService.enviarUbicacion(UbicacionRequest(correo, latitud, longitud))
            } catch (_: Exception) {
                // La ubicación se reintenta en el siguiente ciclo.
            }
        }
    }

    // ---------------------------------------------------------
    // 6. COLA DE OPERACIONES
    // ---------------------------------------------------------
    private suspend fun encolarEstado(correo: String, pedidoId: Int, estado: String) {
        val payload = JSONObject().apply {
            put("pedidoId", pedidoId)
            put("estado", estado)
            put("usuarioCorreo", correo)
            put("nota", "Cambio desde la app Repartidor")
        }.toString()

        operacionDao.insertar(
            OperacionPendiente(
                uuid = UUID.randomUUID().toString(),
                tipo = "ESTADO",
                pedidoId = pedidoId,
                payloadJson = payload
            )
        )
    }

    private suspend fun subirPendientes(correo: String) {
        val pendientes = operacionDao.obtenerPendientes()
        for (op in pendientes) {
            try {
                val resultado = when (op.tipo) {
                    "ESTADO" -> enviarEstado(op.payloadJson)
                    "ENTREGA" -> enviarEntrega(op.payloadJson)
                    else -> ResultadoEnvio.OK
                }

                if (resultado == ResultadoEnvio.REINTENTAR) {
                    // Error de red o del servidor: se conserva PENDIENTE y
                    // se corta el ciclo para no bloquear el teléfono.
                    break
                }
                if (resultado == ResultadoEnvio.DESCARTAR) {
                    // Error de negocio (4xx): reintentar no lo arreglará.
                    operacionDao.actualizarEstado(op.id, "ERROR")
                } else {
                    operacionDao.actualizarEstado(op.id, "SINCRONIZADA")
                }
            } catch (_: Exception) {
                // Se deja pendiente para el próximo intento.
                break
            }
        }
        operacionDao.limpiarSincronizadas()
    }

    private suspend fun enviarEstado(payloadJson: String): ResultadoEnvio {
        val json = JSONObject(payloadJson)
        val pedidoId = json.optInt("pedidoId", 0)
        val estado = json.optString("estado")
        if (pedidoId <= 0 || estado.isBlank()) return ResultadoEnvio.DESCARTAR

        val response = apiService.cambiarEstado(
            pedidoId,
            CambiarEstadoRequest(
                estado = estado,
                usuarioCorreo = json.optString("usuarioCorreo"),
                nota = json.optString("nota")
            )
        )
        return clasificarRespuesta(response.isSuccessful, response.code())
    }

    private suspend fun enviarEntrega(payloadJson: String): ResultadoEnvio {
        val json = JSONObject(payloadJson)
        val pedidoId = json.optInt("pedidoId", 0)
        if (pedidoId <= 0) return ResultadoEnvio.DESCARTAR

        val response = apiService.registrarEntrega(
            EntregaRequest(
                pedidoId = pedidoId,
                usuarioCorreo = json.optString("usuarioCorreo"),
                fotoBase64 = json.optString("fotoBase64"),
                latitud = if (json.isNull("latitud")) null else json.optDouble("latitud"),
                longitud = if (json.isNull("longitud")) null else json.optDouble("longitud")
            )
        )
        return clasificarRespuesta(response.isSuccessful, response.code())
    }

    private fun clasificarRespuesta(exito: Boolean, codigo: Int): ResultadoEnvio =
        ReglasRepartidor.clasificarRespuesta(exito, codigo)
}

private fun PedidoRemotoDto.toEntity(): PedidoAsignado {
    val detalle = detalles.joinToString(separator = "\n") { linea ->
        "${linea.cantidad} x ${linea.nombreProducto} · S/ ${"%.2f".format(linea.subtotal)}"
    }
    return PedidoAsignado(
        idRemoto = id,
        numeroOrden = numeroOrden,
        total = total,
        estado = estado,
        fecha = fecha,
        clienteNombre = clienteNombre ?: "Cliente",
        clienteCorreo = clienteCorreo ?: "",
        telefonoEntrega = telefonoEntrega,
        direccionEntrega = direccionEntrega,
        tipoEntrega = tipoEntrega,
        costoDelivery = costoDelivery,
        tipoPago = tipoPago,
        pagoEstado = pagoEstado,
        repartidorNombre = repartidorNombre,
        latitudEntrega = latitudEntrega,
        longitudEntrega = longitudEntrega,
        detallesTexto = detalle
    )
}
