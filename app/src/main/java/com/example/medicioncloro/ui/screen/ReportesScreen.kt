package com.example.medicioncloro.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.medicioncloro.data.remote.PuntoApiResponse
import com.example.medicioncloro.ui.screen.components.CorporateHeader
import com.example.medicioncloro.ui.theme.CorporateRed
import com.example.medicioncloro.ui.theme.CorporateTextDark
import com.example.medicioncloro.ui.theme.CorporateTextGray
import com.example.medicioncloro.ui.theme.RoleJefaturaPurple
import com.example.medicioncloro.ui.viewmodel.MedicionViewModel
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportesScreen(viewModel: MedicionViewModel) {
    val context = LocalContext.current
    val granjas by viewModel.granjasServidor.collectAsStateWithLifecycle()
    val puntos by viewModel.puntosServidor.collectAsStateWithLifecycle()
    val reporte by viewModel.reporteServidor.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensajeServidor.collectAsStateWithLifecycle()
    val cargando by viewModel.cargandoServidor.collectAsStateWithLifecycle()
    val archivo by viewModel.archivoReporte.collectAsStateWithLifecycle()

    var granjaId by remember { mutableStateOf<Long?>(null) }
    var puntoId by remember { mutableStateOf<Long?>(null) }
    var fechaDesde by remember { mutableStateOf("") }
    var fechaHasta by remember { mutableStateOf("") }
    var menuGranjaAbierto by remember { mutableStateOf(false) }
    var menuPuntoAbierto by remember { mutableStateOf(false) }
    var errorGuardado by remember { mutableStateOf<String?>(null) }
    val puntosVisibles = puntos.filter { granjaId == null || it.granjaId == granjaId }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null && archivo != null) {
            try {
                val salida = context.contentResolver.openOutputStream(uri)
                    ?: throw IOException("No se pudo abrir el archivo de destino.")
                salida.use { it.write(archivo!!.contenido) }
                errorGuardado = null
            } catch (error: IOException) {
                errorGuardado = "No se pudo guardar el PDF: ${error.message}"
            }
        }
        viewModel.limpiarArchivoReporte()
    }
    val excelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null && archivo != null) {
            try {
                val salida = context.contentResolver.openOutputStream(uri)
                    ?: throw IOException("No se pudo abrir el archivo de destino.")
                salida.use { it.write(archivo!!.contenido) }
                errorGuardado = null
            } catch (error: IOException) {
                errorGuardado = "No se pudo guardar el Excel: ${error.message}"
            }
        }
        viewModel.limpiarArchivoReporte()
    }

    LaunchedEffect(Unit) {
        viewModel.cargarCatalogoServidor()
        viewModel.cargarReporte(null, null, null, null)
    }
    LaunchedEffect(archivo?.nombre) {
        archivo?.let {
            if (it.nombre.endsWith(".pdf")) pdfLauncher.launch(it.nombre)
            else excelLauncher.launch(it.nombre)
        }
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        CorporateHeader(
            title = "Reportes",
            subtitle = "Datos del servidor, comparaciones y exportación",
            lineColor = RoleJefaturaPurple
        )
        ExposedDropdownMenuBox(
            expanded = menuGranjaAbierto,
            onExpandedChange = { menuGranjaAbierto = it }
        ) {
            OutlinedTextField(
                value = granjas.firstOrNull { it.id == granjaId }?.nombre ?: "Todas las granjas",
                onValueChange = {},
                readOnly = true,
                label = { Text("Granja") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuGranjaAbierto) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = menuGranjaAbierto,
                onDismissRequest = { menuGranjaAbierto = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Todas las granjas") },
                    onClick = {
                        granjaId = null
                        puntoId = null
                        menuGranjaAbierto = false
                    }
                )
                granjas.forEach { granja ->
                    DropdownMenuItem(
                        text = { Text(granja.nombre) },
                        onClick = {
                            granjaId = granja.id
                            puntoId = null
                            menuGranjaAbierto = false
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        ExposedDropdownMenuBox(
            expanded = menuPuntoAbierto,
            onExpandedChange = { menuPuntoAbierto = it }
        ) {
            OutlinedTextField(
                value = puntosVisibles.firstOrNull { it.id == puntoId }?.let(::etiquetaPunto)
                    ?: "Todos los puntos",
                onValueChange = {},
                readOnly = true,
                label = { Text("Punto de medición") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuPuntoAbierto) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = menuPuntoAbierto,
                onDismissRequest = { menuPuntoAbierto = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Todos los puntos") },
                    onClick = { puntoId = null; menuPuntoAbierto = false }
                )
                puntosVisibles.forEach { punto ->
                    DropdownMenuItem(
                        text = { Text(etiquetaPunto(punto)) },
                        onClick = { puntoId = punto.id; menuPuntoAbierto = false }
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = fechaDesde,
                onValueChange = { fechaDesde = it },
                label = { Text("Desde (ISO)") },
                supportingText = { Text("2026-11-01T00:00:00") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = fechaHasta,
                onValueChange = { fechaHasta = it },
                label = { Text("Hasta (ISO)") },
                supportingText = { Text("2026-11-30T23:59:59") },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    viewModel.cargarReporte(
                        granjaId, puntoId, fechaDesde.takeIf(String::isNotBlank),
                        fechaHasta.takeIf(String::isNotBlank)
                    )
                },
                enabled = !cargando,
                modifier = Modifier.weight(1f)
            ) {
                if (cargando) CircularProgressIndicator()
                else Text("Aplicar filtros")
            }
            TextButton(
                onClick = {
                    viewModel.exportarReporte(
                        false, granjaId, puntoId,
                        fechaDesde.takeIf(String::isNotBlank),
                        fechaHasta.takeIf(String::isNotBlank)
                    )
                },
                enabled = !cargando
            ) { Text("PDF") }
            TextButton(
                onClick = {
                    viewModel.exportarReporte(
                        true, granjaId, puntoId,
                        fechaDesde.takeIf(String::isNotBlank),
                        fechaHasta.takeIf(String::isNotBlank)
                    )
                },
                enabled = !cargando
            ) { Text("Excel") }
        }
        mensaje?.let {
            Text(it, color = if (it.startsWith("No se pudo")) CorporateRed else CorporateTextDark)
        }
        errorGuardado?.let { Text(it, color = CorporateRed) }

        reporte?.let { resumen ->
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Resumen del servidor", fontWeight = FontWeight.Bold, color = CorporateTextDark)
                            Text("Mediciones: ${resumen.totalMediciones}")
                            Text("Cloro promedio: ${resumen.promedioCloroLibre} ppm")
                            Text("Cloro mínimo/máximo: ${resumen.minimoCloroLibre} / ${resumen.maximoCloroLibre} ppm")
                            Text("pH promedio: ${resumen.promedioPh} · Temperatura: ${resumen.promedioTemperatura} °C")
                            Text("Turbidez promedio: ${resumen.promedioTurbidez}")
                            Text("Estados: ${resumen.medicionesPorEstado.entries.joinToString { "${it.key}: ${it.value}" }}")
                            Text("Alertas abiertas/cerradas: ${resumen.alertasAbiertas}/${resumen.alertasCerradas}")
                            Text("Acciones correctivas: ${resumen.accionesCorrectivas}")
                        }
                    }
                }
                item {
                    Text(
                        "Comparación por punto",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(resumen.comparacionPorPunto, key = { it.puntoId }) { punto ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("${punto.codigoPunto} · ${punto.granja}", fontWeight = FontWeight.Bold)
                            Text(
                                "Total ${punto.totalMediciones} · promedio ${punto.promedioCloroLibre} · " +
                                    "mín ${punto.minimoCloroLibre} · máx ${punto.maximoCloroLibre}",
                                color = CorporateTextGray
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun etiquetaPunto(punto: PuntoApiResponse): String =
    "${punto.codigo} · ${punto.granja}"
