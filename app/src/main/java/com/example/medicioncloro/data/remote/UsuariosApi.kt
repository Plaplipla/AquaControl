package com.example.medicioncloro.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.POST

data class LoginRequest(
    val correo: String,
    val contrasena: String
)

data class PerfilUpdateRequest(
    val nombre: String,
    val correo: String
)

data class CambiarPasswordRequest(
    val contrasenaActual: String,
    val nuevaContrasena: String
)

data class UsuarioCreateRequest(
    val nombre: String,
    val correo: String,
    val contrasena: String,
    val rol: String,
    val granjaIds: List<Long>,
    val puntoIds: List<Long> = emptyList()
)

data class UsuarioUpdateRequest(
    val nombre: String,
    val correo: String,
    val contrasena: String?,
    val rol: String,
    val activo: Boolean,
    val granjaIds: List<Long>,
    val puntoIds: List<Long> = emptyList()
)

data class UsuarioResponse(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: String,
    val activo: Boolean,
    val granjaIds: List<Long>,
    val puntoIds: List<Long> = emptyList()
)

data class AuthResponse(
    val accessToken: String,
    val tokenType: String,
    val expiresAt: String,
    val usuario: UsuarioResponse
)

interface UsuariosApi {
    @POST("api/v1/auth/login")
    suspend fun iniciarSesion(@Body solicitud: LoginRequest): AuthResponse

    @GET("api/v1/auth/me")
    suspend fun obtenerSesion(): UsuarioResponse

    @GET("api/v1/usuarios/me")
    suspend fun obtenerPerfil(): UsuarioResponse

    @PUT("api/v1/usuarios/me")
    suspend fun actualizarPerfil(@Body solicitud: PerfilUpdateRequest): UsuarioResponse

    @PUT("api/v1/usuarios/me/password")
    suspend fun cambiarContrasena(@Body solicitud: CambiarPasswordRequest)

    @GET("api/v1/usuarios")
    suspend fun listarUsuarios(): List<UsuarioResponse>

    @GET("api/v1/usuarios/{id}")
    suspend fun obtenerUsuario(@Path("id") id: Long): UsuarioResponse

    @POST("api/v1/usuarios")
    suspend fun crearUsuario(@Body solicitud: UsuarioCreateRequest): UsuarioResponse

    @PUT("api/v1/usuarios/{id}")
    suspend fun actualizarUsuario(
        @Path("id") id: Long,
        @Body solicitud: UsuarioUpdateRequest
    ): UsuarioResponse

    @DELETE("api/v1/usuarios/{id}")
    suspend fun desactivarUsuario(@Path("id") id: Long)
}
