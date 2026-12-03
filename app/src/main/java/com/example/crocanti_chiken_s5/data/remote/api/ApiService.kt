package com.example.crocanti_chiken_s5.data.remote.api

import com.example.crocanti_chiken_s5.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<LoginResponseDto>

    @POST("api/auth/register")
    suspend fun registrarUsuario(@Body request: RegisterRequestDto): Response<LoginResponseDto>

    @GET("api/repartidor/perfil")
    suspend fun obtenerPerfil(@Query("correo") correo: String): Response<PerfilRepartidorDto>

    @GET("api/repartidor/pedidos")
    suspend fun obtenerPedidos(@Query("correo") correo: String): Response<List<PedidoRemotoDto>>

    @PUT("api/repartidor/turno")
    suspend fun actualizarTurno(@Body request: TurnoRequest): Response<TurnoResponse>

    @POST("api/repartidor/ubicacion")
    suspend fun enviarUbicacion(@Body request: UbicacionRequest): Response<Unit>

    @PUT("api/pedidos/{id}/estado")
    suspend fun cambiarEstado(
        @Path("id") pedidoId: Int,
        @Body request: CambiarEstadoRequest
    ): Response<CambioEstadoResponse>

    @GET("api/pedidos/{id}/eta")
    suspend fun obtenerEta(@Path("id") pedidoId: Int): Response<EtaDto>

    @POST("api/entregas")
    suspend fun registrarEntrega(@Body request: EntregaRequest): Response<EntregaResponse>

    @POST("api/pagos/qr")
    suspend fun crearPagoQr(@Body request: PagoQrRequest): Response<PagoQrResponse>

    @POST("api/pagos/{pagoId}/confirmar")
    suspend fun confirmarPago(@Path("pagoId") pagoId: Int): Response<ConfirmarPagoResponse>
}
