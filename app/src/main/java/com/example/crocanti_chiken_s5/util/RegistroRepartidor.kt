package com.example.crocanti_chiken_s5.util

/**
 * Datos del formulario de registro de un nuevo repartidor.
 * Se mantiene como clase pura para poder probarla con JUnit.
 */
data class DatosRegistroRepartidor(
    val nombre: String = "",
    val correo: String = "",
    val telefono: String = "",
    val clave: String = "",
    val confirmarClave: String = "",
    val codigoInvitacion: String = ""
)

sealed interface ResultadoValidacionRegistro {
    data class Valido(val datos: DatosRegistroRepartidor) : ResultadoValidacionRegistro
    data class Invalido(val mensaje: String) : ResultadoValidacionRegistro
}

/**
 * Reglas del alta de repartidores. No depende de Android para que las
 * pruebas unitarias se ejecuten sin emulador.
 */
object RegistroRepartidor {

    private val PATRON_CORREO = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val PATRON_TELEFONO = Regex("^\\d{6,15}$")

    fun validar(datos: DatosRegistroRepartidor): ResultadoValidacionRegistro {
        val nombre = datos.nombre.trim()
        val correo = datos.correo.trim().lowercase()
        val telefono = datos.telefono.filter { it.isDigit() }
        val codigo = datos.codigoInvitacion.trim()

        fun invalido(mensaje: String) = ResultadoValidacionRegistro.Invalido(mensaje)

        return when {
            nombre.length < 3 -> invalido("Escribe tu nombre completo (mínimo 3 letras)")
            !PATRON_CORREO.matches(correo) -> invalido("El correo no tiene un formato válido")
            !PATRON_TELEFONO.matches(telefono) -> invalido("El teléfono debe tener entre 6 y 15 dígitos")
            datos.clave.length < 6 -> invalido("La contraseña debe tener mínimo 6 caracteres")
            datos.clave != datos.confirmarClave -> invalido("Las contraseñas no coinciden")
            codigo.isBlank() -> invalido("Ingresa el código de invitación de repartidor")
            else -> ResultadoValidacionRegistro.Valido(
                datos.copy(
                    nombre = nombre,
                    correo = correo,
                    telefono = telefono,
                    codigoInvitacion = codigo
                )
            )
        }
    }
}
