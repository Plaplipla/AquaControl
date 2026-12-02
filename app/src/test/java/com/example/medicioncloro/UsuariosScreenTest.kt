package com.example.medicioncloro

import com.example.medicioncloro.data.remote.PuntoApiResponse
import com.example.medicioncloro.ui.screen.conservarPuntosDeGranjasSeleccionadas
import com.example.medicioncloro.ui.screen.puntosDeGranjasSeleccionadas
import org.junit.Assert.assertEquals
import org.junit.Test

class UsuariosScreenTest {

    private val puntos = listOf(
        PuntoApiResponse(
            id = 11,
            granjaId = 1,
            granja = "Granja Norte",
            codigo = "GN-P01",
            galpon = "Galpón 1",
            ubicacion = "Bebedero principal",
            tipo = "BEBEDERO"
        ),
        PuntoApiResponse(
            id = 22,
            granjaId = 2,
            granja = "Granja Sur",
            codigo = "GS-P01",
            galpon = "Galpón 2",
            ubicacion = "Bebedero secundario",
            tipo = "BEBEDERO"
        )
    )

    @Test
    fun muestraSoloPuntosDeLasGranjasSeleccionadas() {
        val visibles = puntosDeGranjasSeleccionadas(puntos, listOf(2))

        assertEquals(listOf(22L), visibles.map { it.id })
    }

    @Test
    fun conservaSoloPuntosAsignadosQueCoincidenConLasGranjas() {
        val asignados = conservarPuntosDeGranjasSeleccionadas(
            puntosDisponibles = puntos,
            granjaIds = listOf(1),
            puntoIdsSeleccionados = listOf(11, 22)
        )

        assertEquals(listOf(11L), asignados)
    }
}
