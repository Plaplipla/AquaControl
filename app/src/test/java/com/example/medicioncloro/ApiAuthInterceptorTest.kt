package com.example.medicioncloro

import com.example.medicioncloro.data.remote.AccessTokenProvider
import com.example.medicioncloro.data.remote.ApiAuthInterceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiAuthInterceptorTest {

    @Test
    fun agregaElTokenActualALasRutasProtegidasPeroNoAlLogin() {
        val server = MockWebServer()
        val tokenProvider = MutableTokenProvider()
        val client = OkHttpClient.Builder()
            .addInterceptor(ApiAuthInterceptor(tokenProvider))
            .build()

        try {
            server.enqueue(MockResponse().setResponseCode(200))
            server.enqueue(MockResponse().setResponseCode(200))
            server.enqueue(MockResponse().setResponseCode(200))
            server.enqueue(MockResponse().setResponseCode(200))
            server.start()

            ejecutar(client, server, "/api/v1/usuarios/me")
            assertNull(server.takeRequest().getHeader("Authorization"))

            tokenProvider.token = "jwt-de-prueba"
            ejecutar(client, server, "/api/v1/usuarios/me")
            assertEquals("Bearer jwt-de-prueba", server.takeRequest().getHeader("Authorization"))

            ejecutar(client, server, "/api/v1/mediciones")
            assertEquals("Bearer jwt-de-prueba", server.takeRequest().getHeader("Authorization"))

            ejecutar(client, server, "/api/v1/auth/login", post = true)
            assertNull(server.takeRequest().getHeader("Authorization"))
        } finally {
            server.shutdown()
        }
    }

    private fun ejecutar(
        client: OkHttpClient,
        server: MockWebServer,
        path: String,
        post: Boolean = false
    ) {
        val builder = Request.Builder().url(server.url(path))
        if (post) {
            builder.post("{}".toRequestBody("application/json".toMediaType()))
        }
        client.newCall(builder.build()).execute().use { response ->
            assertEquals(200, response.code)
        }
    }

    private class MutableTokenProvider : AccessTokenProvider {
        var token: String? = null
        override fun accessToken(): String? = token
    }
}
