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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.medicioncloro.data.remote.etiqueta
import com.example.medicioncloro.data.remote.etiquetaEstadoAlerta
import com.example.medicioncloro.ui.screen.components.CorporateHeader
import com.example.medicioncloro.ui.theme.CorporateRed
import com.example.medicioncloro.ui.theme.CorporateTextDark
import com.example.medicioncloro.ui.theme.CorporateTextGray
import com.example.medicioncloro.ui.theme.RoleJefaturaPurple
import com.example.medicioncloro.ui.viewmodel.MedicionViewModel

@Composable
fun AuditoriaScreen(viewModel: MedicionViewModel) {
    val alertas by viewModel.alertasServidor.collectAsStateWithLifecycle()
    val puntos by viewModel.puntosServidor.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensajeServidor.collectAsStateWithLifecycle()
    val cargando by viewModel.cargandoServidor.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.cargarCatalogoServidor()
        viewModel.cargarAlertasServidor()
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        CorporateHeader(
            title = "Auditoría",
            subtitle = "Trazabilidad de alertas, acciones y cierres del servidor",
            lineColor = RoleJefaturaPurple
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(
                onClick = viewModel::cargarAlertasServidor,
                enabled = !cargando
            ) {
                if (cargando) {
                    CircularProgressIndicator(Modifier.width(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                }
                Spacer(Modifier.width(8.dp))
                Text("Actualizar")
            }
        }
        mensaje?.let { Text(it, color = CorporateRed) }
        if (alertas.isEmpty() && !cargando) {
            Text("No hay alertas registradas en el servicio.", color = CorporateTextGray)
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)
        ) {
            items(alertas, key = { it.id }) { alerta ->
                val punto = puntos.firstOrNull { it.id == alerta.puntoId }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            punto?.let { "${it.etiqueta()} (${it.granja})" }
                                ?: "Punto #${alerta.puntoId}",
                            fontWeight = FontWeight.Bold,
                            color = CorporateTextDark
                        )
                        Text("${alerta.tipo} · ${alerta.severidad} · ${etiquetaEstadoAlerta(alerta.estado)}")
                        Text(
                            "Detectada: ${alerta.fechaHora} · Usuario #${alerta.registradaPorUserId}",
                            color = CorporateTextGray
                        )
                        alerta.acciones.forEach { accion ->
                            Text(
                                "Acción: ${accion.descripcion} · Usuario #${accion.responsableUserId} · ${accion.registradaEn}",
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        if (alerta.estado == "CERRADA") {
                            Text(
                                "Cerrada por usuario #${alerta.cerradaPorUserId ?: "—"} · " +
                                    "${alerta.cerradaEn ?: "fecha no informada"} · " +
                                    "medición de verificación #${alerta.medicionVerificacionId ?: "—"}",
                                color = CorporateTextGray,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
