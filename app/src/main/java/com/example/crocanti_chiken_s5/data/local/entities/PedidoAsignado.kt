package com.example.crocanti_chiken_s5.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pedidos_asignados")
data class PedidoAsignado(
    @PrimaryKey val idRemoto: Int,
    val numeroOrden: String,
    val total: Double,
    val estado: String,
    val fecha: String,
    val clienteNombre: String = "",
    val clienteCorreo: String = "",
    val telefonoEntrega: String = "",
    val direccionEntrega: String = "",
    val tipoEntrega: String = "DELIVERY",
    val costoDelivery: Double = 0.0,
    val tipoPago: String = "Efectivo",
    val pagoEstado: String? = null,
    val repartidorNombre: String? = null,
    val latitudEntrega: Double? = null,
    val longitudEntrega: Double? = null,
    val detallesTexto: String = ""
)
