package com.example.medicioncloro.data.remote

import com.example.medicioncloro.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(ApiAuthInterceptor(SessionTokenStore))
            .build()
    }

    val usuariosApi: UsuariosApi by lazy {
        crearRetrofit(BuildConfig.AQUACONTROL_API_BASE_URL)
            .create(UsuariosApi::class.java)
    }

    val medicionesApi: MedicionesApi by lazy {
        crearRetrofit(BuildConfig.AQUACONTROL_MEDICIONES_API_BASE_URL)
            .create(MedicionesApi::class.java)
    }

    val granjasApi: GranjasApi by lazy {
        crearRetrofit(BuildConfig.AQUACONTROL_API_BASE_URL)
            .create(GranjasApi::class.java)
    }

    // API externa Open-Meteo: sin interceptor, para no enviar el token a terceros.
    val climaApi: ClimaApi by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.AQUACONTROL_CLIMA_API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApi::class.java)
    }

    private fun crearRetrofit(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
}
