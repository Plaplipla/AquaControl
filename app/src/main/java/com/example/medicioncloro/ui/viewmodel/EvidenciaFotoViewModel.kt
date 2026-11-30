package com.example.medicioncloro.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class EvidenciaUiState(
    val bitmap: Bitmap? = null,
    val uri: Uri? = null,
    val origen: String = ""
)

class EvidenciaFotoViewModel(application: Application) : AndroidViewModel(application) {
    private val _estado = MutableStateFlow(EvidenciaUiState())
    val estado: StateFlow<EvidenciaUiState> = _estado.asStateFlow()

    fun fotoDesdeCamara(b: Bitmap?) {
        if (b == null) {
            _estado.value = EvidenciaUiState()
            return
        }
        val archivo = guardarTemporal(b.compressToBytes())
        val uri = Uri.fromFile(archivo)
        _estado.value = EvidenciaUiState(bitmap = b, uri = uri, origen = "Cámara")
    }
    fun fotoDesdeGaleria(u: Uri?) {
        if (u == null) {
            _estado.value = EvidenciaUiState()
            return
        }
        val archivo = copiarArchivo(u)
        val uri = if (archivo != null) Uri.fromFile(archivo) else u
        _estado.value = EvidenciaUiState(uri = uri, origen = "Galería")
    }
    fun limpiar() { _estado.value = EvidenciaUiState() }

    private fun Bitmap.compressToBytes(): ByteArray {
        val salida = java.io.ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 90, salida)
        return salida.toByteArray()
    }

    private fun guardarTemporal(datos: ByteArray): File {
        val carpeta = File(getApplication<Application>().filesDir, "evidencias").apply { mkdirs() }
        val archivo = File(carpeta, "evidencia-${UUID.randomUUID()}.jpg")
        FileOutputStream(archivo).use { it.write(datos) }
        return archivo
    }

    private fun copiarArchivo(uri: Uri): File? = try {
        val entrada = getApplication<Application>().contentResolver.openInputStream(uri) ?: return null
        val carpeta = File(getApplication<Application>().filesDir, "evidencias").apply { mkdirs() }
        val archivo = File(carpeta, "evidencia-${UUID.randomUUID()}.jpg")
        entrada.use { origen -> archivo.outputStream().use { destino -> origen.copyTo(destino) } }
        archivo
    } catch (_: Exception) {
        null
    }
}