package com.example.medicioncloro.data

import com.example.medicioncloro.data.remote.MedicionesApi
import com.example.medicioncloro.data.remote.ActualizarMedicionRequest
import com.example.medicioncloro.data.remote.AccionCorrectivaRequest
import com.example.medicioncloro.data.remote.CerrarAlertaRequest
import com.example.medicioncloro.data.remote.toCrearMedicionRequest
import com.example.medicioncloro.data.remote.toLocalMedicion
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import org.json.JSONException
import org.json.JSONObject
import retrofit2.HttpException
import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class MedicionRepository(
    private val medicionDao: MedicionDao,
    private val medicionesApi: MedicionesApi,
    private val context: Context
) {
    fun observarMediciones(): Flow<List<Medicion>> = medicionDao.observarTodas()

    suspend fun obtenerGranjasServidor() = medicionesApi.listarGranjas()
    suspend fun obtenerPuntosServidor(granjaId: Long? = null) = medicionesApi.listarPuntos(granjaId)
    suspend fun obtenerAlertasServidor(
        granjaId: Long? = null,
        puntoId: Long? = null,
        estado: String? = null,
        fechaDesde: String? = null,
        fechaHasta: String? = null
    ) = medicionesApi.listarAlertas(granjaId, puntoId, estado, fechaDesde, fechaHasta)

    suspend fun obtenerMedicionServidor(medicionId: Long) =
        medicionesApi.obtenerMedicion(medicionId)

    suspend fun obtenerHistorialCorrecciones(medicionId: Long) =
        medicionesApi.obtenerHistorialCorrecciones(medicionId)

    suspend fun actualizarMedicionServidor(
        medicionId: Long,
        solicitud: ActualizarMedicionRequest,
        evidenciaUriNueva: String?,
        usuarioId: Long,
        nombreUsuario: String
    ): com.example.medicioncloro.data.remote.MedicionApiResponse {
        var medicion = medicionesApi.actualizarMedicion(medicionId, solicitud)
        guardarMedicionServidorEnCache(medicion, usuarioId, nombreUsuario)
        if (!evidenciaUriNueva.isNullOrBlank()) {
            val evidenciaRemota = try {
                subirEvidencia(medicionId, evidenciaUriNueva)
            } catch (error: HttpException) {
                throw EvidenciaUploadException(error)
            } catch (error: IOException) {
                throw EvidenciaUploadException(error)
            }
            medicion = medicion.copy(evidenciaUri = evidenciaRemota)
            guardarMedicionServidorEnCache(medicion, usuarioId, nombreUsuario)
        }
        return medicion
    }

    suspend fun descargarEvidencia(medicionId: Long, destino: Uri) {
        val contenido = medicionesApi.descargarEvidencia(medicionId)
        val salida = context.contentResolver.openOutputStream(destino)
            ?: throw IOException("No se pudo guardar la evidencia en el destino seleccionado.")
        contenido.byteStream().use { entrada ->
            salida.use { entrada.copyTo(it) }
        }
    }

    suspend fun agregarAccionCorrectiva(alertaId: Long, descripcion: String) =
        medicionesApi.agregarAccion(alertaId, AccionCorrectivaRequest(descripcion))

    suspend fun iniciarRevision(alertaId: Long) =
        medicionesApi.iniciarRevision(alertaId)

    suspend fun cerrarAlertaServidor(alertaId: Long, medicionVerificacionId: Long) =
        medicionesApi.cerrarAlerta(alertaId, CerrarAlertaRequest(medicionVerificacionId))

    suspend fun obtenerMedicionesVerificacion(
        puntoId: Long,
        fechaAlerta: String
    ): List<com.example.medicioncloro.data.remote.MedicionApiResponse> {
        val verificaciones = mutableListOf<com.example.medicioncloro.data.remote.MedicionApiResponse>()
        var pagina = 0
        var totalPaginas: Int
        do {
            val resultado = medicionesApi.listarMediciones(
                pagina = pagina,
                tamano = 100,
                puntoId = puntoId,
                estado = "NORMAL",
                fechaDesde = fechaAlerta
            )
            verificaciones += resultado.contenido.filter { it.fechaHora > fechaAlerta }
            totalPaginas = resultado.totalPaginas
            pagina++
        } while (pagina < totalPaginas)
        return verificaciones
    }

    suspend fun obtenerReporteServidor(
        granjaId: Long? = null,
        puntoId: Long? = null,
        fechaDesde: String? = null,
        fechaHasta: String? = null
    ) = medicionesApi.obtenerReporte(granjaId, puntoId, fechaDesde, fechaHasta)

    suspend fun descargarReporteServidor(
        excel: Boolean,
        granjaId: Long? = null,
        puntoId: Long? = null,
        fechaDesde: String? = null,
        fechaHasta: String? = null
    ): ByteArray {
        val respuesta = if (excel) {
            medicionesApi.descargarReporteExcel(granjaId, puntoId, fechaDesde, fechaHasta)
        } else {
            medicionesApi.descargarReportePdf(granjaId, puntoId, fechaDesde, fechaHasta)
        }
        return respuesta.bytes()
    }

    suspend fun agregarMedicion(medicion: Medicion): Long = medicionDao.insertar(medicion)

    suspend fun actualizarMedicionPendiente(usuarioId: Long, medicion: Medicion): Boolean =
        medicionDao.actualizarPendiente(
            id = medicion.id,
            usuarioId = usuarioId,
            puntoId = medicion.puntoId,
            fechaHora = medicion.fechaHora,
            cloroLibre = medicion.cloroLibre,
            ph = medicion.ph,
            temperatura = medicion.temperatura,
            turbidez = medicion.turbidez,
            estado = medicion.estado.name,
            observaciones = medicion.observaciones,
            evidenciaUri = medicion.evidenciaUri
        ) > 0

    suspend fun sincronizarMediciones(usuarioId: Long): ResultadoSincronizacion {
        val pendientes = medicionDao.obtenerPendientes(usuarioId)
        if (pendientes.isEmpty()) {
            val pendientesTotales = medicionDao.contarPendientes()
            val mensaje = if (pendientesTotales == 0) {
                "No hay mediciones pendientes."
            } else {
                "Hay mediciones pendientes de otra sesión o anteriores a la integración; no se enviaron con esta cuenta."
            }
            return ResultadoSincronizacion(0, mensaje, pendientesTotales == 0)
        }

        var enviadas = 0
        for (medicion in pendientes) {
            try {
                val respuesta = medicionesApi.crearMedicion(medicion.toCrearMedicionRequest())
                medicion.evidenciaUri?.let { evidencia ->
                    subirEvidenciaPendiente(respuesta.id, evidencia)
                }
                medicionDao.marcarSincronizada(medicion.id, usuarioId, respuesta.id)
                enviadas++
            } catch (error: HttpException) {
                val mensaje = if (error.code() == 400) {
                    "Datos inválidos (HTTP 400): ${mensajeServidor(error)}. Corrige la medición pendiente."
                } else {
                    "El servidor respondió HTTP ${error.code()}: ${mensajeServidor(error)}"
                }
                return ResultadoSincronizacion(
                    enviadas,
                    mensaje,
                    false
                )
            } catch (_: IOException) {
                return ResultadoSincronizacion(
                    enviadas,
                    "Problema de conexión: no se pudo contactar con Mediciones. La medición pendiente se conservó en el teléfono.",
                    false
                )
            }
        }

        return ResultadoSincronizacion(
            enviadas,
            "Sincronización completada: $enviadas medición(es) enviadas.",
            true
        )
    }

    suspend fun cargarMedicionesDesdeServidor(
        usuarioId: Long,
        nombreUsuario: String
    ): ResultadoSincronizacion {
        var guardadas = 0
        var pagina = 0
        try {
            do {
                val resultado = medicionesApi.listarMediciones(pagina, 100)
                resultado.contenido.forEach { respuesta ->
                    guardarMedicionServidorEnCache(respuesta, usuarioId, nombreUsuario)
                    guardadas++
                }
                pagina++
            } while (pagina < resultado.totalPaginas)
        } catch (error: HttpException) {
            return ResultadoSincronizacion(
                guardadas,
                "No se pudieron cargar las mediciones del servidor (HTTP ${error.code()}): ${mensajeServidor(error)}",
                false
            )
        } catch (_: IOException) {
            return ResultadoSincronizacion(
                guardadas,
                "No se pudo conectar con Mediciones. Se mantienen los datos guardados en el teléfono.",
                false
            )
        }
        return ResultadoSincronizacion(guardadas, "Mediciones actualizadas desde el servidor.", true)
    }

    private fun mensajeServidor(error: HttpException): String {
        val cuerpo = try {
            error.response()?.errorBody()?.string()
        } catch (_: IOException) {
            null
        }
        if (cuerpo.isNullOrBlank()) return "El servidor rechazó la solicitud."

        return try {
            val respuesta = JSONObject(cuerpo)
            val mensaje = respuesta.optString("mensaje")
                .takeIf { it.isNotBlank() && it != "null" }
                ?: "El servidor rechazó la solicitud."
            val campos = respuesta.optJSONObject("campos")
            val detalles = mutableListOf<String>()
            if (campos != null) {
                val claves = campos.keys()
                while (claves.hasNext()) {
                    val campo = claves.next()
                    val detalle = campos.optString(campo)
                        .takeIf { it.isNotBlank() && it != "null" }
                    if (detalle != null) detalles += "$campo: $detalle"
                }
            }
            if (detalles.isEmpty()) mensaje else "$mensaje. Campos: ${detalles.joinToString("; ")}"
        } catch (_: JSONException) {
            "El servidor rechazó la solicitud."
        }
    }

    private suspend fun subirEvidenciaPendiente(medicionId: Long, evidenciaUri: String) {
        subirEvidencia(medicionId, evidenciaUri)
    }

    private suspend fun subirEvidencia(medicionId: Long, evidenciaUri: String): String {
        val uri = Uri.parse(evidenciaUri)
        val entrada = context.contentResolver.openInputStream(uri)
            ?: throw IOException("No se pudo abrir la nueva evidencia fotográfica.")
        val nombre = uri.lastPathSegment?.substringAfterLast('/') ?: "evidencia.jpg"
        val extension = nombre.substringAfterLast('.', "jpg")
        val bytes = entrada.use { it.readBytes() }
        val tipo = (context.contentResolver.getType(uri)
            ?: when (extension.lowercase()) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }).toMediaTypeOrNull()
        val cuerpo = bytes.toRequestBody(tipo)
        val parte = MultipartBody.Part.createFormData(
            "archivo",
            "evidencia-$medicionId.$extension",
            cuerpo
        )
        return medicionesApi.subirEvidencia(medicionId, parte)["evidenciaUri"]
            ?: throw IOException("El servidor no confirmó la carga de la evidencia.")
    }

    private suspend fun guardarMedicionServidorEnCache(
        respuesta: com.example.medicioncloro.data.remote.MedicionApiResponse,
        usuarioId: Long,
        nombreUsuario: String
    ) {
        val existente = medicionDao.buscarPorIdServidor(respuesta.id)
        medicionDao.guardarDesdeServidor(
            respuesta.toLocalMedicion(
                localId = existente?.id ?: 0,
                clientRequestId = existente?.clientRequestId,
                usuarioActualId = usuarioId,
                nombreUsuarioActual = nombreUsuario
            )
        )
    }
}

class EvidenciaUploadException(cause: Throwable) : IOException(cause)

data class ResultadoSincronizacion(
    val cantidad: Int,
    val mensaje: String,
    val exitoso: Boolean
)