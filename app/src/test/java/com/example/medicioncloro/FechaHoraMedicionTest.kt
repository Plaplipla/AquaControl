package com.example.medicioncloro

import com.example.medicioncloro.model.parsearFechaHoraMedicion
import com.example.medicioncloro.model.fechaHoraPendienteEnChile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class FechaHoraMedicionTest {

    @Test
    fun interpretaFormatoChilenoDeFechaYHora() {
        val fecha = parsearFechaHoraMedicion("01/12/2026 10:30")

        assertEquals(2026, fecha?.year)
        assertEquals(12, fecha?.monthValue)
        assertEquals(1, fecha?.dayOfMonth)
        assertEquals(10, fecha?.hour)
        assertEquals(30, fecha?.minute)
    }

    @Test
    fun conservaCompatibilidadConFechaHoraGuardadaEnFormatoIsoLocal() {
        val fecha = parsearFechaHoraMedicion("2026-12-01 10:30:00")

        assertEquals(2026, fecha?.year)
        assertEquals(12, fecha?.monthValue)
        assertEquals(1, fecha?.dayOfMonth)
        assertEquals(10, fecha?.hour)
        assertEquals(30, fecha?.minute)
    }

    @Test
    fun convierteUnaFechaPendienteAntiguaDesdeLaZonaDelDispositivo() {
        val zonaUtc = ZoneId.of("UTC")
        val fecha = fechaHoraPendienteEnChile(
            texto = "2026-12-02 01:00",
            yaEstaEnChile = false,
            zonaDispositivo = zonaUtc
        )

        assertEquals(LocalDateTime.of(2026, 12, 1, 22, 0), fecha)
    }

    @Test
    fun noVuelveAConvertirUnaFechaQueYaEstaEnChile() {
        val fecha = fechaHoraPendienteEnChile(
            texto = "2026-12-01 22:00",
            yaEstaEnChile = true,
            zonaDispositivo = ZoneId.of("UTC")
        )

        assertEquals(LocalDateTime.of(2026, 12, 1, 22, 0), fecha)
    }

    @Test
    fun rechazaFechasInvalidas() {
        assertNull(parsearFechaHoraMedicion("31/02/2026 10:30"))
    }
}
