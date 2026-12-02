package com.example.medicioncloro

import com.example.medicioncloro.data.ClimaRepository
import com.example.medicioncloro.data.remote.ClimaApi
import com.example.medicioncloro.data.remote.GranjasApi
import com.example.medicioncloro.model.descripcionClima
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ClimaApiTest {

    @Test
    fun consultaElClimaConLasCoordenadasDeLaGranja() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "latitude": -33.6843,
                      "longitude": -71.2161,
                      "current": {
                        "temperature_2m": 18.5,
                        "relative_humidity_2m": 72,
                        "weather_code": 2,
                        "time": "2026-12-02T12:00"
                      }
                    }
                    """.trimIndent()
                )
        )
        server.start()

        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ClimaApi::class.java)

            val respuesta = api.climaActual(-33.6843, -71.2161)
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/v1/forecast", request.requestUrl?.encodedPath)
            assertEquals("-33.6843", request.requestUrl?.queryParameter("latitude"))
            assertEquals("-71.2161", request.requestUrl?.queryParameter("longitude"))
            assertEquals(
                "temperature_2m,relative_humidity_2m,weather_code",
                request.requestUrl?.queryParameter("current")
            )
            assertEquals("auto", request.requestUrl?.queryParameter("timezone"))
            assertEquals(18.5, respuesta.actual?.temperatura ?: 0.0, 0.0)
            assertEquals(72, respuesta.actual?.humedad ?: 0)
            assertEquals(2, respuesta.actual?.codigoClima ?: 0)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun leeLasCoordenadasDeLaGranjaEnElMicroservicio() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    [{
                      "id": 1,
                      "codigo": "G1",
                      "nombre": "Granja El Roble",
                      "ubicacion": "Melipilla",
                      "latitud": -33.684300,
                      "longitud": -71.216100
                    }]
                    """.trimIndent()
                )
        )
        server.start()

        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GranjasApi::class.java)

            val granjas = api.listarGranjas()
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/api/v1/granjas", request.path)
            assertEquals(1, granjas.size)
            assertEquals(1L, granjas.first().id)
            assertEquals("G1", granjas.first().codigo)
            assertEquals(-33.6843, granjas.first().latitud ?: 0.0, 0.0)
            assertEquals(-71.2161, granjas.first().longitud ?: 0.0, 0.0)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun cacheaLasCoordenadasYTraduceElClimaDeLaGranja() = runBlocking {
        val granjasServer = MockWebServer()
        val climaServer = MockWebServer()
        granjasServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    [{
                      "id": 1,
                      "codigo": "G1",
                      "nombre": "Granja El Roble",
                      "ubicacion": "Melipilla",
                      "latitud": -33.684300,
                      "longitud": -71.216100
                    }]
                    """.trimIndent()
                )
        )
        repeat(2) {
            climaServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .addHeader("Content-Type", "application/json")
                    .setBody(
                        """
                        {
                          "latitude": -33.6843,
                          "longitude": -71.2161,
                          "current": {
                            "temperature_2m": 18.5,
                            "relative_humidity_2m": 72,
                            "weather_code": 2,
                            "time": "2026-12-02T12:00"
                          }
                        }
                        """.trimIndent()
                    )
            )
        }
        granjasServer.start()
        climaServer.start()

        try {
            val repository = ClimaRepository(
                granjasApi = Retrofit.Builder()
                    .baseUrl(granjasServer.url("/"))
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(GranjasApi::class.java),
                climaApi = Retrofit.Builder()
                    .baseUrl(climaServer.url("/"))
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ClimaApi::class.java)
            )

            val primera = repository.climaDeGranja(1)
            val segunda = repository.climaDeGranja(1)

            assertEquals(1, granjasServer.requestCount)
            assertEquals(2, climaServer.requestCount)
            assertEquals(18.5, primera.temperatura, 0.0)
            assertEquals(72, primera.humedad)
            assertEquals("Parcialmente nublado", primera.descripcion)
            assertEquals(primera, segunda)
        } finally {
            granjasServer.shutdown()
            climaServer.shutdown()
        }
    }

    @Test
    fun avisaCuandoLaGranjaNoEstaEnElCatalogo() = runBlocking {
        val granjasServer = MockWebServer()
        granjasServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody("[]")
        )
        granjasServer.start()

        try {
            val repository = ClimaRepository(
                granjasApi = Retrofit.Builder()
                    .baseUrl(granjasServer.url("/"))
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(GranjasApi::class.java),
                climaApi = Retrofit.Builder()
                    .baseUrl("http://localhost/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ClimaApi::class.java)
            )

            val error = runCatching { repository.climaDeGranja(99) }.exceptionOrNull()

            assertTrue(error is IllegalStateException)
            assertTrue(error?.message?.contains("no existe") == true)
        } finally {
            granjasServer.shutdown()
        }
    }

    @Test
    fun traduceLosCodigosWmoDeOpenMeteoATextoEnEspanol() {
        assertEquals("Despejado", descripcionClima(0))
        assertEquals("Parcialmente nublado", descripcionClima(2))
        assertEquals("Niebla", descripcionClima(45))
        assertEquals("Lluvia", descripcionClima(63))
        assertEquals("Tormenta eléctrica", descripcionClima(95))
        assertEquals("Sin datos", descripcionClima(-1))
    }
}
