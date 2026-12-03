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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import cl.duoc.zaror.model.EstadoReserva
import cl.duoc.zaror.model.Reserva
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.ui.components.CampoFecha
import cl.duoc.zaror.ui.components.CampoHora
import cl.duoc.zaror.viewmodel.ReservasViewModel
import cl.duoc.zaror.viewmodel.SesionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReservasScreen(
    sesion: SesionViewModel,
    vm: ReservasViewModel,
    onVolver: () -> Unit
) {
    val rol by sesion.rol.collectAsState()
    val nombre by sesion.nombre.collectAsState()
    val usuarioId by sesion.usuarioId.collectAsState()
    val todasLasReservas by vm.reservas.collectAsState()
    val error by vm.error.collectAsState()

    var mostrarForm by remember { mutableStateOf(false) }
    var enEdicion by remember { mutableStateOf<Reserva?>(null) }
    var porEliminar by remember { mutableStateOf<Reserva?>(null) }

    LaunchedEffect(Unit) { vm.limpiarError() }

    // Un vecino solo ve sus propias solicitudes; directiva y tesorería ven todas.
    val reservas = if (rol == Rol.VECINO) {
        todasLasReservas.filter { it.usuarioId == usuarioId }
    } else {
        todasLasReservas
    }

    val puedeSolicitar = rol == Rol.VECINO || rol == Rol.DIRECTIVA
    val puedeGestionar = rol == Rol.DIRECTIVA

    // La directiva modifica cualquier reserva; el vecino solo las suyas mientras estén pendientes.
    fun puedeModificar(reserva: Reserva): Boolean = when (rol) {
        Rol.DIRECTIVA -> true
        Rol.VECINO -> reserva.usuarioId == usuarioId && reserva.estado == EstadoReserva.PENDIENTE
        else -> false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reservas") },
                navigationIcon = { TextButton(onClick = onVolver) { Text("Volver") } }
            )
        },
        floatingActionButton = {
            if (puedeSolicitar) {
                FloatingActionButton(onClick = {
                    vm.limpiarError()
                    enEdicion = null
                    mostrarForm = true
                }) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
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
            if (reservas.isEmpty()) {
                Text("No hay reservas para mostrar.", modifier = Modifier.padding(top = 16.dp))
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(reservas, key = { it.id }) { reserva ->
                    ReservaCard(
                        reserva = reserva,
                        puedeGestionar = puedeGestionar,
                        puedeModificar = puedeModificar(reserva),
                        onConfirmar = { vm.confirmar(reserva.id) },
                        onRechazar = { vm.rechazar(reserva.id) },
                        onEditar = {
                            vm.limpiarError()
                            enEdicion = reserva
                            mostrarForm = true
                        },
                        onEliminar = { porEliminar = reserva }
                    )
                }
            }
        }
    }

    if (mostrarForm) {
        FormReserva(
            inicial = enEdicion,
            error = error,
            onCancelar = { mostrarForm = false },
            onGuardar = { fecha, ini, fin, motivo ->
                val alTerminar = { mostrarForm = false }
                val reserva = enEdicion
                if (reserva == null) {
                    vm.solicitar(usuarioId, nombre, fecha, ini, fin, motivo, alTerminar)
                } else {
                    vm.editar(reserva.id, fecha, ini, fin, motivo, alTerminar)
                }
            }
        )
    }

    porEliminar?.let { reserva ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar reserva") },
            text = { Text("¿Seguro que quieres eliminar \"${reserva.motivo}\" del ${reserva.fecha}?") },
            confirmButton = {
                TextButton(onClick = {
                    vm.eliminar(reserva.id)
                    porEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun ReservaCard(
    reserva: Reserva,
    puedeGestionar: Boolean,
    puedeModificar: Boolean,
    onConfirmar: () -> Unit,
    onRechazar: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(reserva.motivo, style = MaterialTheme.typography.titleMedium)
            Text("${reserva.fecha} · ${reserva.horaInicio} a ${reserva.horaFin}")
            Text("Solicitante: ${reserva.vecino}")
            Text("Estado: ${reserva.estado.etiqueta}", style = MaterialTheme.typography.labelLarge)
            if (puedeGestionar && reserva.estado == EstadoReserva.PENDIENTE) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Button(onClick = onConfirmar) { Text("Confirmar") }
                    OutlinedButton(onClick = onRechazar) { Text("Rechazar") }
                }
            }
            if (puedeModificar) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onEditar) { Text("Editar") }
                    TextButton(onClick = onEliminar) { Text("Eliminar") }
                }
            }
        }
    }
}

/** Formulario para solicitar una reserva nueva ([inicial] es null) o editar una existente. */
@Composable
private fun FormReserva(
    inicial: Reserva?,
    error: String?,
    onCancelar: () -> Unit,
    onGuardar: (fecha: String, inicio: String, fin: String, motivo: String) -> Unit
) {
    var fecha by remember { mutableStateOf(inicial?.fecha ?: "") }
    var inicio by remember { mutableStateOf(inicial?.horaInicio ?: "") }
    var fin by remember { mutableStateOf(inicial?.horaFin ?: "") }
    var motivo by remember { mutableStateOf(inicial?.motivo ?: "") }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(if (inicial == null) "Solicitar arriendo" else "Editar reserva") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                CampoFecha(valor = fecha, etiqueta = "Fecha", onCambio = { fecha = it })
                CampoHora(valor = inicio, etiqueta = "Hora de inicio", onCambio = { inicio = it })
                CampoHora(valor = fin, etiqueta = "Hora de término", onCambio = { fin = it })
                OutlinedTextField(
                    value = motivo,
                    onValueChange = { motivo = it },
                    label = { Text("Motivo") }
                )
                if (inicial != null && inicial.estado == EstadoReserva.CONFIRMADA) {
                    Text(
                        "Al guardar, la reserva volverá a estado Pendiente.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(fecha, inicio, fin, motivo) }) {
                Text(if (inicial == null) "Enviar" else "Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}
