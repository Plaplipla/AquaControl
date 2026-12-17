package com.example.medicioncloro.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.medicioncloro.data.remote.PuntoApiResponse
import com.example.medicioncloro.data.remote.UsuarioCreateRequest
import com.example.medicioncloro.data.remote.UsuarioResponse
import com.example.medicioncloro.model.Rol
import com.example.medicioncloro.ui.screen.components.CorporateHeader
import com.example.medicioncloro.ui.theme.CorporateDarkBlue
import com.example.medicioncloro.ui.theme.CorporateRed
import com.example.medicioncloro.ui.theme.CorporateTextGray
import com.example.medicioncloro.ui.theme.CorporateTextDark
import com.example.medicioncloro.ui.theme.PrimaryWaterBlue
import com.example.medicioncloro.ui.viewmodel.UsuariosAdminViewModel

@Composable
fun UsuariosScreen(viewModel: UsuariosAdminViewModel) {
    val state by viewModel.state.collectAsState()
    var mostrarFormulario by remember { mutableStateOf(false) }
    var usuarioEditando by remember { mutableStateOf<UsuarioResponse?>(null) }
    var usuarioParaDesactivar by remember { mutableStateOf<UsuarioResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.cargarUsuarios()
        viewModel.cargarCatalogos()
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        CorporateHeader("Usuarios", "Cuentas, roles, granjas y puntos asignados")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    usuarioEditando = null
                    mostrarFormulario = true
                    viewModel.limpiarMensajes()
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Agregar")
            }
            OutlinedButton(
                onClick = { viewModel.cargarUsuarios() },
                enabled = !state.isLoading,
                modifier = Modifier.weight(1f)
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Actualizar")
                }
            }
        }

        state.error?.let {
            Text(it, color = CorporateRed, modifier = Modifier.padding(vertical = 12.dp))
        }
        state.mensaje?.let {
            Text(it, color = CorporateDarkBlue, modifier = Modifier.padding(vertical = 12.dp))
        }

        if (state.usuarios.isEmpty() && !state.isLoading && state.error == null) {
            Text(
                "No hay usuarios registrados.",
                color = CorporateTextGray,
                modifier = Modifier.padding(top = 24.dp)
            )
        }

        state.usuarios.forEach { usuario ->
            UsuarioAdminCard(
                usuario = usuario,
                onEditar = {
                    usuarioEditando = usuario
                    mostrarFormulario = true
                    viewModel.limpiarMensajes()
                },
                onDesactivar = {
                    usuarioParaDesactivar = usuario
                    viewModel.limpiarMensajes()
                }
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    if (mostrarFormulario) {
        UsuarioFormDialog(
            usuario = usuarioEditando,
            granjasDisponibles = state.granjas,
            puntosDisponibles = state.puntos,
            isSaving = state.isSaving,
            onDismiss = { mostrarFormulario = false },
            onSave = { request, activo ->
                viewModel.guardarUsuario(usuarioEditando?.id, request, activo)
                mostrarFormulario = false
            }
        )
    }

    usuarioParaDesactivar?.let { usuario ->
        AlertDialog(
            onDismissRequest = { usuarioParaDesactivar = null },
            title = { Text("Desactivar usuario") },
            text = { Text("¿Quieres desactivar la cuenta de ${usuario.nombre}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.desactivarUsuario(usuario.id)
                        usuarioParaDesactivar = null
                    }
                ) {
                    Text("Desactivar", color = CorporateRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { usuarioParaDesactivar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun UsuarioAdminCard(
    usuario: UsuarioResponse,
    onEditar: () -> Unit,
    onDesactivar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(usuario.nombre, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CorporateTextDark)
                    Text(usuario.correo, fontSize = 14.sp, color = CorporateTextGray)
                }
                Text(
                    if (usuario.activo) "Activo" else "Inactivo",
                    color = if (usuario.activo) PrimaryWaterBlue else CorporateRed,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("Rol: ${rolLabel(usuario.rol)}", color = CorporateDarkBlue)
            Text(
                "Granjas: ${usuario.granjaIds.takeIf { it.isNotEmpty() }?.joinToString() ?: "Sin asignar"}",
                color = CorporateTextGray
            )
            Text(
                "Puntos: ${usuario.puntoIds.takeIf { it.isNotEmpty() }?.joinToString() ?: "Sin asignar"}",
                color = CorporateTextGray
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEditar) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar ${usuario.nombre}")
                }
                if (usuario.activo) {
                    IconButton(onClick = onDesactivar) {
                        Icon(
                            Icons.Default.PersonOff,
                            contentDescription = "Desactivar ${usuario.nombre}",
                            tint = CorporateRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UsuarioFormDialog(
    usuario: UsuarioResponse?,
    granjasDisponibles: List<com.example.medicioncloro.data.remote.GranjaApiResponse>,
    puntosDisponibles: List<com.example.medicioncloro.data.remote.PuntoApiResponse>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (UsuarioCreateRequest, Boolean) -> Unit
) {
    var nombre by remember(usuario?.id) { mutableStateOf(usuario?.nombre.orEmpty()) }
    var correo by remember(usuario?.id) { mutableStateOf(usuario?.correo.orEmpty()) }
    var contrasena by remember(usuario?.id) { mutableStateOf("") }
    var confirmarContrasena by remember(usuario?.id) { mutableStateOf("") }
    var rol by remember(usuario?.id) {
        mutableStateOf(usuario?.rol?.let(::rolFromCode) ?: Rol.OPERARIO)
    }
    var granjas by remember(usuario?.id) { mutableStateOf(usuario?.granjaIds.orEmpty()) }
    var puntos by remember(usuario?.id) { mutableStateOf(usuario?.puntoIds.orEmpty()) }
    var activo by remember(usuario?.id) { mutableStateOf(usuario?.activo ?: true) }
    var rolMenuAbierto by remember { mutableStateOf(false) }
    var errorFormulario by remember { mutableStateOf<String?>(null) }
    val puntosVisibles = puntosDeGranjasSeleccionadas(puntosDisponibles, granjas)
    val puntosAsignadosValidos =
        conservarPuntosDeGranjasSeleccionadas(puntosDisponibles, granjas, puntos)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (usuario == null) "Agregar usuario" else "Editar usuario") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre completo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = correo,
                    onValueChange = { correo = it },
                    label = { Text("Correo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contrasena,
                    onValueChange = {
                        contrasena = it
                        errorFormulario = null
                    },
                    label = {
                        Text(if (usuario == null) "Contraseña inicial" else "Restablecer contraseña (opcional)")
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (usuario != null) {
                    Text(
                        "Déjala vacía para conservar la contraseña actual. Comunica la nueva clave al usuario por un canal seguro.",
                        color = CorporateTextGray,
                        fontSize = 12.sp
                    )
                    if (contrasena.isNotBlank()) {
                        OutlinedTextField(
                            value = confirmarContrasena,
                            onValueChange = {
                                confirmarContrasena = it
                                errorFormulario = null
                            },
                            label = { Text("Confirmar nueva contraseña") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Box {
                    OutlinedButton(onClick = { rolMenuAbierto = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Rol: ${rol.etiqueta}")
                    }
                    DropdownMenu(
                        expanded = rolMenuAbierto,
                        onDismissRequest = { rolMenuAbierto = false }
                    ) {
                        Rol.entries.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion.etiqueta) },
                                onClick = {
                                    rol = opcion
                                    rolMenuAbierto = false
                                }
                            )
                        }
                    }
                }
                Text("Granjas asignadas", fontWeight = FontWeight.Bold)
                if (granjasDisponibles.isEmpty()) {
                    Text("No hay granjas del catálogo disponibles.", color = CorporateRed)
                }
                granjasDisponibles.forEach { granja ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = granja.id in granjas,
                            onCheckedChange = { seleccionada ->
                                val granjasActualizadas = if (seleccionada) granjas + granja.id
                                else granjas - granja.id
                                granjas = granjasActualizadas
                                puntos = conservarPuntosDeGranjasSeleccionadas(
                                    puntosDisponibles,
                                    granjasActualizadas,
                                    puntos
                                )
                            }
                        )
                        Text("${granja.nombre} (${granja.codigo})")
                    }
                }
                Text("Puntos asignados", fontWeight = FontWeight.Bold)
                if (granjas.isEmpty()) {
                    Text("Selecciona una o más granjas para ver sus puntos.", color = CorporateTextGray)
                } else if (puntosDisponibles.isEmpty()) {
                    Text("No hay puntos del catálogo disponibles.", color = CorporateRed)
                } else if (puntosVisibles.isEmpty()) {
                    Text("No hay puntos para las granjas seleccionadas.", color = CorporateTextGray)
                }
                puntosVisibles.forEach { punto ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = punto.id in puntos,
                            onCheckedChange = { seleccionada ->
                                puntos = if (seleccionada) puntos + punto.id
                                else puntos - punto.id
                            }
                        )
                        Text("${punto.codigo} · ${punto.granja}")
                    }
                }
                if (usuario != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Cuenta activa", modifier = Modifier.weight(1f))
                        Switch(checked = activo, onCheckedChange = { activo = it })
                    }
                }
                errorFormulario?.let { Text(it, color = CorporateRed) }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    when {
                        nombre.isBlank() || correo.isBlank() ->
                            errorFormulario = "Completa el nombre y el correo."
                        (usuario == null || contrasena.isNotBlank()) && contrasena.length !in 8..72 ->
                            errorFormulario = "La contraseña debe tener entre 8 y 72 caracteres."
                        usuario != null && contrasena.isNotBlank() &&
                            contrasena != confirmarContrasena ->
                            errorFormulario = "Las contraseñas no coinciden."
                        rol == Rol.OPERARIO && granjas.isEmpty() ->
                            errorFormulario = "Asigna al operario al menos una granja."
                        rol == Rol.SUPERVISOR && granjas.isEmpty() ->
                            errorFormulario = "Selecciona al menos una granja para mostrar sus puntos."
                        rol == Rol.SUPERVISOR && puntosAsignadosValidos.isEmpty() ->
                            errorFormulario = "Asigna al supervisor al menos un punto de las granjas seleccionadas."
                        else -> onSave(
                            UsuarioCreateRequest(
                                nombre = nombre.trim(),
                                correo = correo.trim(),
                                contrasena = contrasena,
                                rol = rol.name,
                                granjaIds = granjas.toList(),
                                puntoIds = puntosAsignadosValidos
                            ),
                            activo
                        )
                    }
                }
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Guardar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancelar")
            }
        }
    )
}

private fun rolFromCode(code: String): Rol =
    Rol.entries.firstOrNull { it.name == code } ?: Rol.OPERARIO

private fun rolLabel(code: String): String =
    rolFromCode(code).etiqueta

internal fun puntosDeGranjasSeleccionadas(
    puntosDisponibles: List<PuntoApiResponse>,
    granjaIds: Collection<Long>
): List<PuntoApiResponse> {
    val granjasSeleccionadas = granjaIds.toSet()
    return puntosDisponibles.filter { it.granjaId in granjasSeleccionadas }
}

internal fun conservarPuntosDeGranjasSeleccionadas(
    puntosDisponibles: List<PuntoApiResponse>,
    granjaIds: Collection<Long>,
    puntoIdsSeleccionados: Collection<Long>
): List<Long> {
    val puntosPermitidos = puntosDeGranjasSeleccionadas(puntosDisponibles, granjaIds)
        .map { it.id }
        .toSet()
    return puntoIdsSeleccionados.filter { it in puntosPermitidos }
}
