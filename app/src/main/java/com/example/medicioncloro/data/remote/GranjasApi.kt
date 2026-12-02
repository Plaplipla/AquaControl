package com.example.medicioncloro.data.remote

import retrofit2.http.GET

/**
 * Catálogo de granjas del microservicio de Granjas y Puntos.
 *
 * A diferencia de [GranjaApiResponse] (que viene de Mediciones), esta
 * respuesta incluye las coordenadas que necesita la API externa de clima.
 */
data class GranjaUbicacionApiResponse(
    val id: Long,
    val codigo: String,
    val nombre: String,
    val latitud: Double? = null,
    val longitud: Double? = null
)

interface GranjasApi {

    @GET("api/v1/granjas")
    suspend fun listarGranjas(): List<GranjaUbicacionApiResponse>
}
