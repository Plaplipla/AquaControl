package com.example.medicioncloro.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.medicioncloro.data.ApiException
import com.example.medicioncloro.data.AuthRepository
import com.example.medicioncloro.data.MedicionRepository
import com.example.medicioncloro.data.remote.GranjaApiResponse
import com.example.medicioncloro.data.remote.PuntoApiResponse
import com.example.medicioncloro.data.remote.UsuarioCreateRequest
import com.example.medicioncloro.data.remote.UsuarioResponse
import com.example.medicioncloro.data.remote.UsuarioUpdateRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class UsuariosAdminUiState(
    val usuarios: List<UsuarioResponse> = emptyList(),
    val granjas: List<GranjaApiResponse> = emptyList(),
    val puntos: List<PuntoApiResponse> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
)

class UsuariosAdminViewModel(
    private val authRepository: AuthRepository,
    private val medicionRepository: MedicionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(UsuariosAdminUiState())
    val state = _state.asStateFlow()

    fun cargarCatalogos() {
        viewModelScope.launch {
            try {
                val granjas = medicionRepository.obtenerGranjasServidor()
                val puntos = medicionRepository.obtenerPuntosServidor()
                _state.update { it.copy(granjas = granjas, puntos = puntos) }
            } catch (error: retrofit2.HttpException) {
                _state.update { it.copy(error = "No se pudo cargar el catálogo (HTTP ${error.code()}).") }
            } catch (_: IOException) {
                _state.update { it.copy(error = "No se pudo conectar con el catálogo de Mediciones.") }
            }
        }
    }

    fun cargarUsuarios() {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val usuarios = authRepository.listarUsuarios()
                _state.update { it.copy(usuarios = usuarios, isLoading = false) }
            } catch (error: ApiException) {
                _state.update { it.copy(isLoading = false, error = error.message) }
            } catch (_: IOException) {
                _state.update {
                    it.copy(isLoading = false, error = "No se pudo conectar con el servidor.")
                }
            }
        }
    }

    fun guardarUsuario(id: Long?, solicitud: UsuarioCreateRequest, activo: Boolean = true) {
        if (_state.value.isSaving) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null, mensaje = null) }
            try {
                if (id == null) {
                    authRepository.crearUsuario(solicitud)
                } else {
                    authRepository.actualizarUsuario(
                        id,
                        UsuarioUpdateRequest(
                            nombre = solicitud.nombre,
                            correo = solicitud.correo,
                            contrasena = solicitud.contrasena.takeIf(String::isNotBlank),
                            rol = solicitud.rol,
                            activo = activo,
                            granjaIds = solicitud.granjaIds,
                            puntoIds = solicitud.puntoIds
                        )
                    )
                }
                _state.update {
                    it.copy(
                        isSaving = false,
                        mensaje = if (id == null) "Usuario creado." else "Usuario actualizado."
                    )
                }
                cargarUsuarios()
            } catch (error: ApiException) {
                _state.update { it.copy(isSaving = false, error = error.message) }
            } catch (_: IOException) {
                _state.update {
                    it.copy(isSaving = false, error = "No se pudo conectar con el servidor.")
                }
            }
        }
    }

    fun desactivarUsuario(id: Long) {
        if (_state.value.isSaving) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null, mensaje = null) }
            try {
                authRepository.desactivarUsuario(id)
                _state.update { it.copy(isSaving = false, mensaje = "Usuario desactivado.") }
                cargarUsuarios()
            } catch (error: ApiException) {
                _state.update { it.copy(isSaving = false, error = error.message) }
            } catch (_: IOException) {
                _state.update {
                    it.copy(isSaving = false, error = "No se pudo conectar con el servidor.")
                }
            }
        }
    }

    fun limpiarMensajes() {
        _state.update { it.copy(error = null, mensaje = null) }
    }
}
