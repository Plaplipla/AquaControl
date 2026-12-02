package com.example.medicioncloro.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.medicioncloro.data.*
import com.example.medicioncloro.model.RegistroErrores
import com.example.medicioncloro.model.RegistroMedicionUiState
import com.example.medicioncloro.model.calcularEstado
import com.example.medicioncloro.model.fechaHoraActualChileParaGuardar
import com.example.medicioncloro.model.validarNumeroMedicion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RegistroMedicionViewModel(private val repo: MedicionRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroMedicionUiState())
    val estado: StateFlow<RegistroMedicionUiState> = _estado.asStateFlow()

    fun onGranjaChange(id: Long) = _estado.update {
        it.copy(granjaId = id, puntoId = 0,
            errores = it.errores.copy(granja = null, punto = null))
    }

    fun onPuntoChange(id: Long) = _estado.update {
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
        val cloro = validarNumeroMedicion(
            a.cloroLibre, true, 0.0, 10.0, 2, "Debe estar entre 0 y 10 ppm"
        )
        val ph = validarNumeroMedicion(
            a.ph, true, 0.0, 14.0, 2, "pH entre 0 y 14"
        )
        val temperatura = validarNumeroMedicion(
            a.temperatura, false, -50.0, 100.0, 2, "Debe estar entre -50 y 100 °C"
        )
        val turbidez = validarNumeroMedicion(
            a.turbidez, false, 0.0, 10000.0, 3, "Debe estar entre 0 y 10000 NTU"
        )
        val err = RegistroErrores(
            granja = if (a.granjaId == 0L) "Seleccione una granja" else null,
            punto = if (a.puntoId == 0L) "Seleccione un punto" else null,
            cloro = cloro.error,
            ph = ph.error,
            temperatura = temperatura.error,
            turbidez = turbidez.error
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
        val cloro = a.cloroLibre.trim().replace(',', '.').toDouble()
        val ph = a.ph.trim().replace(',', '.').toDouble()
        val nueva = Medicion(
            puntoId = a.puntoId,
            cloroLibre = cloro,
            ph = ph,
            temperatura = a.temperatura.trim().replace(',', '.').toDoubleOrNull() ?: 0.0,
            turbidez = a.turbidez.trim().replace(',', '.').toDoubleOrNull() ?: 0.0,
            fechaHora = fechaHoraActualChileParaGuardar(),
            estado = calcularEstado(cloro),
            observaciones = a.observaciones,
            registradoPor = nombreOperario,
            registradoPorUserId = usuarioId,
            evidenciaUri = evidenciaUri
        )
        viewModelScope.launch {
            repo.agregarMedicion(nueva)
            _estado.value = RegistroMedicionUiState()
            onSuccess()
        }
    }

}