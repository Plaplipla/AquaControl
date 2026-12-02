package com.example.medicioncloro

import com.example.medicioncloro.data.remote.PuntoApiResponse
import com.example.medicioncloro.data.remote.etiqueta
import org.junit.Assert.assertEquals
import org.junit.Test

class PuntoApiResponseTest {

    @Test
    fun etiquetaMuestraSoloElCodigoSiLaUbicacionNoEstaDisponible() {
        val punto = PuntoApiResponse(
            id = 12,
            granjaId = 3,
            granja = "Granja La Esperanza",
            codigo = "G3-LIN",
            galpon = "Galpón C",
            ubicacion = null,
            tipo = "DISTRIBUCION"
        )

        assertEquals("G3-LIN", punto.etiqueta())
    }

    @Test
    fun etiquetaCombinaElCodigoConLaUbicacionCuandoExiste() {
        val punto = PuntoApiResponse(
            id = 12,
            granjaId = 3,
            granja = "Granja La Esperanza",
            codigo = "G3-LIN",
            galpon = "Galpón C",
            ubicacion = "Línea Distribución G3",
            tipo = "DISTRIBUCION"
        )

        assertEquals("G3-LIN · Línea Distribución G3", punto.etiqueta())
    }
}
