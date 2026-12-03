package com.example.medicioncloro

import com.example.medicioncloro.data.remote.AccessTokenProvider
import com.example.medicioncloro.data.remote.ApiAuthInterceptor
import com.example.medicioncloro.data.remote.ActualizarMedicionRequest
import com.example.medicioncloro.data.remote.CrearMedicionRequest
import com.example.medicioncloro.data.remote.MedicionesApi
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MedicionesApiTest {

    @Test
    fun listaMedicionesDesdeLaPaginaProtegidaDelServidor() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "contenido": [{
                        "id": 42,
                        "puntoId": 2,
                        "registradoPorUserId": 12,
                        "cloroLibre": 4.2,
                        "ph": 7.2,
                        "temperatura": 18.5,
                        "turbidez": 2.3,
                        "fechaHora": "2026-11-30T10:30:00",
                        "estado": "NORMAL",
                        "observaciones": "",
                        "evidenciaUri": null,
                        "creadoEn": "2026-11-30T13:30:00Z"
                      }],
                      "pagina": 0,
                      "tamano": 100,
                      "totalElementos": 1,
                      "totalPaginas": 1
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
                .create(MedicionesApi::class.java)

            val respuesta = api.listarMediciones(0, 100)
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/api/v1/mediciones?pagina=0&tamano=100", request.path)
            assertEquals(1, respuesta.contenido.size)
            assertEquals(42L, respuesta.contenido.first().id)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun registraLaMedicionConElTokenYLaClaveDeReintento() = runBlocking {
        val server = MockWebServer()
        val client = OkHttpClient.Builder()
            .addInterceptor(ApiAuthInterceptor(AccessTokenProvider { "jwt-mediciones" }))
            .build()
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": 42,
                      "puntoId": 2,
                      "registradoPorUserId": 12,
                      "cloroLibre": 4.2,
                      "ph": 7.2,
                      "temperatura": 18.5,
                      "turbidez": 2.3,
                      "fechaHora": "2026-11-30T10:30:00",
                      "estado": "NORMAL",
                      "observaciones": "Muestra A-2",
                      "evidenciaUri": null,
                      "creadoEn": "2026-11-30T13:30:00Z"
                    }
                    """.trimIndent()
                )
        )
        server.start()

        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(MedicionesApi::class.java)
            val solicitud = CrearMedicionRequest(
                puntoId = 2,
                cloroLibre = 4.2,
                ph = 7.2,
                temperatura = 18.5,
                turbidez = 2.3,
                fechaHora = "2026-11-30T10:30:00",
                observaciones = "Muestra A-2",
                evidenciaUri = null,
                clientRequestId = "d2719b4e-79f8-4a56-9b1d-7dc7bf62e123"
            )

            val respuesta = api.crearMedicion(solicitud)
            val request = server.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/api/v1/mediciones", request.path)
            assertEquals("Bearer jwt-mediciones", request.getHeader("Authorization"))
            assertEquals(42L, respuesta.id)
            assertEquals("NORMAL", respuesta.estado)
            val cuerpo = request.body.readUtf8()
            assertTrue(cuerpo.contains("\"clientRequestId\""))
            assertTrue(cuerpo.contains("2026-11-30T10:30:00"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun corrigeUnaMedicionYEnvíaLosCamposOpcionalesNulos() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": 42,
                      "puntoId": 2,
                      "registradoPorUserId": 12,
                      "cloroLibre": 4.2,
                      "ph": 7.2,
                      "temperatura": null,
                      "turbidez": null,
                      "fechaHora": "2026-11-30T10:30:00",
                      "estado": "NORMAL",
                      "observaciones": "Corrección",
                      "evidenciaUri": null,
                      "creadoEn": "2026-11-30T13:30:00Z"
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
                .create(MedicionesApi::class.java)
            val respuesta = api.actualizarMedicion(
                42,
                ActualizarMedicionRequest(4.2, 7.2, null, null, "Corrección")
            )
            val request = server.takeRequest()

            assertEquals("PUT", request.method)
            assertEquals("/api/v1/mediciones/42", request.path)
            assertFalse(request.body.readUtf8().contains("\"temperatura\""))
            assertNull(respuesta.temperatura)
            assertNull(respuesta.turbidez)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun obtieneElHistorialDeCorreccionesConValoresYResponsable() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    [{
                      "id": 3,
                      "medicionId": 42,
                      "corregidoPorUserId": 20,
                      "corregidoEn": "2026-11-30T13:45:00Z",
                      "cloroLibreAnterior": 2.5,
                      "cloroLibreNuevo": 4.2,
                      "phAnterior": 6.8,
                      "phNuevo": 7.2,
                      "temperaturaAnterior": 18.5,
                      "temperaturaNueva": null,
                      "turbidezAnterior": 2.3,
                      "turbidezNueva": null,
                      "estadoAnterior": "CRITICO",
                      "estadoNuevo": "NORMAL",
                      "observacionesAnteriores": "Inicial",
                      "observacionesNuevas": "Corregida"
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
                .create(MedicionesApi::class.java)

            val correcciones = api.obtenerHistorialCorrecciones(42)
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/api/v1/mediciones/42/historial-correcciones", request.path)
            assertEquals(20L, correcciones.single().corregidoPorUserId)
            assertEquals("2026-11-30T13:45:00Z", correcciones.single().corregidoEn)
            assertEquals(2.5, correcciones.single().cloroLibreAnterior, 0.0)
            assertEquals(4.2, correcciones.single().cloroLibreNuevo, 0.0)
            assertNull(correcciones.single().temperaturaNueva)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun descargaLaFotoDeEvidenciaDeUnaMedicion() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "image/jpeg")
                .setBody("foto")
        )
        server.start()

        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(MedicionesApi::class.java)

            assertEquals("foto", api.descargarEvidencia(42).string())
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/api/v1/mediciones/42/evidencia", request.path)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun obtieneReporteFiltradoDesdeMediciones() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "fechaDesde": null,
                      "fechaHasta": null,
                      "granjaId": 1,
                      "puntoId": null,
                      "totalMediciones": 2,
                      "promedioCloroLibre": 4.1,
                      "minimoCloroLibre": 3.8,
                      "maximoCloroLibre": 4.4,
                      "promedioPh": 7.2,
                      "promedioTemperatura": 18.5,
                      "promedioTurbidez": 2.3,
                      "medicionesPorEstado": {"NORMAL": 2},
                      "comparacionPorPunto": [],
                      "alertasAbiertas": 0,
                      "alertasCerradas": 1,
                      "accionesCorrectivas": 1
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
                .create(MedicionesApi::class.java)

            val reporte = api.obtenerReporte(granjaId = 1)
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertTrue(request.path!!.startsWith("/api/v1/mediciones/reporte?granjaId=1"))
            assertEquals(2L, reporte.totalMediciones)
            assertEquals(1L, reporte.accionesCorrectivas)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun interpretaElCatalogoRealDePuntosDelBackend() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    [{
                      "id": 31,
                      "granjaId": 7,
                      "granja": "Granja Norte",
                      "codigo": "GN-P01",
                      "ubicacion": "Bebedero principal",
                      "galpon": "Galpón 1",
                      "tipo": "BEBEDERO"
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
                .create(MedicionesApi::class.java)

            val puntos = api.listarPuntos()
            val request = server.takeRequest()

            assertEquals("/api/v1/catalogo/puntos", request.path)
            assertEquals(31L, puntos.single().id)
            assertEquals("Bebedero principal", puntos.single().ubicacion)
            assertEquals("Galpón 1", puntos.single().galpon)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun interpretaGranjasConElContratoDelServicioDeMediciones() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    [{
                      "id": 7,
                      "codigo": "GN",
                      "nombre": "Granja Norte"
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
                .create(MedicionesApi::class.java)

            val granjas = api.listarGranjas()
            val request = server.takeRequest()

            assertEquals("/api/v1/catalogo/granjas", request.path)
            assertEquals(7L, granjas.single().id)
            assertEquals("GN", granjas.single().codigo)
            assertEquals("Granja Norte", granjas.single().nombre)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun iniciaLaRevisionDeUnaAlertaEnElServicio() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": 9,
                      "medicionId": 42,
                      "puntoId": 2,
                      "registradaPorUserId": 12,
                      "severidad": "ADVERTENCIA",
                      "tipo": "CLORO_INSUFICIENTE",
                      "estado": "EN_PROCESO",
                      "fechaHora": "2026-11-30T10:30:00",
                      "acciones": [],
                      "cerradaPorUserId": null,
                      "medicionVerificacionId": null,
                      "cerradaEn": null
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
                .create(MedicionesApi::class.java)

            val respuesta = api.iniciarRevision(9)
            val request = server.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/api/v1/alertas/9/iniciar-revision", request.path)
            assertEquals("EN_PROCESO", respuesta.estado)
        } finally {
            server.shutdown()
        }
    }
}
