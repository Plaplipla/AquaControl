package com.example.medicioncloro

import com.example.medicioncloro.data.EstadoMedicion
import com.example.medicioncloro.data.Medicion
import com.example.medicioncloro.data.remote.MedicionApiResponse
import com.example.medicioncloro.data.remote.toCrearMedicionRequest
import com.example.medicioncloro.data.remote.toLocalMedicion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class MedicionApiMapperTest {

    @Test
    fun convierteLaFechaLocalAlFormatoIsoQueEsperaElBackend() {
        val medicion = Medicion(
            puntoId = 3,
            cloroLibre = 4.2,
            ph = 7.2,
            temperatura = 18.5,
            turbidez = 2.3,
            fechaHora = "2026-11-30 10:30",
            estado = EstadoMedicion.NORMAL,
            clientRequestId = "d2719b4e-79f8-4a56-9b1d-7dc7bf62e123"
        )

        val solicitud = medicion.toCrearMedicionRequest()

        assertEquals(3L, solicitud.puntoId)
        assertEquals("2026-11-30T10:30:00", solicitud.fechaHora)
        assertEquals(medicion.clientRequestId, solicitud.clientRequestId)
    }

    @Test
    fun importaLaIdentidadDelServidorYConservaElIdLocalAlActualizar() {
        val respuesta = MedicionApiResponse(
            id = 42,
            puntoId = 3,
            registradoPorUserId = 12,
            cloroLibre = 4.2,
            ph = 7.2,
            temperatura = 18.5,
            turbidez = 2.3,
            fechaHora = "2026-11-30T10:30:00",
            estado = "NORMAL",
            observaciones = "",
            evidenciaUri = null,
            creadoEn = "2026-11-30T13:30:00Z"
        )

        val medicion = respuesta.toLocalMedicion(
            localId = 7,
            clientRequestId = null,
            usuarioActualId = 12,
            nombreUsuarioActual = "Operario"
        )

        assertEquals(7, medicion.id)
        assertEquals(42L, medicion.idServidor)
        assertEquals(12L, medicion.registradoPorUserId)
        assertEquals("2026-11-30 10:30:00", medicion.fechaHora)
        assertEquals("Operario", medicion.registradoPor)
        assertEquals(true, medicion.sincronizado)
        assertNotNull(medicion.clientRequestId)
    }

    @Test
    fun conservaIdsDePuntoQueSuperanElRangoDeInt() {
        val puntoId = 3_000_000_000L
        val respuesta = MedicionApiResponse(
            id = 42,
            puntoId = puntoId,
            registradoPorUserId = 12,
            cloroLibre = 4.2,
            ph = 7.2,
            temperatura = 18.5,
            turbidez = 2.3,
            fechaHora = "2026-11-30T10:30:00",
            estado = "NORMAL",
            observaciones = "",
            evidenciaUri = null,
            creadoEn = "2026-11-30T13:30:00Z"
        )

        val medicion = respuesta.toLocalMedicion(
            localId = 7,
            clientRequestId = null,
            usuarioActualId = 12,
            nombreUsuarioActual = "Operario"
        )

        assertEquals(puntoId, medicion.puntoId)
    }
}
