package com.example.medicioncloro.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
import retrofit2.http.Part
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Streaming

data class CrearMedicionRequest(
    val puntoId: Long,
    val cloroLibre: Double,
    val ph: Double,
    val temperatura: Double?,
    val turbidez: Double?,
    val fechaHora: String,
    val observaciones: String,
    val evidenciaUri: String?,
    val clientRequestId: String
)

data class ActualizarMedicionRequest(
    val cloroLibre: Double,
    val ph: Double,
    val temperatura: Double?,
    val turbidez: Double?,
    val observaciones: String
)

data class MedicionApiResponse(
    val id: Long,
    val puntoId: Long,
    val registradoPorUserId: Long,
    val cloroLibre: Double,
    val ph: Double,
    val temperatura: Double?,
    val turbidez: Double?,
    val fechaHora: String,
    val estado: String,
    val observaciones: String,
    val evidenciaUri: String?,
    val creadoEn: String
)

data class HistorialCorreccionApiResponse(
    val id: Long,
    val medicionId: Long,
    val corregidoPorUserId: Long,
    val corregidoEn: String,
    val cloroLibreAnterior: Double,
    val cloroLibreNuevo: Double,
    val phAnterior: Double,
    val phNuevo: Double,
    val temperaturaAnterior: Double?,
    val temperaturaNueva: Double?,
    val turbidezAnterior: Double?,
    val turbidezNueva: Double?,
    val estadoAnterior: String,
    val estadoNuevo: String,
    val observacionesAnteriores: String,
    val observacionesNuevas: String
)

data class PaginaMedicionesResponse(
    val contenido: List<MedicionApiResponse>,
    val pagina: Int,
    val tamano: Int,
    val totalElementos: Long,
    val totalPaginas: Int
)

data class GranjaApiResponse(
    val id: Long,
    val codigo: String,
    val nombre: String
)

data class PuntoApiResponse(
    val id: Long,
    val granjaId: Long,
    val granja: String,
    val codigo: String,
    val galpon: String?,
    val ubicacion: String?,
    val tipo: String
)

fun PuntoApiResponse.etiqueta(): String {
    val descripcion = ubicacion?.trim()?.takeIf {
        it.isNotEmpty() && !it.equals("null", ignoreCase = true)
    }
    return descripcion?.let { "$codigo · $it" } ?: codigo
}

data class ReportePuntoApiResponse(
    val puntoId: Long,
    val codigoPunto: String,
    val granjaId: Long?,
    val granja: String,
    val totalMediciones: Long,
    val promedioCloroLibre: Double,
    val minimoCloroLibre: Double,
    val maximoCloroLibre: Double
)

data class ReporteMedicionesApiResponse(
    val fechaDesde: String?,
    val fechaHasta: String?,
    val granjaId: Long?,
    val puntoId: Long?,
    val totalMediciones: Long,
    val promedioCloroLibre: Double,
    val minimoCloroLibre: Double,
    val maximoCloroLibre: Double,
    val promedioPh: Double,
    val promedioTemperatura: Double,
    val promedioTurbidez: Double,
    val medicionesPorEstado: Map<String, Long>,
    val comparacionPorPunto: List<ReportePuntoApiResponse>,
    val alertasAbiertas: Long,
    val alertasCerradas: Long,
    val accionesCorrectivas: Long
)

data class AccionCorrectivaApiResponse(
    val id: Long,
    val descripcion: String,
    val responsableUserId: Long,
    val registradaEn: String
)

fun etiquetaEstadoAlerta(estado: String): String = when (estado) {
    "ABIERTA" -> "No corregido"
    "EN_PROCESO" -> "En revisión"
    "CERRADA" -> "Corregido"
    else -> estado
}

data class AlertaApiResponse(
    val id: Long,
    val medicionId: Long,
    val puntoId: Long,
    val registradaPorUserId: Long,
    val severidad: String,
    val tipo: String,
    val estado: String,
    val fechaHora: String,
    val acciones: List<AccionCorrectivaApiResponse>,
    val cerradaPorUserId: Long?,
    val medicionVerificacionId: Long?,
    val cerradaEn: String?
)

data class AccionCorrectivaRequest(val descripcion: String)
data class CerrarAlertaRequest(val medicionVerificacionId: Long)

interface MedicionesApi {
    @POST("api/v1/mediciones")
    suspend fun crearMedicion(@Body solicitud: CrearMedicionRequest): MedicionApiResponse

    @GET("api/v1/mediciones")
    suspend fun listarMediciones(
        @Query("pagina") pagina: Int = 0,
        @Query("tamano") tamano: Int = 100,
        @Query("granjaId") granjaId: Long? = null,
        @Query("puntoId") puntoId: Long? = null,
        @Query("estado") estado: String? = null,
        @Query("fechaDesde") fechaDesde: String? = null,
        @Query("fechaHasta") fechaHasta: String? = null
    ): PaginaMedicionesResponse

    @GET("api/v1/mediciones/{id}")
    suspend fun obtenerMedicion(@Path("id") medicionId: Long): MedicionApiResponse

    @GET("api/v1/mediciones/{id}/historial-correcciones")
    suspend fun obtenerHistorialCorrecciones(
        @Path("id") medicionId: Long
    ): List<HistorialCorreccionApiResponse>

    @PUT("api/v1/mediciones/{id}")
    suspend fun actualizarMedicion(
        @Path("id") medicionId: Long,
        @Body solicitud: ActualizarMedicionRequest
    ): MedicionApiResponse

    @GET("api/v1/catalogo/granjas")
    suspend fun listarGranjas(): List<GranjaApiResponse>

    @GET("api/v1/catalogo/puntos")
    suspend fun listarPuntos(@Query("granjaId") granjaId: Long? = null): List<PuntoApiResponse>

    @GET("api/v1/alertas")
    suspend fun listarAlertas(
        @Query("granjaId") granjaId: Long? = null,
        @Query("puntoId") puntoId: Long? = null,
        @Query("estado") estado: String? = null,
        @Query("fechaDesde") fechaDesde: String? = null,
        @Query("fechaHasta") fechaHasta: String? = null
    ): List<AlertaApiResponse>

    @POST("api/v1/alertas/{id}/acciones")
    suspend fun agregarAccion(
        @Path("id") alertaId: Long,
        @Body solicitud: AccionCorrectivaRequest
    ): AlertaApiResponse

    @POST("api/v1/alertas/{id}/iniciar-revision")
    suspend fun iniciarRevision(@Path("id") alertaId: Long): AlertaApiResponse

    @POST("api/v1/alertas/{id}/cerrar")
    suspend fun cerrarAlerta(
        @Path("id") alertaId: Long,
        @Body solicitud: CerrarAlertaRequest
    ): AlertaApiResponse

    @GET("api/v1/mediciones/reporte")
    suspend fun obtenerReporte(
        @Query("granjaId") granjaId: Long? = null,
        @Query("puntoId") puntoId: Long? = null,
        @Query("fechaDesde") fechaDesde: String? = null,
        @Query("fechaHasta") fechaHasta: String? = null
    ): ReporteMedicionesApiResponse

    @GET("api/v1/mediciones/reporte/pdf")
    suspend fun descargarReportePdf(
        @Query("granjaId") granjaId: Long? = null,
        @Query("puntoId") puntoId: Long? = null,
        @Query("fechaDesde") fechaDesde: String? = null,
        @Query("fechaHasta") fechaHasta: String? = null
    ): ResponseBody

    @GET("api/v1/mediciones/reporte/excel")
    suspend fun descargarReporteExcel(
        @Query("granjaId") granjaId: Long? = null,
        @Query("puntoId") puntoId: Long? = null,
        @Query("fechaDesde") fechaDesde: String? = null,
        @Query("fechaHasta") fechaHasta: String? = null
    ): ResponseBody

    @Multipart
    @POST("api/v1/mediciones/{id}/evidencia")
    suspend fun subirEvidencia(
        @Path("id") medicionId: Long,
        @Part archivo: MultipartBody.Part
    ): Map<String, String>

    @Streaming
    @GET("api/v1/mediciones/{id}/evidencia")
    suspend fun descargarEvidencia(@Path("id") medicionId: Long): ResponseBody
}
