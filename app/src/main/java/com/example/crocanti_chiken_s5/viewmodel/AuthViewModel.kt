package com.example.crocanti_chiken_s5.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.crocanti_chiken_s5.data.remote.dto.PerfilRepartidorDto
import com.example.crocanti_chiken_s5.data.repository.AuthRepository
import com.example.crocanti_chiken_s5.util.DatosRegistroRepartidor
import com.example.crocanti_chiken_s5.util.RegistroRepartidor
import com.example.crocanti_chiken_s5.util.ResultadoValidacionRegistro
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Success(val perfil: PerfilRepartidorDto) : AuthUiState
    data class Error(val mensaje: String) : AuthUiState
}

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    var uiState by mutableStateOf<AuthUiState>(AuthUiState.Idle)
        private set

    fun login(correo: String, clave: String) {
        if (correo.isBlank()) {
            uiState = AuthUiState.Error("El correo no puede estar vacío")
            return
        }
        if (clave.length < 6) {
            uiState = AuthUiState.Error("La contraseña debe tener mínimo 6 caracteres")
            return
        }

        viewModelScope.launch {
            uiState = AuthUiState.Loading
            repository.login(correo, clave)
                .onSuccess { uiState = AuthUiState.Success(it) }
                .onFailure { uiState = AuthUiState.Error(it.message ?: "No se pudo iniciar sesión") }
        }
    }

    fun resetState() {
        uiState = AuthUiState.Idle
    }

    fun registrar(
        nombre: String,
        correo: String,
        telefono: String,
        clave: String,
        confirmarClave: String,
        codigoInvitacion: String
    ) {
        val validacion = RegistroRepartidor.validar(
            DatosRegistroRepartidor(
                nombre = nombre,
                correo = correo,
                telefono = telefono,
                clave = clave,
                confirmarClave = confirmarClave,
                codigoInvitacion = codigoInvitacion
            )
        )

        when (validacion) {
            is ResultadoValidacionRegistro.Invalido -> {
                uiState = AuthUiState.Error(validacion.mensaje)
            }

            is ResultadoValidacionRegistro.Valido -> {
                val datos = validacion.datos
                viewModelScope.launch {
                    uiState = AuthUiState.Loading
                    repository.registrar(
                        nombre = datos.nombre,
                        correo = datos.correo,
                        telefono = datos.telefono,
                        clave = datos.clave,
                        codigoInvitacion = datos.codigoInvitacion
                    )
                        .onSuccess { uiState = AuthUiState.Success(it) }
                        .onFailure {
                            uiState = AuthUiState.Error(it.message ?: "No se pudo crear la cuenta")
                        }
                }
            }
        }
    }
}
