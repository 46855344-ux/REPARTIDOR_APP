package com.example.crocanti_chiken_s5.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasRepartidorTest {

    @Test
    fun `traduce los estados visibles en la app`() {
        assertEquals("Listo para salir", ReglasRepartidor.etiquetaEstado(" listo "))
        assertEquals("En camino", ReglasRepartidor.etiquetaEstado("EN_CAMINO"))
        assertEquals("Entregado y pagado", ReglasRepartidor.etiquetaEstado("entregado_pagado"))
        assertEquals("Sin estado", ReglasRepartidor.etiquetaEstado(""))
    }

    @Test
    fun `detecta cuando el pedido ya no requiere accion`() {
        assertTrue(ReglasRepartidor.esFinal("ENTREGADO"))
        assertTrue(ReglasRepartidor.esFinal("entregado_pagado"))
        assertTrue(ReglasRepartidor.esFinal("CANCELADO"))
        assertTrue(ReglasRepartidor.esFinal("NO_ENTREGADO"))
        assertFalse(ReglasRepartidor.esFinal("LISTO"))
        assertFalse(ReglasRepartidor.esFinal("EN_CAMINO"))
    }

    @Test
    fun `una respuesta exitosa se confirma en la cola`() {
        assertEquals(ResultadoEnvio.OK, ReglasRepartidor.clasificarRespuesta(true, 200))
        assertEquals(ResultadoEnvio.OK, ReglasRepartidor.clasificarRespuesta(true, 201))
    }

    @Test
    fun `un 4xx se descarta porque reintentar no lo soluciona`() {
        assertEquals(
            ResultadoEnvio.DESCARTAR,
            ReglasRepartidor.clasificarRespuesta(false, 400)
        )
        assertEquals(
            ResultadoEnvio.DESCARTAR,
            ReglasRepartidor.clasificarRespuesta(false, 409)
        )
    }

    @Test
    fun `un error de red o 5xx se reintenta`() {
        assertEquals(
            ResultadoEnvio.REINTENTAR,
            ReglasRepartidor.clasificarRespuesta(false, 500)
        )
        assertEquals(
            ResultadoEnvio.REINTENTAR,
            ReglasRepartidor.clasificarRespuesta(false, 0)
        )
    }
}
