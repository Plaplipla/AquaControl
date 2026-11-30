package com.example.medicioncloro.data

import com.example.medicioncloro.model.formatearCloro
import com.example.medicioncloro.model.calcularEstado
import com.example.medicioncloro.data.remote.MedicionesApi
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
    private val alertaDao: AlertaDao,
    private val desviacionDao: DesviacionDao,
    private val medicionesApi: MedicionesApi,
    private val context: Context
) {
    fun observarMediciones(): Flow<List<Medicion>> = medicionDao.observarTodas()
    fun observarAlertas(): Flow<List<Alerta>> = alertaDao.observarTodas()
    fun observarDesviaciones(): Flow<List<Desviacion>> = desviacionDao.observarTodas()

    suspend fun obtenerGranjasServidor() = medicionesApi.listarGranjas()
    suspend fun obtenerPuntosServidor(granjaId: Long? = null) = medicionesApi.listarPuntos(granjaId)
    suspend fun obtenerAlertasServidor(
        granjaId: Long? = null,
        puntoId: Long? = null,
        estado: String? = null,
        fechaDesde: String? = null,
        fechaHasta: String? = null
    ) = medicionesApi.listarAlertas(granjaId, puntoId, estado, fechaDesde, fechaHasta)

    suspend fun agregarAccionCorrectiva(alertaId: Long, descripcion: String) =
        medicionesApi.agregarAccion(alertaId, AccionCorrectivaRequest(descripcion))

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

    /** Inserta medición y genera automáticamente alerta/desviación si es necesaria. */
    suspend fun agregarMedicion(medicion: Medicion, puntoNombre: String): Long {
        val id = medicionDao.insertar(medicion)

        // Si el estado es Advertencia o Crítico, creamos alerta y desviación
        if (medicion.estado != EstadoMedicion.NORMAL) {
            val tipo = if (medicion.cloroLibre < 3.0) "Cloro insuficiente" else "Cloro excesivo"

            alertaDao.insertar(
                Alerta(
                    medicionId = id.toInt(),
                    puntoNombre = puntoNombre,
                    mensaje = "$tipo: ${formatearCloro(medicion.cloroLibre)}",
                    fechaHora = medicion.fechaHora,
                    atendida = false
                )
            )

            desviacionDao.insertar(
                Desviacion(
                    medicionId = id.toInt(),
                    puntoNombre = puntoNombre,
                    descripcion = "$tipo (${formatearCloro(medicion.cloroLibre)})",
                    fechaDeteccion = medicion.fechaHora,
                    estado = "PENDIENTE"
                )
            )
        }
        return id
    }

    /** Actualiza la alerta y sincroniza automáticamente la desviación asociada a "EN_PROCESO". */
    suspend fun marcarAlertaAtendida(alerta: Alerta) {
        alertaDao.actualizar(alerta.copy(atendida = true))
        desviacionDao.actualizarEstadoPorMedicion(alerta.medicionId, "EN_PROCESO")
    }

    /** Actualiza una desviación sin generar una nueva medición (ej. de PENDIENTE a EN_PROCESO). */
    suspend fun actualizarDesviacion(desviacion: Desviacion) {
        desviacionDao.actualizar(desviacion)
    }

    /**
     * Resuelve la desviación creando una nueva medición de validación.
     * Ahora recibe también temperatura y turbidez.
     */
    suspend fun resolverDesviacionConMedicion(
        desviacion: Desviacion,
        nuevoCloro: Double,
        nuevoPh: Double,
        nuevaTemperatura: Double,
        nuevaTurbidez: Double,
        supervisorNombre: String,
        supervisorUserId: Long,
        puntoId: Int
    ) {
        // 1. Guardamos la nueva medición corregida
        val nuevaMedicion = Medicion(
            puntoId = puntoId,
            cloroLibre = nuevoCloro,
            ph = nuevoPh,
            temperatura = nuevaTemperatura,
            turbidez = nuevaTurbidez,
            fechaHora = fechaHoraActual(),
            estado = calcularEstado(nuevoCloro),
            observaciones = "Medición de resolución: ${desviacion.accionRegistrada}",
            registradoPor = supervisorNombre,
            registradoPorUserId = supervisorUserId,
            evidenciaUri = desviacion.evidenciaUri,
            sincronizado = false
        )
        medicionDao.insertar(nuevaMedicion)

        // 2. Actualizamos la desviación a RESUELTA
        desviacionDao.actualizar(desviacion.copy(estado = "RESUELTA"))

        // 3. ELIMINAMOS LA ALERTA de la base de datos
        alertaDao.eliminarPorMedicion(desviacion.medicionId)
    }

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
                return ResultadoSincronizacion(
                    enviadas,
                    "El servidor rechazó la sincronización (HTTP ${error.code()}): ${mensajeServidor(error)}",
                    false
                )
            } catch (_: IOException) {
                return ResultadoSincronizacion(
                    enviadas,
                    "No se pudo conectar con Mediciones. Los registros pendientes se conservaron en el teléfono.",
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
                    val existente = medicionDao.buscarPorIdServidor(respuesta.id)
                    medicionDao.guardarDesdeServidor(
                        respuesta.toLocalMedicion(
                            localId = existente?.id ?: 0,
                            clientRequestId = existente?.clientRequestId,
                            usuarioActualId = usuarioId,
                            nombreUsuarioActual = nombreUsuario
                        )
                    )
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

    /** Si la BD está vacía, inserta datos demo. */
    suspend fun seedIfEmpty() {
        if (medicionDao.contar() > 0) return
        val iniciales = listOf(
            Triple(1, 4.20, 7.2), Triple(2, 1.85, 6.8), Triple(3, 5.50, 8.2),
            Triple(4, 4.05, 7.0), Triple(5, 6.80, 7.4), Triple(6, 3.95, 7.1),
            Triple(7, 2.50, 6.9), Triple(8, 4.70, 7.3)
        )
        val puntosNombres = listOf(
            "Bebedero Galpón A-1", "Bebedero Galpón A-2", "Estanque Principal G1", "Línea Distribución G1",
            "Bebedero Galpón B-1", "Bebedero Galpón B-2", "Estanque Principal G2", "Línea Distribución G2"
        )
        iniciales.forEachIndexed { i, (puntoId, cloro, ph) ->
            val m = Medicion(
                puntoId = puntoId,
                cloroLibre = cloro,
                ph = ph,
                temperatura = 18.0 + i * 0.5,
                turbidez = 2.0 + i * 0.3,
                fechaHora = "2026-06-10 0${8 + i / 4}:${(30 + i * 15) % 60}",
                estado = calcularEstado(cloro),
                observaciones = "",
                registradoPor = "Pedro Ramírez",
                sincronizado = true // Los datos iniciales ya están "sincronizados"
            )
            agregarMedicion(m, puntosNombres[i])
        }
    }

    private fun mensajeServidor(error: HttpException): String {
        val cuerpo = try {
            error.response()?.errorBody()?.string()
        } catch (_: IOException) {
            null
        }
        return try {
            cuerpo?.let { JSONObject(it).optString("mensaje") }
                ?.takeIf { it.isNotBlank() && it != "null" }
                ?: "El servidor rechazó la solicitud."
        } catch (_: JSONException) {
            "El servidor rechazó la solicitud."
        }
    }

    private fun fechaHoraActual(): String =
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.ROOT)
            .format(java.util.Date())

    private suspend fun subirEvidenciaPendiente(medicionId: Long, evidenciaUri: String) {
        val uri = Uri.parse(evidenciaUri)
        val entrada = context.contentResolver.openInputStream(uri)
            ?: return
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
        medicionesApi.subirEvidencia(medicionId, parte)
    }
}

data class ResultadoSincronizacion(
    val cantidad: Int,
    val mensaje: String,
    val exitoso: Boolean
)