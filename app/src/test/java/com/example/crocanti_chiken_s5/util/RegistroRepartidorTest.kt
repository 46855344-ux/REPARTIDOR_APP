package com.example.crocanti_chiken_s5.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistroRepartidorTest {

    private fun datosValidos() = DatosRegistroRepartidor(
        nombre = "  Ana Torres  ",
        correo = "  Ana.Torres@Crocanti.PE ",
        telefono = "987-654-321",
        clave = "clave123",
        confirmarClave = "clave123",
        codigoInvitacion = "  CROCANTI-REPARTIDOR  "
    )

    @Test
    fun `acepta un formulario completo y normaliza los datos`() {
        val resultado = RegistroRepartidor.validar(datosValidos())

        assertTrue(resultado is ResultadoValidacionRegistro.Valido)
        val datos = (resultado as ResultadoValidacionRegistro.Valido).datos
        assertEquals("Ana Torres", datos.nombre)
        assertEquals("ana.torres@crocanti.pe", datos.correo)
        assertEquals("987654321", datos.telefono)
        assertEquals("CROCANTI-REPARTIDOR", datos.codigoInvitacion)
    }

    @Test
    fun `exige un nombre de al menos tres letras`() {
        val resultado = RegistroRepartidor.validar(datosValidos().copy(nombre = "Al"))
        assertEquals(
            "Escribe tu nombre completo (mínimo 3 letras)",
            (resultado as ResultadoValidacionRegistro.Invalido).mensaje
        )
    }

    @Test
    fun `rechaza un correo sin formato valido`() {
        val resultado = RegistroRepartidor.validar(datosValidos().copy(correo = "ana.crocanti.pe"))
        assertEquals(
            "El correo no tiene un formato válido",
            (resultado as ResultadoValidacionRegistro.Invalido).mensaje
        )
    }

    @Test
    fun `rechaza un telefono demasiado corto`() {
        val resultado = RegistroRepartidor.validar(datosValidos().copy(telefono = "123"))
        assertEquals(
            "El teléfono debe tener entre 6 y 15 dígitos",
            (resultado as ResultadoValidacionRegistro.Invalido).mensaje
        )
    }

    @Test
    fun `rechaza una clave de menos de seis caracteres`() {
        val resultado = RegistroRepartidor.validar(
            datosValidos().copy(clave = "12345", confirmarClave = "12345")
        )
        assertEquals(
            "La contraseña debe tener mínimo 6 caracteres",
            (resultado as ResultadoValidacionRegistro.Invalido).mensaje
        )
    }

    @Test
    fun `rechaza cuando las claves no coinciden`() {
        val resultado = RegistroRepartidor.validar(
            datosValidos().copy(confirmarClave = "otraClave")
        )
        assertEquals(
            "Las contraseñas no coinciden",
            (resultado as ResultadoValidacionRegistro.Invalido).mensaje
        )
    }

    @Test
    fun `exige el codigo de invitacion`() {
        val resultado = RegistroRepartidor.validar(
            datosValidos().copy(codigoInvitacion = "   ")
        )
        assertEquals(
            "Ingresa el código de invitación de repartidor",
            (resultado as ResultadoValidacionRegistro.Invalido).mensaje
        )
    }
}
