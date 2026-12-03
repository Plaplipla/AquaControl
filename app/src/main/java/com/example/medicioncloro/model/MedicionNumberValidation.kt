package com.example.medicioncloro.model

data class ResultadoNumeroMedicion(
    val valor: Double?,
    val error: String?
)

fun validarNumeroMedicion(
    texto: String,
    requerido: Boolean,
    minimo: Double,
    maximo: Double,
    maxDecimales: Int,
    mensajeRango: String
): ResultadoNumeroMedicion {
    if (texto.isBlank()) {
        return if (requerido) {
            ResultadoNumeroMedicion(null, "Campo obligatorio")
        } else {
            ResultadoNumeroMedicion(null, null)
        }
    }

    val normalizado = texto.trim().replace(',', '.')
    val valor = normalizado.toDoubleOrNull()?.takeIf { it.isFinite() }
        ?: return ResultadoNumeroMedicion(null, "Debe ser número válido")

    if (valor < minimo || valor > maximo) {
        return ResultadoNumeroMedicion(null, mensajeRango)
    }

    val decimales = normalizado.substringAfter('.', "").length
    if (decimales > maxDecimales) {
        return ResultadoNumeroMedicion(null, "Máximo $maxDecimales decimales")
    }

    return ResultadoNumeroMedicion(valor, null)
}
