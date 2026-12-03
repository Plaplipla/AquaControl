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

    @Test
    fun dejaEnNullUnCampoOpcionalVacio() {
        val resultado = validarNumeroMedicion(
            texto = "",
            requerido = false,
            minimo = -50.0,
            maximo = 100.0,
            maxDecimales = 2,
            mensajeRango = "Fuera de rango"
        )

        assertNull(resultado.valor)
        assertNull(resultado.error)
    }

    @Test
    fun aceptaSoloElRangoNormalEnLaCorreccionDeCloro() {
        val minimo = validarNumeroMedicion("3.00", true, 3.0, 5.0, 2, "Fuera del rango normal")
        val maximo = validarNumeroMedicion("5.00", true, 3.0, 5.0, 2, "Fuera del rango normal")
        val bajo = validarNumeroMedicion("2.99", true, 3.0, 5.0, 2, "Fuera del rango normal")
        val alto = validarNumeroMedicion("5.01", true, 3.0, 5.0, 2, "Fuera del rango normal")

        assertNull(minimo.error)
        assertNull(maximo.error)
        assertEquals("Fuera del rango normal", bajo.error)
        assertEquals("Fuera del rango normal", alto.error)
    }
}
