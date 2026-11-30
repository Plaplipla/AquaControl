package com.example.medicioncloro.data.remote

import com.example.medicioncloro.data.EstadoMedicion
import com.example.medicioncloro.data.Medicion
import java.util.UUID

fun Medicion.toCrearMedicionRequest(): CrearMedicionRequest = CrearMedicionRequest(
    puntoId = puntoId.toLong(),
    cloroLibre = cloroLibre,
    ph = ph,
    temperatura = temperatura,
    turbidez = turbidez,
    fechaHora = fechaHoraIso(fechaHora),
    observaciones = observaciones,
    evidenciaUri = null,
    clientRequestId = clientRequestId
)

fun MedicionApiResponse.toLocalMedicion(
    localId: Int,
    clientRequestId: String?,
    usuarioActualId: Long,
    nombreUsuarioActual: String
): Medicion = Medicion(
    id = localId,
    puntoId = puntoId.toInt(),
    cloroLibre = cloroLibre,
    ph = ph,
    temperatura = temperatura,
    turbidez = turbidez,
    fechaHora = fechaHora.replace('T', ' '),
    estado = EstadoMedicion.valueOf(estado),
    observaciones = observaciones,
    registradoPor = if (registradoPorUserId == usuarioActualId) {
        nombreUsuarioActual
    } else {
        "Usuario #$registradoPorUserId"
    },
    evidenciaUri = evidenciaUri,
    sincronizado = true,
    clientRequestId = clientRequestId ?: UUID.randomUUID().toString(),
    registradoPorUserId = registradoPorUserId,
    idServidor = id
)

private fun fechaHoraIso(fechaHora: String): String {
    val formatoLocal = Regex("""\d{4}-\d{2}-\d{2} \d{2}:\d{2}""")
    val formatoIsoSinSegundos = Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}""")
    val formatoIsoConSegundos = Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?""")

    return when {
        formatoLocal.matches(fechaHora) -> fechaHora.replace(' ', 'T') + ":00"
        formatoIsoSinSegundos.matches(fechaHora) -> "$fechaHora:00"
        formatoIsoConSegundos.matches(fechaHora) -> fechaHora
        else -> throw IllegalArgumentException("La fecha de medición no tiene un formato reconocido")
    }
}
