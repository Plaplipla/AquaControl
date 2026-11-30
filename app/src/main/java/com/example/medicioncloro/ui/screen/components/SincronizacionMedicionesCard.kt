package com.example.medicioncloro.ui.screen.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.medicioncloro.ui.theme.CorporateRed
import com.example.medicioncloro.ui.theme.StatusWarning
import com.example.medicioncloro.ui.viewmodel.MedicionViewModel

@Composable
fun SincronizacionMedicionesCard(
    viewModel: MedicionViewModel,
    usuarioId: Long,
    nombreUsuario: String,
    pendientes: Int
) {
    val estadoApi by viewModel.estadoApi.collectAsStateWithLifecycle()
    if (pendientes == 0 && !estadoApi.trabajando && !estadoApi.error) return

    val color = if (estadoApi.error) CorporateRed else StatusWarning
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CloudOff, contentDescription = null, tint = color)
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    if (pendientes > 0) "$pendientes medición(es) pendientes" else "Sincronización",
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
            Button(
                onClick = {
                    viewModel.sincronizarYActualizarMediciones(usuarioId, nombreUsuario)
                },
                enabled = (pendientes > 0 || estadoApi.error) && !estadoApi.trabajando,
                colors = ButtonDefaults.buttonColors(containerColor = color),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    when {
                        estadoApi.trabajando -> "Conectando…"
                        pendientes > 0 -> "Sincronizar"
                        else -> "Reintentar"
                    },
                    color = Color.White
                )
            }
        }
    }
}
