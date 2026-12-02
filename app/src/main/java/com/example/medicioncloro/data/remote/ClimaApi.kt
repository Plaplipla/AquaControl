package com.example.medicioncloro.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API externa Open-Meteo: clima actual sin clave de API.
 * Base URL: https://api.open-meteo.com/
 */
data class ClimaApiResponse(
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("current")
    val actual: ClimaActualApiResponse? = null
)

data class ClimaActualApiResponse(
    @SerializedName("temperature_2m")
    val temperatura: Double? = null,
    @SerializedName("relative_humidity_2m")
    val humedad: Int? = null,
    @SerializedName("weather_code")
    val codigoClima: Int? = null,
    val time: String? = null
)

interface ClimaApi {

    @GET("v1/forecast")
    suspend fun climaActual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") actual: String = "temperature_2m,relative_humidity_2m,weather_code",
        @Query("timezone") zonaHoraria: String = "auto"
    ): ClimaApiResponse
}
