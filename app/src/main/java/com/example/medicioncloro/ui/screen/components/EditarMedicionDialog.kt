package com.example.medicioncloro.ui.screen.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.medicioncloro.data.remote.ActualizarMedicionRequest
import com.example.medicioncloro.data.remote.HistorialCorreccionApiResponse
import com.example.medicioncloro.data.remote.MedicionApiResponse
import com.example.medicioncloro.model.validarNumeroMedicion
import com.example.medicioncloro.ui.theme.CorporateRed
import com.example.medicioncloro.ui.theme.CorporateTextGray
import com.example.medicioncloro.ui.viewmodel.EvidenciaFotoViewModel

@Composable
fun EditarMedicionDialog(
    medicion: MedicionApiResponse,
    descripcionPunto: String,
    fotoViewModel: EvidenciaFotoViewModel,
    guardando: Boolean,
    historialCorrecciones: List<HistorialCorreccionApiResponse>,
    cargandoHistorialCorrecciones: Boolean,
    errorHistorialCorrecciones: String?,
    onDismiss: () -> Unit,
    onGuardar: (ActualizarMedicionRequest, String?) -> Unit
) {
    val foto by fotoViewModel.estado.collectAsStateWithLifecycle()
    var cloro by remember(medicion.id) { mutableStateOf(medicion.cloroLibre.toString()) }
    var ph by remember(medicion.id) { mutableStateOf(medicion.ph.toString()) }
    var temperatura by remember(medicion.id) {
        mutableStateOf(medicion.temperatura?.toString().orEmpty())
    }
    var turbidez by remember(medicion.id) {
        mutableStateOf(medicion.turbidez?.toString().orEmpty())
    }
    var observaciones by remember(medicion.id) { mutableStateOf(medicion.observaciones) }
    var intentoGuardar by remember(medicion.id) { mutableStateOf(false) }

    val cloroValidacion = validarNumeroMedicion(
        cloro,
        true,
        3.0,
        5.0,
        2,
        "La corrección debe quedar entre 3.00 y 5.00 ppm."
    )
    val phValidacion = validarNumeroMedicion(ph, true, 0.0, 14.0, 2, "pH entre 0 y 14")
    val temperaturaValidacion =
        validarNumeroMedicion(temperatura, false, -50.0, 100.0, 2, "Debe estar entre -50 y 100 °C")
    val turbidezValidacion =
        validarNumeroMedicion(turbidez, false, 0.0, 10000.0, 3, "Debe estar entre 0 y 10000 NTU")

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text("Corregir medición #${medicion.id}") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Ubicación: $descripcionPunto")
                Text("Fecha: ${medicion.fechaHora}")
                OutlinedTextField(
                    value = cloro,
                    onValueChange = { cloro = it },
                    label = { Text("Cloro libre (ppm)") },
                    supportingText = {
                        if (intentoGuardar && cloroValidacion.error != null) {
                            Text(cloroValidacion.error, color = CorporateRed)
                        } else {
                            Text("Rango normal permitido: 3.00–5.00 ppm.")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = intentoGuardar && cloroValidacion.error != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ph,
                    onValueChange = { ph = it },
                    label = { Text("pH") },
                    supportingText = {
                        if (intentoGuardar && phValidacion.error != null) {
                            Text(phValidacion.error, color = CorporateRed)
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = intentoGuardar && phValidacion.error != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = temperatura,
                    onValueChange = { temperatura = it },
                    label = { Text("Temperatura (°C) - Opcional") },
                    supportingText = {
                        if (intentoGuardar && temperaturaValidacion.error != null) {
                            Text(temperaturaValidacion.error, color = CorporateRed)
                        } else {
                            Text("Déjalo vacío para guardar el valor como nulo.")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = intentoGuardar && temperaturaValidacion.error != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = turbidez,
                    onValueChange = { turbidez = it },
                    label = { Text("Turbidez (NTU) - Opcional") },
                    supportingText = {
                        if (intentoGuardar && turbidezValidacion.error != null) {
                            Text(turbidezValidacion.error, color = CorporateRed)
                        } else {
                            Text("Déjalo vacío para guardar el valor como nulo.")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = intentoGuardar && turbidezValidacion.error != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = observaciones,
                    onValueChange = { observaciones = it },
                    label = { Text("Acción / Control realizado") },
                    isError = intentoGuardar && observaciones.length > 65535,
                    supportingText = {
                        if (intentoGuardar && observaciones.length > 65535) {
                            Text("Máximo 65535 caracteres.", color = CorporateRed)
                        }
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                EvidenciaFotoSection(fotoViewModel)
                Text("Historial de correcciones")
                when {
                    cargandoHistorialCorrecciones -> CircularProgressIndicator()
                    errorHistorialCorrecciones != null ->
                        Text(errorHistorialCorrecciones, color = CorporateRed)
                    historialCorrecciones.isEmpty() ->
                        Text("Aún no existen correcciones registradas.", color = CorporateTextGray)
                    else -> historialCorrecciones.forEachIndexed { index, correccion ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "Corrección ${index + 1} · ${correccion.corregidoEn}"
                            )
                            Text("Responsable: usuario #${correccion.corregidoPorUserId}")
                            Text(
                                "Cloro: ${correccion.cloroLibreAnterior} → ${correccion.cloroLibreNuevo} ppm · " +
                                    "pH: ${correccion.phAnterior} → ${correccion.phNuevo}"
                            )
                            Text(
                                "Temperatura: ${correccion.temperaturaAnterior ?: "—"} → " +
                                    "${correccion.temperaturaNueva ?: "—"} °C · Turbidez: " +
                                    "${correccion.turbidezAnterior ?: "—"} → " +
                                    "${correccion.turbidezNueva ?: "—"} NTU"
                            )
                            Text("Estado: ${correccion.estadoAnterior} → ${correccion.estadoNuevo}")
                            Text("Observaciones anteriores: ${correccion.observacionesAnteriores}")
                            Text("Observaciones nuevas: ${correccion.observacionesNuevas}")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !guardando,
                onClick = {
                    intentoGuardar = true
                    if (
                        cloroValidacion.error == null &&
                        phValidacion.error == null &&
                        temperaturaValidacion.error == null &&
                        turbidezValidacion.error == null &&
                        observaciones.length <= 65535
                    ) {
                        onGuardar(
                            ActualizarMedicionRequest(
                                cloroLibre = checkNotNull(cloroValidacion.valor),
                                ph = checkNotNull(phValidacion.valor),
                                temperatura = temperaturaValidacion.valor,
                                turbidez = turbidezValidacion.valor,
                                observaciones = observaciones.trim()
                            ),
                            foto.uri?.toString()
                        )
                    }
                }
            ) {
                Text(if (guardando) "Guardando…" else "Guardar corrección")
            }
        },
        dismissButton = {
            TextButton(enabled = !guardando, onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
