package com.example.medicioncloro.ui.viewmodel

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.medicioncloro.data.*
import com.example.medicioncloro.data.remote.ActualizarMedicionRequest
import com.example.medicioncloro.data.remote.AlertaApiResponse
import com.example.medicioncloro.data.remote.GranjaApiResponse
import com.example.medicioncloro.data.remote.HistorialCorreccionApiResponse
import com.example.medicioncloro.data.remote.MedicionApiResponse
import com.example.medicioncloro.data.remote.PuntoApiResponse
import com.example.medicioncloro.data.remote.etiqueta
import com.example.medicioncloro.data.remote.ReporteMedicionesApiResponse
import com.example.medicioncloro.model.Clima
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import retrofit2.HttpException

class MedicionViewModel(
    private val repo: MedicionRepository,
    private val climaRepository: ClimaRepository
) : ViewModel() {

    private val _estadoApi = kotlinx.coroutines.flow.MutableStateFlow(EstadoApiMediciones())
    val estadoApi: StateFlow<EstadoApiMediciones> = _estadoApi

    // Flows que observan la base de datos en tiempo real
    val mediciones: StateFlow<List<Medicion>> = repo.observarMediciones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _granjasServidor = MutableStateFlow<List<GranjaApiResponse>>(emptyList())
    val granjasServidor = _granjasServidor.asStateFlow()
    private val _puntosServidor = MutableStateFlow<List<PuntoApiResponse>>(emptyList())
    val puntosServidor = _puntosServidor.asStateFlow()
    private val _alertasServidor = MutableStateFlow<List<AlertaApiResponse>>(emptyList())
    val alertasServidor = _alertasServidor.asStateFlow()
    private val _reporteServidor = MutableStateFlow<ReporteMedicionesApiResponse?>(null)
    val reporteServidor = _reporteServidor.asStateFlow()
    private val _medicionesVerificacion = MutableStateFlow<List<MedicionApiResponse>>(emptyList())
    val medicionesVerificacion = _medicionesVerificacion.asStateFlow()
    private val _medicionParaEditar = MutableStateFlow<MedicionApiResponse?>(null)
    val medicionParaEditar = _medicionParaEditar.asStateFlow()
    private val _historialCorrecciones =
        MutableStateFlow<List<HistorialCorreccionApiResponse>>(emptyList())
    val historialCorrecciones = _historialCorrecciones.asStateFlow()
    private val _cargandoHistorialCorrecciones = MutableStateFlow(false)
    val cargandoHistorialCorrecciones = _cargandoHistorialCorrecciones.asStateFlow()
    private val _errorHistorialCorrecciones = MutableStateFlow<String?>(null)
    val errorHistorialCorrecciones = _errorHistorialCorrecciones.asStateFlow()
    private val _cargandoMedicion = MutableStateFlow(false)
    val cargandoMedicion = _cargandoMedicion.asStateFlow()
    private val _mensajeServidor = MutableStateFlow<String?>(null)
    val mensajeServidor = _mensajeServidor.asStateFlow()
    private val _cargandoServidor = MutableStateFlow(false)
    val cargandoServidor = _cargandoServidor.asStateFlow()
    private val _mensajeCatalogo = MutableStateFlow<String?>(null)
    val mensajeCatalogo = _mensajeCatalogo.asStateFlow()
    private val _cargandoCatalogo = MutableStateFlow(false)
    val cargandoCatalogo = _cargandoCatalogo.asStateFlow()
    private val _archivoReporte = MutableStateFlow<ArchivoReporte?>(null)
    val archivoReporte = _archivoReporte.asStateFlow()
    private val _climaGranja = MutableStateFlow<Clima?>(null)
    val climaGranja = _climaGranja.asStateFlow()
    private val _cargandoClima = MutableStateFlow(false)
    val cargandoClima = _cargandoClima.asStateFlow()
    private val _mensajeClima = MutableStateFlow<String?>(null)
    val mensajeClima = _mensajeClima.asStateFlow()

    fun cargarClima(granjaId: Long) {
        viewModelScope.launch {
            _cargandoClima.value = true
            _mensajeClima.value = null
            _climaGranja.value = null
            try {
                _climaGranja.value = climaRepository.climaDeGranja(granjaId)
            } catch (error: HttpException) {
                _mensajeClima.value = "No se pudo cargar el clima (HTTP ${error.code()})."
            } catch (_: IOException) {
                _mensajeClima.value = "No se pudo conectar con la API de clima."
            } catch (error: IllegalStateException) {
                _mensajeClima.value = error.message ?: "La granja no tiene coordenadas registradas."
            } finally {
                _cargandoClima.value = false
            }
        }
    }

    fun cargarCatalogoServidor() {
        viewModelScope.launch {
            _cargandoCatalogo.value = true
            _mensajeCatalogo.value = null
            _granjasServidor.value = emptyList()
            _puntosServidor.value = emptyList()
            try {
                val granjas = repo.obtenerGranjasServidor()
                val puntos = repo.obtenerPuntosServidor()
                _granjasServidor.value = granjas
                _puntosServidor.value = puntos
            } catch (error: HttpException) {
                _mensajeCatalogo.value = "No se pudo cargar el catálogo (HTTP ${error.code()})."
            } catch (_: IOException) {
                _mensajeCatalogo.value = "No se pudo conectar con el catálogo de Mediciones."
            } finally {
                _cargandoCatalogo.value = false
            }
        }
    }

    fun cargarAlertasServidor() {
        viewModelScope.launch {
            _cargandoServidor.value = true
            _mensajeServidor.value = null
            _alertasServidor.value = emptyList()
            try {
                _alertasServidor.value = repo.obtenerAlertasServidor()
            } catch (error: HttpException) {
                _mensajeServidor.value = "No se pudieron cargar las alertas (HTTP ${error.code()})."
            } catch (_: IOException) {
                _mensajeServidor.value = "No se pudo conectar con el servicio de alertas."
            } finally {
                _cargandoServidor.value = false
            }
        }
    }

    fun agregarAccionCorrectiva(alertaId: Long, descripcion: String) {
        viewModelScope.launch {
            _cargandoServidor.value = true
            _mensajeServidor.value = null
            try {
                repo.agregarAccionCorrectiva(alertaId, descripcion)
                _mensajeServidor.value = "Acción correctiva registrada."
                _alertasServidor.value = repo.obtenerAlertasServidor()
            } catch (error: HttpException) {
                _mensajeServidor.value = "No se pudo registrar la acción (HTTP ${error.code()})."
            } catch (_: IOException) {
                _mensajeServidor.value = "No se pudo conectar para registrar la acción."
            } finally {
                _cargandoServidor.value = false
            }
        }
    }

    fun iniciarRevision(alertaId: Long) {
        viewModelScope.launch {
            _cargandoServidor.value = true
            _mensajeServidor.value = null
            try {
                repo.iniciarRevision(alertaId)
                _mensajeServidor.value = "Alerta trasladada a Desviaciones."
                _alertasServidor.value = repo.obtenerAlertasServidor()
            } catch (error: HttpException) {
                _mensajeServidor.value = "No se pudo iniciar la revisión (HTTP ${error.code()})."
            } catch (_: IOException) {
                _mensajeServidor.value = "No se pudo conectar para iniciar la revisión."
            } finally {
                _cargandoServidor.value = false
            }
        }
    }

    fun cargarMedicionParaEditar(medicionId: Long) {
        viewModelScope.launch {
            _cargandoMedicion.value = true
            _mensajeServidor.value = null
            _medicionParaEditar.value = null
            try {
                _medicionParaEditar.value = repo.obtenerMedicionServidor(medicionId)
            } catch (error: HttpException) {
                _mensajeServidor.value = "No se pudo cargar la medición para corregir (HTTP ${error.code()})."
            } catch (_: IOException) {
                _mensajeServidor.value = "No se pudo conectar para cargar la medición."
            } finally {
                _cargandoMedicion.value = false
            }
        }
    }

    fun limpiarMedicionParaEditar() {
        _medicionParaEditar.value = null
    }

    fun cargarHistorialCorrecciones(medicionId: Long) {
        viewModelScope.launch {
            _cargandoHistorialCorrecciones.value = true
            _historialCorrecciones.value = emptyList()
            _errorHistorialCorrecciones.value = null
            try {
                _historialCorrecciones.value = repo.obtenerHistorialCorrecciones(medicionId)
            } catch (error: HttpException) {
                _errorHistorialCorrecciones.value =
                    "No se pudo cargar el historial de correcciones (HTTP ${error.code()})."
            } catch (_: IOException) {
                _errorHistorialCorrecciones.value =
                    "No se pudo conectar para cargar el historial de correcciones."
            } finally {
                _cargandoHistorialCorrecciones.value = false
            }
        }
    }

    fun limpiarHistorialCorrecciones() {
        _historialCorrecciones.value = emptyList()
        _errorHistorialCorrecciones.value = null
        _cargandoHistorialCorrecciones.value = false
    }

    fun actualizarMedicion(
        medicionId: Long,
        solicitud: ActualizarMedicionRequest,
        evidenciaUriNueva: String?,
        usuarioId: Long,
        nombreUsuario: String,
        onSuccess: () -> Unit
    ) {
        if (_estadoApi.value.trabajando) return
        viewModelScope.launch {
            _estadoApi.value = EstadoApiMediciones(trabajando = true)
            _mensajeServidor.value = null
            try {
                repo.actualizarMedicionServidor(
                    medicionId,
                    solicitud,
                    evidenciaUriNueva,
                    usuarioId,
                    nombreUsuario
                )
                _mensajeServidor.value = "Medición corregida${if (evidenciaUriNueva.isNullOrBlank()) "." else " y evidencia actualizada."}"
                _medicionParaEditar.value = null
                var errorAlActualizarAlertas = false
                try {
                    val alertas = repo.obtenerAlertasServidor()
                    _alertasServidor.value = alertas
                    val desviacion = alertas.firstOrNull {
                        it.medicionId == medicionId && it.estado == "EN_PROCESO"
                    }
                    if (desviacion != null) {
                        repo.cerrarAlertaServidor(desviacion.id, medicionId)
                        _alertasServidor.value = repo.obtenerAlertasServidor()
                        _mensajeServidor.value =
                            "Medición corregida y desviación marcada como corregida."
                    }
                } catch (error: HttpException) {
                    errorAlActualizarAlertas = true
                    _mensajeServidor.value =
                        "Medición corregida, pero no se pudo actualizar o cerrar la desviación (HTTP ${error.code()})."
                } catch (_: IOException) {
                    errorAlActualizarAlertas = true
                    _mensajeServidor.value =
                        "Medición corregida, pero no se pudo actualizar o cerrar la desviación."
                }
                _estadoApi.value = EstadoApiMediciones(
                    mensaje = _mensajeServidor.value,
                    error = errorAlActualizarAlertas
                )
                onSuccess()
            } catch (error: EvidenciaUploadException) {
                _mensajeServidor.value = "La medición se corrigió, pero no se pudo subir la nueva foto. ${error.message ?: ""}".trim()
                _estadoApi.value = EstadoApiMediciones(mensaje = _mensajeServidor.value, error = true)
            } catch (error: HttpException) {
                _mensajeServidor.value = "No se pudo corregir la medición (HTTP ${error.code()})."
                _estadoApi.value = EstadoApiMediciones(mensaje = _mensajeServidor.value, error = true)
            } catch (_: IOException) {
                _mensajeServidor.value = "No se pudo conectar para corregir la medición."
                _estadoApi.value = EstadoApiMediciones(mensaje = _mensajeServidor.value, error = true)
            } finally {
                _estadoApi.value = _estadoApi.value.copy(trabajando = false)
            }
        }
    }

    fun descargarEvidencia(medicionId: Long, destino: android.net.Uri) {
        if (_estadoApi.value.trabajando) return
        viewModelScope.launch {
            _estadoApi.value = EstadoApiMediciones(trabajando = true)
            _mensajeServidor.value = null
            try {
                repo.descargarEvidencia(medicionId, destino)
                _mensajeServidor.value = "Evidencia descargada correctamente."
                _estadoApi.value = EstadoApiMediciones(mensaje = _mensajeServidor.value)
            } catch (error: HttpException) {
                _mensajeServidor.value = if (error.code() == 404) {
                    "Esta medición no tiene una foto de evidencia disponible."
                } else {
                    "No se pudo descargar la evidencia (HTTP ${error.code()})."
                }
                _estadoApi.value = EstadoApiMediciones(mensaje = _mensajeServidor.value, error = true)
            } catch (error: IOException) {
                _mensajeServidor.value = error.message ?: "No se pudo guardar la evidencia."
                _estadoApi.value = EstadoApiMediciones(mensaje = _mensajeServidor.value, error = true)
            } finally {
                _estadoApi.value = _estadoApi.value.copy(trabajando = false)
            }
        }
    }

    fun cerrarAlerta(alertaId: Long, medicionVerificacionId: Long) {
        viewModelScope.launch {
            _cargandoServidor.value = true
            _mensajeServidor.value = null
            try {
                repo.cerrarAlertaServidor(alertaId, medicionVerificacionId)
                _mensajeServidor.value = "Alerta cerrada después de validar la medición."
                _alertasServidor.value = repo.obtenerAlertasServidor()
            } catch (error: HttpException) {
                _mensajeServidor.value = "No se pudo cerrar la alerta (HTTP ${error.code()}). Verifica que la medición corregida o la medición posterior esté normal."
            } catch (_: IOException) {
                _mensajeServidor.value = "No se pudo conectar para cerrar la alerta."
            } finally {
                _cargandoServidor.value = false
            }
        }
    }

    fun cargarMedicionesVerificacion(alerta: AlertaApiResponse) {
        viewModelScope.launch {
            _cargandoServidor.value = true
            _mensajeServidor.value = null
            _medicionesVerificacion.value = emptyList()
            try {
                _medicionesVerificacion.value =
                    repo.obtenerMedicionesVerificacion(alerta.puntoId, alerta.fechaHora)
                if (_medicionesVerificacion.value.isEmpty()) {
                    _mensajeServidor.value = "No hay mediciones normales posteriores para este punto."
                }
            } catch (error: HttpException) {
                _mensajeServidor.value = "No se pudieron cargar las mediciones de verificación (HTTP ${error.code()})."
            } catch (_: IOException) {
                _mensajeServidor.value = "No se pudo conectar para buscar mediciones de verificación."
            } finally {
                _cargandoServidor.value = false
            }
        }
    }

    fun cargarReporte(
        granjaId: Long?,
        puntoId: Long?,
        fechaDesde: String?,
        fechaHasta: String?
    ) {
        viewModelScope.launch {
            _cargandoServidor.value = true
            _mensajeServidor.value = null
            _reporteServidor.value = null
            try {
                _reporteServidor.value = repo.obtenerReporteServidor(
                    granjaId, puntoId, fechaDesde.orEmpty().ifBlank { null },
                    fechaHasta.orEmpty().ifBlank { null }
                )
            } catch (error: HttpException) {
                _mensajeServidor.value = "No se pudo cargar el reporte (HTTP ${error.code()})."
            } catch (_: IOException) {
                _mensajeServidor.value = "No se pudo conectar para obtener el reporte."
            } finally {
                _cargandoServidor.value = false
            }
        }
    }

    fun exportarReporte(
        excel: Boolean,
        granjaId: Long?,
        puntoId: Long?,
        fechaDesde: String?,
        fechaHasta: String?
    ) {
        viewModelScope.launch {
            _cargandoServidor.value = true
            _mensajeServidor.value = null
            try {
                val bytes = repo.descargarReporteServidor(
                    excel, granjaId, puntoId, fechaDesde.orEmpty().ifBlank { null },
                    fechaHasta.orEmpty().ifBlank { null }
                )
                _archivoReporte.value = ArchivoReporte(
                    nombre = if (excel) "reporte-mediciones.xlsx" else "reporte-mediciones.pdf",
                    tipoMime = if (excel) {
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    } else {
                        "application/pdf"
                    },
                    contenido = bytes
                )
            } catch (error: HttpException) {
                _mensajeServidor.value = "No se pudo exportar el reporte (HTTP ${error.code()})."
            } catch (_: IOException) {
                _mensajeServidor.value = "No se pudo conectar para exportar el reporte."
            } finally {
                _cargandoServidor.value = false
            }
        }
    }

    fun limpiarArchivoReporte() {
        _archivoReporte.value = null
    }

    // --- Funciones de utilidad ---

    fun obtenerNombrePunto(puntoId: Long): String =
        _puntosServidor.value.firstOrNull { it.id == puntoId }
            ?.etiqueta()
            ?: "Punto #$puntoId"

    fun obtenerDescripcionGranjaPunto(puntoId: Long): String =
        _puntosServidor.value.firstOrNull { it.id == puntoId }
            ?.let { "${it.granja} · ${it.etiqueta()}" }
            ?: "Granja no disponible · Punto #$puntoId"

    /** Obtiene solo la última medición de cada punto para el Dashboard (Estado Actual) */
    fun obtenerMedicionesActuales(): List<Medicion> {
        return mediciones.value
            .groupBy { it.puntoId }
            .map { (_, lista) -> lista.maxByOrNull { it.fechaHora }!! }
    }

    fun sincronizarMediciones(usuarioId: Long) {
        if (_estadoApi.value.trabajando) return
        viewModelScope.launch {
            _estadoApi.value = EstadoApiMediciones(trabajando = true)
            val resultado = repo.sincronizarMediciones(usuarioId)
            _estadoApi.value = EstadoApiMediciones(
                mensaje = resultado.mensaje,
                error = !resultado.exitoso
            )
        }
    }

    fun sincronizarYActualizarMediciones(usuarioId: Long, nombreUsuario: String) {
        if (_estadoApi.value.trabajando) return
        viewModelScope.launch {
            _estadoApi.value = EstadoApiMediciones(trabajando = true)
            val sincronizacion = repo.sincronizarMediciones(usuarioId)
            val actualizacion = repo.cargarMedicionesDesdeServidor(usuarioId, nombreUsuario)
            _estadoApi.value = EstadoApiMediciones(
                mensaje = if (!sincronizacion.exitoso && actualizacion.exitoso) {
                    "${sincronizacion.mensaje} Las mediciones existentes sí se actualizaron; la pendiente sigue guardada en el teléfono."
                } else {
                    "${sincronizacion.mensaje} ${actualizacion.mensaje}"
                },
                error = !sincronizacion.exitoso || !actualizacion.exitoso
            )
        }
    }

    fun guardarCorreccionMedicionPendiente(usuarioId: Long, medicion: Medicion) {
        if (_estadoApi.value.trabajando) return
        viewModelScope.launch {
            _estadoApi.value = EstadoApiMediciones(trabajando = true)
            try {
                val actualizada = repo.actualizarMedicionPendiente(usuarioId, medicion)
                _estadoApi.value = if (actualizada) {
                    EstadoApiMediciones(
                        mensaje = "Cambios guardados en el teléfono. Pulsa Sincronizar para reenviar la medición."
                    )
                } else {
                    EstadoApiMediciones(
                        mensaje = "No se guardaron los cambios: la medición ya no está pendiente o no pertenece a esta cuenta.",
                        error = true
                    )
                }
            } catch (error: SQLiteException) {
                _estadoApi.value = EstadoApiMediciones(
                    mensaje = "No se pudieron guardar los cambios en el teléfono: ${error.message ?: "error de almacenamiento"}.",
                    error = true
                )
            }
        }
    }

}

data class ArchivoReporte(
    val nombre: String,
    val tipoMime: String,
    val contenido: ByteArray
)

data class EstadoApiMediciones(
    val trabajando: Boolean = false,
    val mensaje: String? = null,
    val error: Boolean = false
)