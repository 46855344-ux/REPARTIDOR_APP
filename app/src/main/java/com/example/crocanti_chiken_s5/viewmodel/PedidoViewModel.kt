package com.example.crocanti_chiken_s5.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.crocanti_chiken_s5.data.local.entities.PedidoAsignado
import com.example.crocanti_chiken_s5.data.remote.dto.EtaDto
import com.example.crocanti_chiken_s5.data.remote.dto.PagoQrResponse
import com.example.crocanti_chiken_s5.data.remote.dto.PerfilRepartidorDto
import com.example.crocanti_chiken_s5.data.repository.PedidoRepository
import com.example.crocanti_chiken_s5.data.session.SessionManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class RepartidorUiState(
    val pedidos: List<PedidoAsignado> = emptyList(),
    val perfil: PerfilRepartidorDto? = null,
    val pendientes: Int = 0,
    val isLoading: Boolean = false,
    val isSincronizando: Boolean = false,
    val turnoActivo: Boolean = false,
    val mensaje: String? = null,
    val pagoActual: PagoQrResponse? = null,
    val eta: EtaDto? = null,
    val etas: Map<Int, Int> = emptyMap()
)

class PedidoViewModel(
    private val repository: PedidoRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    var uiState by mutableStateOf(RepartidorUiState())
        private set

    private val etasCargadas = mutableSetOf<Int>()

    init {
        observarPedidos()
        observarPendientes()
        cargarPerfil()
    }

    private fun observarPedidos() {
        viewModelScope.launch {
            repository.observarPedidos().collectLatest { pedidos ->
                uiState = uiState.copy(pedidos = pedidos)
                cargarEtasPendientes(pedidos)
            }
        }
    }

    private fun cargarEtasPendientes(pedidos: List<PedidoAsignado>) {
        val delivery = pedidos.filter {
            it.tipoEntrega.equals("DELIVERY", ignoreCase = true)
        }
        val idsActuales = delivery.map { it.idRemoto }.toSet()
        etasCargadas.retainAll(idsActuales)

        val pendientes = delivery.filter { it.idRemoto !in etasCargadas }
        if (pendientes.isEmpty()) return

        viewModelScope.launch {
            val nuevas = uiState.etas.toMutableMap()
            pendientes.forEach { pedido ->
                repository.obtenerEta(pedido.idRemoto)
                    .onSuccess { eta ->
                        nuevas[pedido.idRemoto] = eta.etaMinutos
                        etasCargadas.add(pedido.idRemoto)
                    }
            }
            uiState = uiState.copy(etas = nuevas)
        }
    }

    private fun observarPendientes() {
        viewModelScope.launch {
            repository.observarPendientes().collectLatest { cantidad ->
                uiState = uiState.copy(pendientes = cantidad)
            }
        }
    }

    fun cargarPerfil() {
        val correo = sessionManager.obtenerCorreo() ?: return
        viewModelScope.launch {
            repository.obtenerPerfil(correo)
                .onSuccess { perfil ->
                    uiState = uiState.copy(
                        perfil = perfil,
                        turnoActivo = perfil.turnoActivo
                    )
                }
        }
    }

    fun cargarEta(pedidoId: Int) {
        viewModelScope.launch {
            repository.obtenerEta(pedidoId)
                .onSuccess { eta ->
                    uiState = uiState.copy(eta = eta)
                }
        }
    }

    fun refrescar() {
        val correo = sessionManager.obtenerCorreo() ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isSincronizando = true, mensaje = null)
            val resultado = repository.sincronizar(correo)
            uiState = uiState.copy(
                isSincronizando = false,
                mensaje = resultado.exceptionOrNull()?.message
            )
            if (resultado.isSuccess) cargarPerfil()
        }
    }

    /**
     * Sincronización de segundo plano: no bloquea la pantalla ni muestra
     * mensajes para no interrumpir al repartidor mientras conduce.
     */
    fun refrescarSilencioso() {
        val correo = sessionManager.obtenerCorreo() ?: return
        if (uiState.isSincronizando) return
        viewModelScope.launch {
            repository.sincronizar(correo)
        }
    }

    fun cambiarTurno(activo: Boolean, latitud: Double?, longitud: Double?) {
        val correo = sessionManager.obtenerCorreo() ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isSincronizando = true, mensaje = null)
            repository.actualizarTurno(correo, activo, latitud, longitud)
                .onSuccess { activoRemoto ->
                    uiState = uiState.copy(
                        isSincronizando = false,
                        turnoActivo = activoRemoto,
                        mensaje = if (activoRemoto) "Turno iniciado" else "Turno finalizado"
                    )
                    refrescar()
                }
                .onFailure {
                    uiState = uiState.copy(
                        isSincronizando = false,
                        mensaje = it.message
                    )
                }
        }
    }

    fun cambiarEstado(pedidoId: Int, estado: String) {
        val correo = sessionManager.obtenerCorreo() ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isSincronizando = true, mensaje = null)
            repository.cambiarEstado(correo, pedidoId, estado)
                .onSuccess {
                    uiState = uiState.copy(
                        isSincronizando = false,
                        mensaje = "Pedido actualizado a $estado"
                    )
                    refrescarSilencioso()
                }
                .onFailure {
                    uiState = uiState.copy(
                        isSincronizando = false,
                        mensaje = it.message
                    )
                }
        }
    }

    fun entregar(
        pedidoId: Int,
        fotoBase64: String,
        estadoFinal: String,
        latitud: Double?,
        longitud: Double?
    ) {
        val correo = sessionManager.obtenerCorreo() ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isSincronizando = true, mensaje = null)
            repository.entregar(
                correo = correo,
                pedidoId = pedidoId,
                fotoBase64 = fotoBase64,
                estadoFinal = estadoFinal,
                latitud = latitud,
                longitud = longitud
            ).onSuccess {
                uiState = uiState.copy(
                    isSincronizando = false,
                    mensaje = "Entrega registrada con evidencia"
                )
                refrescarSilencioso()
            }.onFailure {
                uiState = uiState.copy(
                    isSincronizando = false,
                    mensaje = it.message
                )
            }
        }
    }

    fun generarQr(pedido: PedidoAsignado) {
        viewModelScope.launch {
            uiState = uiState.copy(isSincronizando = true, mensaje = null)
            repository.crearPagoQr(pedido.idRemoto, pedido.total)
                .onSuccess { pago ->
                    uiState = uiState.copy(
                        isSincronizando = false,
                        pagoActual = pago,
                        mensaje = "QR generado. Vence en 10 minutos."
                    )
                }
                .onFailure {
                    uiState = uiState.copy(
                        isSincronizando = false,
                        mensaje = it.message
                    )
                }
        }
    }

    fun confirmarPago(pedidoId: Int) {
        val pago = uiState.pagoActual ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isSincronizando = true, mensaje = null)
            repository.confirmarPago(pedidoId, pago.id)
                .onSuccess { respuesta ->
                    uiState = uiState.copy(
                        isSincronizando = false,
                        pagoActual = pago.copy(estado = respuesta.estado),
                        mensaje = "Pago confirmado por Banco Andino"
                    )
                    refrescar()
                }
                .onFailure {
                    uiState = uiState.copy(
                        isSincronizando = false,
                        mensaje = it.message
                    )
                }
        }
    }

    fun limpiarMensaje() {
        uiState = uiState.copy(mensaje = null)
    }

    fun cerrarPago() {
        uiState = uiState.copy(pagoActual = null)
    }
}
