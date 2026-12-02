package com.example.medicioncloro.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.medicioncloro.data.remote.AlertaApiResponse
import com.example.medicioncloro.data.remote.MedicionApiResponse
import com.example.medicioncloro.model.Rol
import com.example.medicioncloro.model.Usuario
import com.example.medicioncloro.ui.screen.components.CorporateHeader
import com.example.medicioncloro.ui.screen.components.getRoleColor
import com.example.medicioncloro.ui.theme.CorporateRed
import com.example.medicioncloro.ui.theme.CorporateTextDark
import com.example.medicioncloro.ui.theme.CorporateTextGray
import com.example.medicioncloro.ui.viewmodel.MedicionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertasScreen(
    viewModel: MedicionViewModel,
    usuario: Usuario,
    titulo: String = "Alertas",
    subtitulo: String = "Alertas y acciones correctivas sincronizadas con Mediciones"
) {
    val alertas by viewModel.alertasServidor.collectAsStateWithLifecycle()
    val puntos by viewModel.puntosServidor.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensajeServidor.collectAsStateWithLifecycle()
    val cargando by viewModel.cargandoServidor.collectAsStateWithLifecycle()
    val verificaciones by viewModel.medicionesVerificacion.collectAsStateWithLifecycle()
    var alertaParaAccion by remember { mutableStateOf<AlertaApiResponse?>(null) }
    var alertaParaCerrar by remember { mutableStateOf<AlertaApiResponse?>(null) }
    var descripcionAccion by remember { mutableStateOf("") }
    var medicionVerificacionId by remember { mutableStateOf<Long?>(null) }
    var menuVerificacionAbierto by remember { mutableStateOf(false) }
    val puedeCerrar = usuario.rol == Rol.SUPERVISOR

    LaunchedEffect(Unit) { viewModel.cargarAlertasServidor() }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        CorporateHeader(
            title = titulo,
            subtitle = subtitulo,
            lineColor = getRoleColor(usuario.rol)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(onClick = viewModel::cargarAlertasServidor, enabled = !cargando) {
                if (cargando) {
                    CircularProgressIndicator(Modifier.width(18.dp), strokeWidth = 2.dp)
                } else {
                    androidx.compose.material3.Icon(Icons.Default.Refresh, contentDescription = null)
                }
                Spacer(Modifier.width(8.dp))
                Text("Actualizar")
            }
        }
        mensaje?.let {
            Text(it, color = if (it.startsWith("No se pudo")) CorporateRed else CorporateTextDark)
        }
        if (alertas.isEmpty() && !cargando) {
            Text("No hay alertas para los puntos asignados.", color = CorporateTextGray)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(alertas, key = { it.id }) { alerta ->
                val punto = puntos.firstOrNull { it.id == alerta.puntoId }
                val puntoNombre = punto?.let { "${it.codigo} · ${it.granja}" } ?: "Punto #${alerta.puntoId}"
                val cerrada = alerta.estado == "CERRADA"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (cerrada) MaterialTheme.colorScheme.surfaceVariant
                        else Color(0xFFFFF3E0)
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(puntoNombre, fontWeight = FontWeight.Bold, color = CorporateTextDark)
                        Text("${alerta.tipo} · ${alerta.severidad}", color = CorporateRed)
                        Text("${alerta.estado} · ${alerta.fechaHora}", color = CorporateTextGray)
                        alerta.acciones.forEach { accion ->
                            Text("Acción: ${accion.descripcion}", modifier = Modifier.padding(top = 6.dp))
                        }
                        if (!cerrada) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = {
                                    alertaParaAccion = alerta
                                    descripcionAccion = ""
                                }) {
                                    Text(if (alerta.acciones.isEmpty()) "Registrar acción" else "Agregar acción")
                                }
                                if (puedeCerrar && alerta.acciones.isNotEmpty()) {
                                    TextButton(onClick = {
                                        alertaParaCerrar = alerta
                                        medicionVerificacionId = null
                                        viewModel.cargarMedicionesVerificacion(alerta)
                                    }) {
                                        Text("Cerrar", color = CorporateRed)
                                    }
                                }
                            }
                        } else {
                            Text(
                                "Cerrada por usuario #${alerta.cerradaPorUserId ?: "—"}",
                                color = CorporateTextGray
                            )
                        }
                    }
                }
            }
        }
    }

    alertaParaAccion?.let { alerta ->
        AlertDialog(
            onDismissRequest = { alertaParaAccion = null },
            title = { Text("Registrar acción correctiva") },
            text = {
                OutlinedTextField(
                    value = descripcionAccion,
                    onValueChange = { descripcionAccion = it },
                    label = { Text("Descripción de la acción") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.agregarAccionCorrectiva(alerta.id, descripcionAccion.trim())
                        alertaParaAccion = null
                    },
                    enabled = descripcionAccion.isNotBlank() && !cargando
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { alertaParaAccion = null }) { Text("Cancelar") }
            }
        )
    }

    alertaParaCerrar?.let { alerta ->
        AlertDialog(
            onDismissRequest = { alertaParaCerrar = null },
            title = { Text("Cerrar alerta") },
            text = {
                Column {
                    Text("Selecciona una medición NORMAL posterior del mismo punto.")
                    if (verificaciones.isEmpty()) {
                        Text("No hay mediciones disponibles para verificar.", color = CorporateTextGray)
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = menuVerificacionAbierto,
                            onExpandedChange = { menuVerificacionAbierto = it }
                        ) {
                            OutlinedTextField(
                                value = verificaciones.firstOrNull {
                                    it.id == medicionVerificacionId
                                }?.let(::etiquetaVerificacion) ?: "Seleccionar medición",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Medición de verificación") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(menuVerificacionAbierto)
                                },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = menuVerificacionAbierto,
                                onDismissRequest = { menuVerificacionAbierto = false }
                            ) {
                                verificaciones.forEach { medicion ->
                                    DropdownMenuItem(
                                        text = { Text(etiquetaVerificacion(medicion)) },
                                        onClick = {
                                            medicionVerificacionId = medicion.id
                                            menuVerificacionAbierto = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cerrarAlerta(alerta.id, medicionVerificacionId!!)
                        alertaParaCerrar = null
                    },
                    enabled = medicionVerificacionId != null && !cargando
                ) { Text("Validar y cerrar") }
            },
            dismissButton = {
                TextButton(onClick = { alertaParaCerrar = null }) { Text("Cancelar") }
            }
        )
    }
}

private fun etiquetaVerificacion(medicion: MedicionApiResponse): String =
    "#${medicion.id} · ${medicion.fechaHora} · ${medicion.cloroLibre} ppm"
