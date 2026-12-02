package com.example.medicioncloro.ui.screen.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.medicioncloro.data.EvidenciaFotoStorage
import com.example.medicioncloro.data.Medicion
import com.example.medicioncloro.data.remote.PuntoApiResponse
import com.example.medicioncloro.data.remote.etiqueta
import com.example.medicioncloro.model.ahoraEnChile
import com.example.medicioncloro.model.calcularEstado
import com.example.medicioncloro.model.fechaHoraChileParaGuardar
import com.example.medicioncloro.model.fechaHoraPendienteEnChile
import com.example.medicioncloro.model.formatearFechaPendienteChile
import com.example.medicioncloro.model.formatearFechaHoraChile
import com.example.medicioncloro.model.parsearFechaHoraMedicion
import com.example.medicioncloro.model.validarNumeroMedicion
import com.example.medicioncloro.ui.theme.CorporateRed
import com.example.medicioncloro.ui.theme.StatusWarning
import com.example.medicioncloro.ui.viewmodel.MedicionViewModel
import java.io.IOException

@Composable
fun SincronizacionMedicionesCard(
    viewModel: MedicionViewModel,
    usuarioId: Long,
    nombreUsuario: String,
    pendientes: List<Medicion>
) {
    val estadoApi by viewModel.estadoApi.collectAsStateWithLifecycle()
    val puntosDisponibles by viewModel.puntosServidor.collectAsStateWithLifecycle()
    val cargandoCatalogo by viewModel.cargandoCatalogo.collectAsStateWithLifecycle()
    var mostrarPendientes by remember { mutableStateOf(false) }
    var medicionEditando by remember { mutableStateOf<Medicion?>(null) }
    if (pendientes.isEmpty() && !estadoApi.trabajando && !estadoApi.error) return

    val color = if (estadoApi.error) CorporateRed else StatusWarning
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CloudOff, contentDescription = null, tint = color)
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        if (pendientes.isNotEmpty()) {
                            "${pendientes.size} medición(es) pendientes"
                        } else {
                            "Sincronización"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = color
                    )
                    Text(
                        estadoApi.mensaje ?: "Se guardan primero en el teléfono y luego se envían al servidor.",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        viewModel.sincronizarYActualizarMediciones(usuarioId, nombreUsuario)
                    },
                    enabled = (pendientes.isNotEmpty() || estadoApi.error) && !estadoApi.trabajando,
                    colors = ButtonDefaults.buttonColors(containerColor = color),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        when {
                            estadoApi.trabajando -> "Procesando…"
                            pendientes.isNotEmpty() -> "Sincronizar"
                            else -> "Reintentar"
                        },
                        color = Color.White
                    )
                }
            }

            if (pendientes.isNotEmpty()) {
                TextButton(
                    onClick = { mostrarPendientes = !mostrarPendientes },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(if (mostrarPendientes) "Ocultar pendientes" else "Revisar o editar pendientes")
                }
            }

            if (mostrarPendientes) {
                Column(
                    modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pendientes.forEach { medicion ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    viewModel.obtenerNombrePunto(medicion.puntoId),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    "${formatearFechaPendienteChile(medicion.fechaHora, medicion.fechaHoraEnChile)} · Cloro ${medicion.cloroLibre} ppm · pH ${medicion.ph}",
                                    fontSize = 11.sp,
                                    color = Color.DarkGray
                                )
                            }
                            TextButton(
                                enabled = !estadoApi.trabajando,
                                onClick = {
                                    if (puntosDisponibles.isEmpty() && !cargandoCatalogo) {
                                        viewModel.cargarCatalogoServidor()
                                    }
                                    medicionEditando = medicion
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Editar")
                            }
                        }
                    }
                }
            }
        }
    }

    medicionEditando?.let { medicion ->
        EditarMedicionPendienteDialog(
            medicion = medicion,
            nombrePunto = viewModel.obtenerNombrePunto(medicion.puntoId),
            puntosDisponibles = puntosDisponibles,
            cargandoCatalogo = cargandoCatalogo,
            onDismiss = { medicionEditando = null },
            onGuardar = { actualizada ->
                viewModel.guardarCorreccionMedicionPendiente(usuarioId, actualizada)
                medicionEditando = null
            }
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun EditarMedicionPendienteDialog(
    medicion: Medicion,
    nombrePunto: String,
    puntosDisponibles: List<PuntoApiResponse>,
    cargandoCatalogo: Boolean,
    onDismiss: () -> Unit,
    onGuardar: (Medicion) -> Unit
) {
    var puntoId by remember(medicion.id) { mutableStateOf(medicion.puntoId) }
    var fechaHora by remember(medicion.id) {
        mutableStateOf(
            fechaHoraPendienteEnChile(medicion.fechaHora, medicion.fechaHoraEnChile)
                ?.let(::formatearFechaHoraChile)
                ?: formatearFechaPendienteChile(medicion.fechaHora, medicion.fechaHoraEnChile)
        )
    }
    var cloro by remember(medicion.id) { mutableStateOf(medicion.cloroLibre.toString()) }
    var ph by remember(medicion.id) { mutableStateOf(medicion.ph.toString()) }
    var temperatura by remember(medicion.id) { mutableStateOf(medicion.temperatura.toString()) }
    var turbidez by remember(medicion.id) { mutableStateOf(medicion.turbidez.toString()) }
    var observaciones by remember(medicion.id) { mutableStateOf(medicion.observaciones) }
    var intentoGuardar by remember(medicion.id) { mutableStateOf(false) }
    var menuPuntosAbierto by remember(medicion.id) { mutableStateOf(false) }
    val context = LocalContext.current
    var evidenciaUri by remember(medicion.id) {
        mutableStateOf(medicion.evidenciaUri?.let(Uri::parse))
    }
    var errorEvidencia by remember(medicion.id) { mutableStateOf<String?>(null) }
    val camara = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            try {
                evidenciaUri = EvidenciaFotoStorage.guardarFotoCamara(context, bitmap)
                errorEvidencia = null
            } catch (error: IOException) {
                errorEvidencia = error.message ?: "No se pudo guardar la foto."
            }
        }
    }
    val galeria = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                evidenciaUri = EvidenciaFotoStorage.copiarFotoGaleria(context, uri)
                errorEvidencia = null
            } catch (error: IOException) {
                errorEvidencia = error.message ?: "No se pudo guardar la foto seleccionada."
            } catch (_: SecurityException) {
                errorEvidencia = "La aplicación no tiene permiso para leer esa foto."
            }
        }
    }

    val fechaHoraParseada = parsearFechaHoraMedicion(fechaHora)
    val errorFechaHora = when {
        fechaHoraParseada == null -> "Usa el formato DD/MM/AAAA HH:mm."
        fechaHoraParseada.isAfter(ahoraEnChile()) -> "La fecha y hora de Chile no pueden ser futuras."
        else -> null
    }
    val errorPunto = when {
        puntoId <= 0L -> "Selecciona un punto válido."
        puntosDisponibles.isNotEmpty() && puntosDisponibles.none { it.id == puntoId } ->
            "Selecciona un punto válido del catálogo."
        else -> null
    }
    val cloroValidacion = validarNumeroMedicion(cloro, true, 0.0, 10.0, 2, "Debe estar entre 0 y 10 ppm")
    val phValidacion = validarNumeroMedicion(ph, true, 0.0, 14.0, 2, "pH entre 0 y 14")
    val temperaturaValidacion =
        validarNumeroMedicion(temperatura, false, -50.0, 100.0, 2, "Debe estar entre -50 y 100 °C")
    val turbidezValidacion =
        validarNumeroMedicion(turbidez, false, 0.0, 10000.0, 3, "Debe estar entre 0 y 10000 NTU")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar medición pendiente") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                    Text("Punto de medición", fontWeight = FontWeight.Bold)
                    ExposedDropdownMenuBox(
                        expanded = menuPuntosAbierto,
                        onExpandedChange = { menuPuntosAbierto = it }
                    ) {
                        OutlinedTextField(
                            value = puntosDisponibles.firstOrNull { it.id == puntoId }
                                ?.let { "${it.granja} · ${it.etiqueta()}" } ?: nombrePunto,
                            onValueChange = {},
                            readOnly = true,
                            enabled = puntosDisponibles.isNotEmpty(),
                            label = { Text("Granja y punto") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuPuntosAbierto)
                            },
                            isError = intentoGuardar && errorPunto != null,
                            supportingText = {
                                Text(
                                    if (intentoGuardar && errorPunto != null) {
                                        errorPunto
                                    } else if (puntosDisponibles.isEmpty() && cargandoCatalogo) {
                                        "Cargando puntos disponibles…"
                                    } else if (puntosDisponibles.isEmpty()) {
                                        "No se pudo cargar el catálogo; se conserva el punto actual."
                                    } else {
                                        "Selecciona el punto correspondiente a esta medición."
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = menuPuntosAbierto,
                            onDismissRequest = { menuPuntosAbierto = false }
                        ) {
                            puntosDisponibles.forEach { punto ->
                                DropdownMenuItem(
                                    text = { Text("${punto.granja} · ${punto.etiqueta()}") },
                                    onClick = {
                                        puntoId = punto.id
                                        menuPuntosAbierto = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = fechaHora,
                        onValueChange = { fechaHora = it },
                        label = { Text("Fecha y hora") },
                        supportingText = {
                            Text(
                                if (intentoGuardar && errorFechaHora != null) {
                                    errorFechaHora
                                } else {
                                    "Formato chileno DD/MM/AAAA HH:mm (ej.: 01/12/2026 10:30)."
                                }
                            )
                        },
                        isError = intentoGuardar && errorFechaHora != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                OutlinedTextField(
                    value = cloro,
                    onValueChange = { cloro = it },
                    label = { Text("Cloro libre (ppm)") },
                    supportingText = {
                        Text(
                            if (intentoGuardar && cloroValidacion.error != null) {
                                cloroValidacion.error!!
                            } else {
                                "Entero o decimal; máximo 2 decimales (ej.: 4 o 4,20)."
                            }
                        )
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
                        Text(
                            if (intentoGuardar && phValidacion.error != null) {
                                phValidacion.error!!
                            } else {
                                "Entero o decimal; máximo 2 decimales (ej.: 7 o 7,20)."
                            }
                        )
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
                        Text(
                            if (intentoGuardar && temperaturaValidacion.error != null) {
                                temperaturaValidacion.error!!
                            } else {
                                "Máximo 2 decimales."
                            }
                        )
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
                        Text(
                            if (intentoGuardar && turbidezValidacion.error != null) {
                                turbidezValidacion.error!!
                            } else {
                                "Máximo 3 decimales."
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = intentoGuardar && turbidezValidacion.error != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = observaciones,
                    onValueChange = { observaciones = it },
                    label = { Text("Acción / Control realizado - Opcional") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Text("Evidencia fotográfica (opcional)", fontWeight = FontWeight.Bold)
                evidenciaUri?.let { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = "Foto de evidencia",
                        modifier = Modifier.fillMaxWidth().height(150.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { camara.launch(null) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (evidenciaUri == null) "Tomar foto" else "Reemplazar foto")
                    }
                    Button(
                        onClick = { galeria.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (evidenciaUri == null) "Elegir foto" else "Reemplazar desde galería")
                    }
                }
                if (evidenciaUri != null) {
                    TextButton(onClick = {
                        evidenciaUri = null
                        errorEvidencia = null
                    }) {
                        Text("Quitar foto")
                    }
                }
                errorEvidencia?.let { mensaje ->
                    Text(mensaje, color = CorporateRed)
                }
                if (intentoGuardar && observaciones.length > 65535) {
                    Text("Las observaciones no pueden superar 65535 caracteres.", color = CorporateRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    intentoGuardar = true
                    if (
                        cloroValidacion.error == null &&
                        phValidacion.error == null &&
                        temperaturaValidacion.error == null &&
                        turbidezValidacion.error == null &&
                        errorFechaHora == null &&
                        errorPunto == null &&
                        observaciones.length <= 65535
                    ) {
                        val cloroValidado = checkNotNull(cloroValidacion.valor)
                        onGuardar(
                            medicion.copy(
                                puntoId = puntoId,
                                fechaHora = fechaHoraChileParaGuardar(checkNotNull(fechaHoraParseada)),
                                cloroLibre = cloroValidado,
                                ph = checkNotNull(phValidacion.valor),
                                temperatura = checkNotNull(temperaturaValidacion.valor),
                                turbidez = checkNotNull(turbidezValidacion.valor),
                                estado = calcularEstado(cloroValidado),
                                observaciones = observaciones,
                                evidenciaUri = evidenciaUri?.toString()
                            )
                        )
                    }
                }
            ) {
                Text("Guardar cambios")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
