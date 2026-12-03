package com.example.crocanti_chiken_s5.data.repository

import com.example.crocanti_chiken_s5.data.remote.api.ApiService
import com.example.crocanti_chiken_s5.data.remote.dto.LoginRequestDto
import com.example.crocanti_chiken_s5.data.remote.dto.PerfilRepartidorDto
import com.example.crocanti_chiken_s5.data.remote.dto.RegisterRequestDto
import com.example.crocanti_chiken_s5.data.session.SessionManager

class AuthRepository(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {

    suspend fun login(correo: String, clave: String): Result<PerfilRepartidorDto> {
        return try {
            val response = apiService.login(LoginRequestDto(correo.trim(), clave))
            if (!response.isSuccessful) {
                val mensaje = when (response.code()) {
                    401 -> "Correo o contraseña incorrectos"
                    else -> "No se pudo iniciar sesión (código ${response.code()})"
                }
                return Result.failure(Exception(mensaje))
            }

            val body = response.body()
                ?: return Result.failure(Exception("El servidor no devolvió datos"))

            val rol = body.rol.trim().lowercase()
            if (rol != "repartidor" && rol != "delivery") {
                return Result.failure(
                    Exception("Esta app es solo para repartidores. Tu rol es: ${body.rol}")
                )
            }

            sessionManager.guardarSesion(body.correo, body.nombre, body.telefono, body.token)

            Result.success(
                PerfilRepartidorDto(
                    id = body.id,
                    nombre = body.nombre,
                    correo = body.correo,
                    telefono = body.telefono,
                    rol = body.rol,
                    turnoActivo = false,
                    disponible = true
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión con el servidor. Verifica tu red."))
        }
    }

    /**
     * Crea una cuenta de repartidor. El backend valida el código de
     * invitación y crea la fila operativa en la tabla `repartidores`.
     */
    suspend fun registrar(
        nombre: String,
        correo: String,
        telefono: String,
        clave: String,
        codigoInvitacion: String
    ): Result<PerfilRepartidorDto> {
        return try {
            val response = apiService.registrarUsuario(
                RegisterRequestDto(
                    nombre = nombre.trim(),
                    correo = correo.trim(),
                    clave = clave,
                    rol = "repartidor",
                    telefono = telefono.trim().ifBlank { null },
                    codigoInvitacion = codigoInvitacion.trim()
                )
            )

            if (!response.isSuccessful) {
                val mensaje = when (response.code()) {
                    401 -> "Correo o contraseña incorrectos"
                    403 -> "El código de invitación de repartidor no es válido"
                    409 -> "Ese correo ya está registrado"
                    400 -> "Revisa los datos: el servidor los rechazó"
                    else -> "No se pudo crear la cuenta (código ${response.code()})"
                }
                return Result.failure(Exception(mensaje))
            }

            val body = response.body()
                ?: return Result.failure(Exception("El servidor no devolvió datos"))

            val rol = body.rol.trim().lowercase()
            if (rol != "repartidor" && rol != "delivery") {
                return Result.failure(
                    Exception("La cuenta se creó sin rol de repartidor. Contacta al administrador.")
                )
            }

            sessionManager.guardarSesion(body.correo, body.nombre, body.telefono, body.token)

            Result.success(
                PerfilRepartidorDto(
                    id = body.id,
                    nombre = body.nombre,
                    correo = body.correo,
                    telefono = body.telefono,
                    rol = body.rol,
                    turnoActivo = false,
                    disponible = true
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión con el servidor. Verifica tu red."))
        }
    }
}
