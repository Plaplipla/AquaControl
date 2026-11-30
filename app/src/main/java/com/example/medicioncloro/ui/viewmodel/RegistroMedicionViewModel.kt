package com.example.medicioncloro.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.medicioncloro.data.*
import com.example.medicioncloro.model.RegistroErrores
import com.example.medicioncloro.model.RegistroMedicionUiState
import com.example.medicioncloro.model.calcularEstado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RegistroMedicionViewModel(private val repo: MedicionRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroMedicionUiState())
    val estado: StateFlow<RegistroMedicionUiState> = _estado.asStateFlow()

    fun onGranjaChange(id: Int) = _estado.update {
        it.copy(granjaId = id, puntoId = 0,
            errores = it.errores.copy(granja = null, punto = null))
    }

    fun onPuntoChange(id: Int) = _estado.update {
        it.copy(puntoId = id, errores = it.errores.copy(punto = null))
    }

    fun onCloroChange(v: String) = _estado.update {
        it.copy(cloroLibre = v, errores = it.errores.copy(cloro = null))
    }

    fun onPhChange(v: String) = _estado.update {
        it.copy(ph = v, errores = it.errores.copy(ph = null))
    }

    fun onTemperaturaChange(v: String) = _estado.update {
        it.copy(temperatura = v, errores = it.errores.copy(temperatura = null))
    }

    fun onTurbidezChange(v: String) = _estado.update {
        it.copy(turbidez = v, errores = it.errores.copy(turbidez = null))
    }

    fun onObservacionesChange(v: String) = _estado.update {
        it.copy(observaciones = v)
    }

    fun validar(): Boolean {
        val a = _estado.value
        val err = RegistroErrores(
            granja = if (a.granjaId == 0) "Seleccione una granja" else null,
            punto = if (a.puntoId == 0) "Seleccione un punto" else null,
            cloro = when {
                a.cloroLibre.isBlank() -> "Campo obligatorio"
                a.cloroLibre.toDoubleOrNull()?.isFinite() != true -> "Debe ser número válido"
                a.cloroLibre.toDouble() < 0 -> "No negativo"
                a.cloroLibre.toDouble() > 10 -> "Máximo 10.0 ppm"
                superaDecimales(a.cloroLibre, 3) -> "Máximo 3 decimales"
                else -> null
            },
            ph = when {
                a.ph.isBlank() -> "Campo obligatorio"
                a.ph.toDoubleOrNull()?.isFinite() != true -> "Debe ser número válido"
                a.ph.toDouble() < 0 || a.ph.toDouble() > 14 -> "pH entre 0 y 14"
                superaDecimales(a.ph, 2) -> "Máximo 2 decimales"
                else -> null
            },
            temperatura = when {
                a.temperatura.isBlank() -> null
                a.temperatura.toDoubleOrNull()?.isFinite() != true -> "Debe ser número válido"
                a.temperatura.toDouble() < -50 || a.temperatura.toDouble() > 100 ->
                    "Debe estar entre -50 y 100 °C"
                superaDecimales(a.temperatura, 2) -> "Máximo 2 decimales"
                else -> null
            },
            turbidez = when {
                a.turbidez.isBlank() -> null
                a.turbidez.toDoubleOrNull()?.isFinite() != true -> "Debe ser número válido"
                a.turbidez.toDouble() < 0 || a.turbidez.toDouble() > 10000 ->
                    "Debe estar entre 0 y 10000 NTU"
                superaDecimales(a.turbidez, 3) -> "Máximo 3 decimales"
                else -> null
            }
        )
        val hay = listOfNotNull(err.granja, err.punto, err.cloro, err.ph,
            err.temperatura, err.turbidez).isNotEmpty()
        _estado.update { it.copy(errores = err) }
        return !hay
    }

    fun guardarMedicion(nombreOperario: String, usuarioId: Long, evidenciaUri: String?,
                        onSuccess: () -> Unit) {
        if (!validar()) return
        val a = _estado.value
        val cloro = a.cloroLibre.toDouble()
        val ph = a.ph.toDouble()
        val nueva = Medicion(
            puntoId = a.puntoId,
            cloroLibre = cloro,
            ph = ph,
            temperatura = a.temperatura.toDoubleOrNull() ?: 0.0,
            turbidez = a.turbidez.toDoubleOrNull() ?: 0.0,
            fechaHora = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(Date()),
            estado = calcularEstado(cloro),
            observaciones = a.observaciones,
            registradoPor = nombreOperario,
            registradoPorUserId = usuarioId,
            evidenciaUri = evidenciaUri
        )
        viewModelScope.launch {
            val puntoNombre = GranjaRepository.obtenerNombrePunto(a.puntoId)
            repo.agregarMedicion(nueva, puntoNombre)
            _estado.value = RegistroMedicionUiState()
            onSuccess()
        }
    }

    private fun superaDecimales(valor: String, maximo: Int): Boolean {
        val separador = maxOf(valor.lastIndexOf('.'), valor.lastIndexOf(','))
        return separador >= 0 && valor.length - separador - 1 > maximo
    }
}