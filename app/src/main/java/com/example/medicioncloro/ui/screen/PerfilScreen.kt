package com.example.medicioncloro.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.medicioncloro.model.Rol
import com.example.medicioncloro.model.Usuario
import com.example.medicioncloro.ui.screen.components.CorporateHeader
import com.example.medicioncloro.ui.screen.components.getRoleColor
import com.example.medicioncloro.ui.theme.*

@Composable
fun PerfilScreen(
    usuario: Usuario,
    notifActivas: Boolean,
    isSaving: Boolean,
    mensaje: String?,
    isChangingPassword: Boolean,
    passwordMessage: String?,
    onCargarPerfil: () -> Unit,
    onActualizarPerfil: (String, String) -> Unit,
    onLimpiarMensaje: () -> Unit,
    onCambiarContrasena: (String, String, String) -> Unit,
    onLimpiarMensajeContrasena: () -> Unit,
    onNotifChange: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    var nombre by remember(usuario.id) { mutableStateOf(usuario.nombre) }
    var correo by remember(usuario.id) { mutableStateOf(usuario.correo) }
    var contrasenaActual by remember(usuario.id) { mutableStateOf("") }
    var nuevaContrasena by remember(usuario.id) { mutableStateOf("") }
    var confirmarContrasena by remember(usuario.id) { mutableStateOf("") }

    LaunchedEffect(usuario.id, usuario.nombre, usuario.correo) {
        nombre = usuario.nombre
        correo = usuario.correo
    }

    LaunchedEffect(usuario.id) {
        onCargarPerfil()
    }

    LaunchedEffect(passwordMessage) {
        if (passwordMessage?.startsWith("Contraseña actualizada") == true) {
            contrasenaActual = ""
            nuevaContrasena = ""
            confirmarContrasena = ""
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CorporateHeader(
            "Mi Perfil",
            "Configuración de la cuenta",
            lineColor = getRoleColor(usuario.rol)
        )

        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .size(100.dp)
                .background(CorporateLightBlue, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when (usuario.rol) {
                    Rol.OPERARIO -> Icons.Default.Engineering
                    Rol.SUPERVISOR -> Icons.Default.SupervisorAccount
                    Rol.JEFATURA -> Icons.Default.BusinessCenter
                },
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = CorporateDarkBlue
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(nombre, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = CorporateTextDark)
        Text(correo, fontSize = 14.sp, color = CorporateTextGray)

        Spacer(Modifier.height(8.dp))

        Surface(color = CorporateRed.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp)) {
            Text("Rol: ${usuario.rol.etiqueta}",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                fontWeight = FontWeight.Bold, color = CorporateRed, fontSize = 12.sp)
        }

        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = nombre,
            onValueChange = {
                nombre = it
                onLimpiarMensaje()
            },
            label = { Text("Nombre completo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = correo,
            onValueChange = {
                correo = it
                onLimpiarMensaje()
            },
            label = { Text("Correo") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { onActualizarPerfil(nombre, correo) },
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryWaterBlue)
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Guardar perfil")
            }
        }
        if (mensaje != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                mensaje,
                color = if (mensaje.startsWith("Perfil actualizado")) CorporateDarkBlue else CorporateRed,
                fontSize = 14.sp
            )
        }
        Spacer(Modifier.height(24.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Cambiar contraseña", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "Confirma tu contraseña actual para guardar una nueva.",
                    fontSize = 13.sp,
                    color = CorporateTextGray
                )
                OutlinedTextField(
                    value = contrasenaActual,
                    onValueChange = {
                        contrasenaActual = it
                        onLimpiarMensajeContrasena()
                    },
                    label = { Text("Contraseña actual") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nuevaContrasena,
                    onValueChange = {
                        nuevaContrasena = it
                        onLimpiarMensajeContrasena()
                    },
                    label = { Text("Nueva contraseña (8 a 72 caracteres)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmarContrasena,
                    onValueChange = {
                        confirmarContrasena = it
                        onLimpiarMensajeContrasena()
                    },
                    label = { Text("Confirmar nueva contraseña") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onCambiarContrasena(contrasenaActual, nuevaContrasena, confirmarContrasena)
                    },
                    enabled = !isChangingPassword,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryWaterBlue)
                ) {
                    if (isChangingPassword) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Actualizar contraseña")
                    }
                }
                if (passwordMessage != null) {
                    Text(
                        passwordMessage,
                        color = if (passwordMessage.startsWith("Contraseña actualizada")) {
                            CorporateDarkBlue
                        } else {
                            CorporateRed
                        },
                        fontSize = 14.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Notifications, contentDescription = null, tint = CorporateDarkBlue)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Notificaciones", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Avisos de valores críticos", fontSize = 12.sp, color = CorporateTextGray)
                }
                Switch(
                    checked = notifActivas,
                    onCheckedChange = onNotifChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CorporateRed)
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CorporateRed)
        ) {
            Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Cerrar sesión", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}