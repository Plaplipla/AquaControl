package com.example.medicioncloro

import com.example.medicioncloro.data.AuthRepository
import com.example.medicioncloro.data.remote.AuthResponse
import com.example.medicioncloro.data.remote.CambiarPasswordRequest
import com.example.medicioncloro.data.remote.LoginRequest
import com.example.medicioncloro.data.remote.PerfilUpdateRequest
import com.example.medicioncloro.data.remote.UsuarioResponse
import com.example.medicioncloro.data.remote.UsuarioCreateRequest
import com.example.medicioncloro.data.remote.UsuarioUpdateRequest
import com.example.medicioncloro.data.remote.SessionTokenStore
import com.example.medicioncloro.data.remote.UsuariosApi
import com.example.medicioncloro.model.Rol
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthRepositoryTest {

    @Test
    fun iniciarSesionMapeaLaRespuestaDelBackendAlUsuarioDeLaApp() = runBlocking {
        val api = object : UsuariosApi {
            override suspend fun iniciarSesion(solicitud: LoginRequest): AuthResponse {
                assertEquals("operario@empresa.cl", solicitud.correo)
                assertEquals("secreto", solicitud.contrasena)
                return AuthResponse(
                    accessToken = "jwt-de-prueba",
                    tokenType = "Bearer",
                    expiresAt = "2026-11-30T15:00:00Z",
                    usuario = UsuarioResponse(
                        id = 12L,
                        nombre = "Operario de prueba",
                        correo = "operario@empresa.cl",
                        rol = "OPERARIO",
                        activo = true,
                        granjaIds = listOf(2L, 5L)
                    )
                )
            }

            override suspend fun obtenerSesion() = error("No se esperaba obtener la sesión")
            override suspend fun obtenerPerfil() = error("No se esperaba obtener el perfil")
            override suspend fun actualizarPerfil(solicitud: PerfilUpdateRequest) =
                error("No se esperaba actualizar el perfil")
            override suspend fun cambiarContrasena(solicitud: CambiarPasswordRequest) {
                assertEquals("secreto-actual", solicitud.contrasenaActual)
                assertEquals("secreto-nuevo", solicitud.nuevaContrasena)
            }
            override suspend fun listarUsuarios() = error("No se esperaba listar usuarios")
            override suspend fun obtenerUsuario(id: Long) = error("No se esperaba obtener un usuario")
            override suspend fun crearUsuario(solicitud: UsuarioCreateRequest) =
                error("No se esperaba crear un usuario")
            override suspend fun actualizarUsuario(id: Long, solicitud: UsuarioUpdateRequest) =
                error("No se esperaba actualizar un usuario")
            override suspend fun desactivarUsuario(id: Long) =
                error("No se esperaba desactivar un usuario")
        }

        val repository = AuthRepository(api)
        val sesion = repository.iniciarSesion("operario@empresa.cl ", "secreto")

        assertEquals("jwt-de-prueba", sesion.accessToken)
        assertEquals(12L, sesion.usuario.id)
        assertEquals(Rol.OPERARIO, sesion.usuario.rol)
        assertEquals(listOf(2L, 5L), sesion.usuario.granjasAsignadas)
        assertEquals("jwt-de-prueba", SessionTokenStore.accessToken())
        repository.cambiarContrasena("secreto-actual", "secreto-nuevo")
        SessionTokenStore.clear()
    }
}
