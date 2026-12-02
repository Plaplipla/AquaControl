package com.example.medicioncloro

import com.example.medicioncloro.model.validarNumeroMedicion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MedicionNumberValidationTest {

    @Test
    fun aceptaNumerosEnterosSinExigirDecimales() {
        val resultado = validarNumeroMedicion(
            texto = "4",
            requerido = true,
            minimo = 0.0,
            maximo = 10.0,
            maxDecimales = 2,
            mensajeRango = "Fuera de rango"
        )

        assertEquals(4.0, resultado.valor!!, 0.0)
        assertNull(resultado.error)
    }

    @Test
    fun aceptaComaDecimalYRechazaMasDecimalesQueLosPermitidos() {
        val valido = validarNumeroMedicion(
            texto = "4,20",
            requerido = true,
            minimo = 0.0,
            maximo = 10.0,
            maxDecimales = 2,
            mensajeRango = "Fuera de rango"
        )
        val invalido = validarNumeroMedicion(
            texto = "4,201",
            requerido = true,
            minimo = 0.0,
            maximo = 10.0,
            maxDecimales = 2,
            mensajeRango = "Fuera de rango"
        )

        assertEquals(4.2, valido.valor!!, 0.0)
        assertEquals("Máximo 2 decimales", invalido.error)
    }
}
