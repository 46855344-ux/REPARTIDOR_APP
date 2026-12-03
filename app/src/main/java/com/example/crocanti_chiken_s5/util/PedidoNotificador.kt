package com.example.crocanti_chiken_s5.util

import android.content.Context
import com.example.crocanti_chiken_s5.data.local.entities.PedidoAsignado

/**
 * Avisa cuando aparece un pedido nuevo o cambia el estado de una entrega.
 */
class PedidoNotificador(private val context: Context) {

    private val estadosAnteriores = mutableMapOf<Int, String>()
    private var baseInicial = false

    fun observar(pedidos: List<PedidoAsignado>) {
        if (!baseInicial) {
            // La primera lectura solo sirve de referencia. Si no hay pedidos,
            // también se marca como inicializada para que la siguiente
            // asignación sí genere una notificación.
            pedidos.forEach { estadosAnteriores[it.idRemoto] = it.estado.uppercase() }
            baseInicial = true
            return
        }

        pedidos.forEach { pedido ->
            val estadoActual = pedido.estado.uppercase()
            val anterior = estadosAnteriores[pedido.idRemoto]

            when {
                anterior == null -> NotificationHelper.mostrar(
                    context,
                    pedido.idRemoto + 2000,
                    "Nuevo pedido asignado",
                    "${pedido.numeroOrden} · ${pedido.clienteNombre.ifBlank { "Cliente" }}"
                )
                anterior != estadoActual -> NotificationHelper.mostrar(
                    context,
                    pedido.idRemoto + 2000,
                    "Pedido ${pedido.numeroOrden}",
                    "Cambió a ${estadoActual.replace("_", " ")}"
                )
            }
            estadosAnteriores[pedido.idRemoto] = estadoActual
        }

        val idsActuales = pedidos.map { it.idRemoto }.toSet()
        estadosAnteriores.keys.retainAll(idsActuales)
    }
}
