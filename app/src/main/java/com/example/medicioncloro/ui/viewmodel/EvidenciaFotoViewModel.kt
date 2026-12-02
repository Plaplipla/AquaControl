package com.example.medicioncloro.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.medicioncloro.data.EvidenciaFotoStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException

data class EvidenciaUiState(
    val bitmap: Bitmap? = null,
    val uri: Uri? = null,
    val origen: String = "",
    val error: String? = null
)

class EvidenciaFotoViewModel(application: Application) : AndroidViewModel(application) {
    private val _estado = MutableStateFlow(EvidenciaUiState())
    val estado: StateFlow<EvidenciaUiState> = _estado.asStateFlow()

    fun fotoDesdeCamara(b: Bitmap?) {
        if (b == null) {
            _estado.value = EvidenciaUiState()
            return
        }
        try {
            val uri = EvidenciaFotoStorage.guardarFotoCamara(getApplication(), b)
            _estado.value = EvidenciaUiState(bitmap = b, uri = uri, origen = "Cámara")
        } catch (error: IOException) {
            _estado.value = EvidenciaUiState(error = error.message ?: "No se pudo guardar la foto.")
        }
    }
    fun fotoDesdeGaleria(u: Uri?) {
        if (u == null) {
            _estado.value = EvidenciaUiState()
            return
        }
        try {
            val uri = EvidenciaFotoStorage.copiarFotoGaleria(getApplication(), u)
            _estado.value = EvidenciaUiState(uri = uri, origen = "Galería")
        } catch (error: IOException) {
            _estado.value = EvidenciaUiState(error = error.message ?: "No se pudo guardar la foto.")
        } catch (_: SecurityException) {
            _estado.value = EvidenciaUiState(error = "La aplicación no tiene permiso para leer esa foto.")
        }
    }
    fun limpiar() { _estado.value = EvidenciaUiState() }
}