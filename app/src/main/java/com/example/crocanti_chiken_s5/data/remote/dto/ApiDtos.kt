package com.example.crocanti_chiken_s5.data.remote.dto

data class LoginRequestDto(
    val correo: String,
    val clave: String
)

data class LoginResponseDto(
    val id: Int = 0,
    val token: String = "",
    val nombre: String = "",
    val correo: String = "",
    val telefono: String = "",
    val rol: String = ""
)

data class RegisterRequestDto(
    val nombre: String,
    val correo: String,
    val clave: String,
    val rol: String,
    val telefono: String? = null,
    val codigoInvitacion: String? = null
)

data class PerfilRepartidorDto(
    val id: Int = 0,
    val nombre: String = "",
    val correo: String = "",
    val telefono: String = "",
    val rol: String = "",
    val turnoActivo: Boolean = false,
    val disponible: Boolean = true,
    val latitud: Double? = null,
    val longitud: Double? = null
)

data class DetallePedidoRemotoDto(
    val productoId: Int? = null,
    val nombreProducto: String = "",
    val cantidad: Int = 0,
    val precioUnitario: Double = 0.0,
    val subtotal: Double = 0.0
)

data class PedidoRemotoDto(
    val id: Int = 0,
    val numeroOrden: String = "",
    val total: Double = 0.0,
    val tienda: String = "",
    val clienteNombre: String? = null,
    val clienteCorreo: String? = null,
    val tipoPago: String = "",
    val direccionEntrega: String = "",
    val telefonoEntrega: String = "",
    val tipoEntrega: String = "DELIVERY",
    val costoDelivery: Double = 0.0,
    val estado: String = "",
    val fecha: String = "",
    val repartidorId: Int? = null,
    val repartidorNombre: String? = null,
    val pagoEstado: String? = null,
    val latitudEntrega: Double? = null,
    val longitudEntrega: Double? = null,
    val detalles: List<DetallePedidoRemotoDto> = emptyList()
)

data class TurnoRequest(
    val correo: String,
    val activo: Boolean,
    val latitud: Double? = null,
    val longitud: Double? = null
)

data class TurnoResponse(
    val ok: Boolean = false,
    val turnoActivo: Boolean = false,
    val disponible: Boolean = false,
    val latitud: Double? = null,
    val longitud: Double? = null
)

data class UbicacionRequest(
    val correo: String,
    val latitud: Double,
    val longitud: Double
)

data class CambiarEstadoRequest(
    val estado: String,
    val usuarioCorreo: String? = null,
    val nota: String = ""
)

data class CambioEstadoResponse(
    val ok: Boolean = false,
    val id: Int = 0,
    val estado: String = ""
)

data class EntregaRequest(
    val pedidoId: Int,
    val usuarioCorreo: String,
    val fotoBase64: String,
    val latitud: Double? = null,
    val longitud: Double? = null
)

data class EntregaResponse(
    val ok: Boolean = false,
    val pedidoId: Int = 0,
    val fotoUrl: String = ""
)

data class PagoQrRequest(
    val pedidoId: Int,
    val monto: Double,
    val medio: String = "QR"
)

data class PagoQrResponse(
    val id: Int = 0,
    val pedidoId: Int = 0,
    val medio: String = "",
    val monto: Double = 0.0,
    val referencia: String = "",
    val estado: String = "",
    val expiraEn: String? = null,
    val qrPayload: String = ""
)

data class ConfirmarPagoResponse(
    val ok: Boolean = false,
    val id: Int = 0,
    val pedidoId: Int = 0,
    val estado: String = "",
    val nroOperacionBanco: String = ""
)
