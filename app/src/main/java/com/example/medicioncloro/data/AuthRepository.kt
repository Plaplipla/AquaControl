package com.example.medicioncloro.data

import com.example.medicioncloro.data.remote.LoginRequest
import com.example.medicioncloro.data.remote.CambiarPasswordRequest
import com.example.medicioncloro.data.remote.PerfilUpdateRequest
import com.example.medicioncloro.data.remote.SessionTokenStore
import com.example.medicioncloro.data.remote.UsuarioCreateRequest
import com.example.medicioncloro.data.remote.UsuarioResponse
import com.example.medicioncloro.data.remote.UsuarioUpdateRequest
import com.example.medicioncloro.data.remote.UsuariosApi
import com.example.medicioncloro.model.Rol
import com.example.medicioncloro.model.Usuario
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject
import retrofit2.HttpException

class ApiException(
    val statusCode: Int,
    message: String,
    cause: Throwable
) : RuntimeException(message, cause)

data class AuthSession(
    val accessToken: String,
    val usuario: Usuario
)

class AuthRepository(private val api: UsuariosApi) {
    suspend fun iniciarSesion(correo: String, contrasena: String): AuthSession {
        val respuesta = try {
            api.iniciarSesion(LoginRequest(correo.trim(), contrasena))
        } catch (error: HttpException) {
            throw apiException(error)
        }

        val usuario = respuesta.usuario.toUsuario()
        SessionTokenStore.save(respuesta.accessToken)
        return AuthSession(respuesta.accessToken, usuario)
    }

    suspend fun obtenerSesion(): Usuario = ejecutarApi {
        api.obtenerSesion().toUsuario()
    }

    suspend fun obtenerPerfil(): Usuario = ejecutarApi {
        api.obtenerPerfil().toUsuario()
    }

    suspend fun actualizarPerfil(nombre: String, correo: String): Usuario = ejecutarApi {
        api.actualizarPerfil(PerfilUpdateRequest(nombre.trim(), correo.trim())).toUsuario()
    }

    suspend fun cambiarContrasena(contrasenaActual: String, nuevaContrasena: String) = ejecutarApi {
        api.cambiarContrasena(CambiarPasswordRequest(contrasenaActual, nuevaContrasena))
    }

    suspend fun listarUsuarios(): List<UsuarioResponse> = ejecutarApi {
        api.listarUsuarios()
    }

    suspend fun obtenerUsuario(id: Long): UsuarioResponse = ejecutarApi {
        api.obtenerUsuario(id)
    }

    suspend fun crearUsuario(solicitud: UsuarioCreateRequest): UsuarioResponse = ejecutarApi {
        api.crearUsuario(solicitud)
    }

    suspend fun actualizarUsuario(id: Long, solicitud: UsuarioUpdateRequest): UsuarioResponse = ejecutarApi {
        api.actualizarUsuario(id, solicitud)
    }

    suspend fun desactivarUsuario(id: Long) = ejecutarApi {
        api.desactivarUsuario(id)
    }

    fun cerrarSesion() {
        SessionTokenStore.clear()
    }

    private suspend fun <T> ejecutarApi(request: suspend () -> T): T {
        return try {
            request()
        } catch (error: HttpException) {
            throw apiException(error)
        }
    }

    private fun apiException(error: HttpException): ApiException {
        val cuerpo = try {
            error.response()?.errorBody()?.string()
        } catch (_: IOException) {
            null
        }
        val mensajeServidor = try {
            cuerpo?.let { JSONObject(it).optString("mensaje") }
        } catch (_: JSONException) {
            null
        }
        val mensaje = mensajeServidor?.takeIf { it.isNotBlank() && it != "null" }
            ?: "El servidor rechazó la solicitud (HTTP ${error.code()})"
        return ApiException(error.code(), mensaje, error)
    }
}

private fun UsuarioResponse.toUsuario(): Usuario = Usuario(
    id = id,
    nombre = nombre,
    correo = correo,
    rol = Rol.valueOf(rol),
    granjasAsignadas = granjaIds,
    puntosAsignados = puntoIds
)
