package com.example.medicioncloro.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.medicioncloro.data.ApiException
import com.example.medicioncloro.data.AuthRepository
import com.example.medicioncloro.data.PreferenciasRepository
import com.example.medicioncloro.model.Usuario
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.IOException

class SessionViewModel(
    private val prefs: PreferenciasRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    private val _accessToken = MutableStateFlow<String?>(null)
    val accessToken: StateFlow<String?> = _accessToken.asStateFlow()

    private val _errorLogin = MutableStateFlow<String?>(null)
    val errorLogin: StateFlow<String?> = _errorLogin.asStateFlow()

    private val _isLoggingIn = MutableStateFlow(false)
    val isLoggingIn: StateFlow<Boolean> = _isLoggingIn.asStateFlow()

    private val _isUpdatingProfile = MutableStateFlow(false)
    val isUpdatingProfile: StateFlow<Boolean> = _isUpdatingProfile.asStateFlow()

    private val _profileMessage = MutableStateFlow<String?>(null)
    val profileMessage: StateFlow<String?> = _profileMessage.asStateFlow()

    private val _isChangingPassword = MutableStateFlow(false)
    val isChangingPassword: StateFlow<Boolean> = _isChangingPassword.asStateFlow()

    private val _passwordMessage = MutableStateFlow<String?>(null)
    val passwordMessage: StateFlow<String?> = _passwordMessage.asStateFlow()

    val notifActivas: StateFlow<Boolean> = prefs.notifActivas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun login(correo: String, password: String) {
        if (_isLoggingIn.value) return
        viewModelScope.launch {
            _isLoggingIn.value = true
            _errorLogin.value = null
            _passwordMessage.value = null
            try {
                val sesion = authRepository.iniciarSesion(correo, password)
                _accessToken.value = sesion.accessToken
                _usuario.value = sesion.usuario
            } catch (error: ApiException) {
                _errorLogin.value = error.message ?: "No se pudo iniciar sesión"
            } catch (_: IOException) {
                _errorLogin.value = "No se pudo conectar con el servidor. Verifica que esté activo."
            } finally {
                _isLoggingIn.value = false
            }
        }
    }

    fun limpiarError() {
        _errorLogin.value = null
    }

    fun cargarPerfil() {
        if (_isUpdatingProfile.value) return
        viewModelScope.launch {
            _isUpdatingProfile.value = true
            _profileMessage.value = null
            try {
                _usuario.value = authRepository.obtenerSesion()
            } catch (error: ApiException) {
                _profileMessage.value = error.message
                if (error.statusCode == 401) logout()
            } catch (_: IOException) {
                _profileMessage.value = "No se pudo conectar con el servidor."
            } finally {
                _isUpdatingProfile.value = false
            }
        }
    }

    fun actualizarPerfil(nombre: String, correo: String) {
        if (_isUpdatingProfile.value) return
        viewModelScope.launch {
            _isUpdatingProfile.value = true
            _profileMessage.value = null
            try {
                _usuario.value = authRepository.actualizarPerfil(nombre, correo)
                _profileMessage.value = "Perfil actualizado correctamente."
            } catch (error: ApiException) {
                _profileMessage.value = error.message
                if (error.statusCode == 401) logout()
            } catch (_: IOException) {
                _profileMessage.value = "No se pudo conectar con el servidor."
            } finally {
                _isUpdatingProfile.value = false
            }
        }
    }

    fun limpiarMensajePerfil() {
        _profileMessage.value = null
    }

    fun cambiarContrasena(actual: String, nueva: String, confirmacion: String) {
        if (_isChangingPassword.value) return
        val errorValidacion = when {
            actual.isBlank() -> "Ingresa la contraseña actual."
            nueva.length !in 8..72 -> "La nueva contraseña debe tener entre 8 y 72 caracteres."
            nueva == actual -> "La nueva contraseña debe ser diferente a la actual."
            nueva != confirmacion -> "Las nuevas contraseñas no coinciden."
            else -> null
        }
        if (errorValidacion != null) {
            _passwordMessage.value = errorValidacion
            return
        }

        viewModelScope.launch {
            _isChangingPassword.value = true
            _passwordMessage.value = null
            try {
                authRepository.cambiarContrasena(actual, nueva)
                _passwordMessage.value = "Contraseña actualizada correctamente."
            } catch (error: ApiException) {
                _passwordMessage.value = error.message
                if (error.statusCode == 401) logout()
            } catch (_: IOException) {
                _passwordMessage.value = "No se pudo conectar con el servidor."
            } finally {
                _isChangingPassword.value = false
            }
        }
    }

    fun limpiarMensajeContrasena() {
        _passwordMessage.value = null
    }

    fun setNotifActivas(v: Boolean) {
        viewModelScope.launch { prefs.guardarNotif(v) }
    }

    fun logout() {
        authRepository.cerrarSesion()
        _usuario.value = null
        _accessToken.value = null
        _passwordMessage.value = null
    }
}