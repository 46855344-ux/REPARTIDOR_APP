package com.example.crocanti_chiken_s5.data.remote.dto

data class EtaDto(
    val pedidoId: Int = 0,
    val tipoEntrega: String = "RECOJO",
    val etaMinutos: Int = 0,
    val etaMinimo: Int? = null,
    val etaMaximo: Int? = null,
    val modelo: String? = null,
    val distanciaKm: Double = 0.0,
    val origen: PuntoEtaDto = PuntoEtaDto(),
    val destino: PuntoEtaDto? = null
)

data class PuntoEtaDto(
    val nombre: String = "",
    val latitud: Double = 0.0,
    val longitud: Double = 0.0
)
