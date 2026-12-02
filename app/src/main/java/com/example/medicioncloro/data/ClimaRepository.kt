package com.example.medicioncloro.data

import com.example.medicioncloro.data.remote.ClimaApi
import com.example.medicioncloro.data.remote.GranjasApi
import com.example.medicioncloro.model.Clima
import com.example.medicioncloro.model.descripcionClima
import java.io.IOException

/**
 * Consulta el clima actual de una granja con la API externa Open-Meteo.
 *
 * Las coordenadas se obtienen del microservicio de Granjas y Puntos y se
 * guardan en memoria para no repetir la llamada en cada consulta.
 *
 * Las operaciones lanzan excepciones de Retrofit ([retrofit2.HttpException]
 * o [IOException]); es quien llama quien decide el mensaje para la UI.
 */
class ClimaRepository(
    private val granjasApi: GranjasApi,
    private val climaApi: ClimaApi
) {

    private val ubicaciones = mutableMapOf<Long, UbicacionGranja>()

    suspend fun climaDeGranja(granjaId: Long): Clima {
        val ubicacion = ubicaciones.getOrPut(granjaId) {
            val granja = granjasApi.listarGranjas().firstOrNull { it.id == granjaId }
                ?: throw IllegalStateException("La granja #$granjaId no existe en el catálogo.")
            UbicacionGranja(granja.latitud, granja.longitud)
        }

        val latitud = ubicacion.latitud
            ?: throw IllegalStateException("La granja #$granjaId no tiene coordenadas registradas.")
        val longitud = ubicacion.longitud
            ?: throw IllegalStateException("La granja #$granjaId no tiene coordenadas registradas.")

        val respuesta = climaApi.climaActual(latitud, longitud)
        val actual = respuesta.actual
            ?: throw IOException("Open-Meteo no devolvió condiciones actuales.")

        return Clima(
            temperatura = actual.temperatura ?: 0.0,
            humedad = actual.humedad ?: 0,
            descripcion = descripcionClima(actual.codigoClima ?: -1)
        )
    }

    private data class UbicacionGranja(val latitud: Double?, val longitud: Double?)
}
