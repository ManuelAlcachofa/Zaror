package cl.duoc.zaror.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.model.Usuario
import cl.duoc.zaror.viewmodel.SesionViewModel
import cl.duoc.zaror.viewmodel.UsuariosViewModel

/** Administración de cuentas. Solo se llega a esta pantalla con el perfil de directiva. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsuariosScreen(
    sesion: SesionViewModel,
    vm: UsuariosViewModel,
    onVolver: () -> Unit
) {
    val usuarioActualId by sesion.usuarioId.collectAsState()
    val usuarios by vm.usuarios.collectAsState()
    val error by vm.error.collectAsState()

    var mostrarForm by remember { mutableStateOf(false) }
    var enEdicion by remember { mutableStateOf<Usuario?>(null) }
    var porEliminar by remember { mutableStateOf<Usuario?>(null) }

    LaunchedEffect(Unit) { vm.limpiarError() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Usuarios") },
                navigationIcon = { TextButton(onClick = onVolver) { Text("Volver") } }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                vm.limpiarError()
                enEdicion = null
                mostrarForm = true
            }) {
                Text("+", style = MaterialTheme.typography.headlineMedium)
            }
        }
    ) { inner ->
        Column(Modifier.padding(inner).padding(horizontal = 16.dp)) {
            if (!mostrarForm && error != null) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    TextButton(onClick = vm::limpiarError) { Text("Cerrar") }
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(usuarios, key = { it.id }) { usuario ->
                    UsuarioCard(
                        usuario = usuario,
                        esElMismo = usuario.id == usuarioActualId,
                        onEditar = {
                            vm.limpiarError()
                            enEdicion = usuario
                            mostrarForm = true
                        },
                        onEliminar = { porEliminar = usuario }
                    )
                }
            }
        }
    }

    if (mostrarForm) {
        FormUsuario(
            inicial = enEdicion,
            error = error,
            onCancelar = { mostrarForm = false },
            onGuardar = { nombre, nombreUsuario, clave, rol ->
                val alTerminar = { mostrarForm = false }
                val usuario = enEdicion
                if (usuario == null) {
                    vm.crear(nombre, nombreUsuario, clave, rol, alTerminar)
                } else {
                    vm.editar(usuario.id, nombre, rol, clave, alTerminar)
                }
            }
        )
    }

    porEliminar?.let { usuario ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar usuario") },
            text = { Text("¿Seguro que quieres eliminar a ${usuario.nombre} (${usuario.nombreUsuario})?") },
            confirmButton = {
                TextButton(onClick = {
                    vm.eliminar(usuario.id)
                    porEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun UsuarioCard(
    usuario: Usuario,
    esElMismo: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                if (esElMismo) "${usuario.nombre} (tú)" else usuario.nombre,
                style = MaterialTheme.typography.titleMedium
            )
            Text("Usuario: ${usuario.nombreUsuario}")
            Text("Perfil: ${usuario.rol.etiqueta}", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEditar) { Text("Editar") }
                // Nadie puede eliminar su propia cuenta mientras tiene la sesión abierta.
                if (!esElMismo) {
                    TextButton(onClick = onEliminar) { Text("Eliminar") }
                }
            }
        }
    }
}

/** Formulario para crear un usuario ([inicial] es null) o editar uno existente. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormUsuario(
    inicial: Usuario?,
    error: String?,
    onCancelar: () -> Unit,
    onGuardar: (nombre: String, nombreUsuario: String, clave: String, rol: Rol) -> Unit
) {
    var nombre by remember { mutableStateOf(inicial?.nombre ?: "") }
    var nombreUsuario by remember { mutableStateOf(inicial?.nombreUsuario ?: "") }
    var clave by remember { mutableStateOf("") }
    var rol by remember { mutableStateOf(inicial?.rol ?: Rol.VECINO) }
    val editando = inicial != null

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(if (editando) "Editar usuario" else "Crear usuario") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = nombreUsuario,
                    onValueChange = { nombreUsuario = it },
                    label = { Text("Usuario") },
                    singleLine = true,
                    readOnly = editando,       // el nombre de usuario no se puede cambiar
                    enabled = !editando
                )
                OutlinedTextField(
                    value = clave,
                    onValueChange = { clave = it },
                    label = { Text(if (editando) "Nueva contraseña (opcional)" else "Contraseña") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                Text("Perfil", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Rol.values().forEach { r ->
                        FilterChip(
                            selected = rol == r,
                            onClick = { rol = r },
                            label = { Text(r.etiqueta) }
                        )
                    }
                }
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(nombre, nombreUsuario, clave, rol) }) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}
