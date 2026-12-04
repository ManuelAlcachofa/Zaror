package cl.duoc.zaror.ui.screens

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.ResumenFinanciero
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.model.TipoMovimiento
import cl.duoc.zaror.ui.components.CampoFecha
import cl.duoc.zaror.util.AlmacenComprobantes
import cl.duoc.zaror.util.Comprobantes
import cl.duoc.zaror.util.comoPesos
import cl.duoc.zaror.viewmodel.FinanzasViewModel
import cl.duoc.zaror.viewmodel.SesionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanzasScreen(
    sesion: SesionViewModel,
    vm: FinanzasViewModel,
    onVolver: () -> Unit
) {
    val rol by sesion.rol.collectAsState()
    val movimientos by vm.movimientos.collectAsState()
    val resumen by vm.resumen.collectAsState()
    val error by vm.error.collectAsState()

    var mostrarForm by remember { mutableStateOf(false) }
    var enEdicion by remember { mutableStateOf<Movimiento?>(null) }
    var porEliminar by remember { mutableStateOf<Movimiento?>(null) }
    var verComprobante by remember { mutableStateOf<String?>(null) }
    var mostrarServidor by remember { mutableStateOf(false) }
    val mensajeSync by vm.mensajeSync.collectAsState()
    val sincronizando by vm.sincronizando.collectAsState()

    LaunchedEffect(Unit) { vm.limpiarError() }

    // Todos pueden consultar las finanzas (transparencia); solo tesorería las modifica.
    val puedeModificar = rol == Rol.TESORERIA

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Finanzas") },
                navigationIcon = { TextButton(onClick = onVolver) { Text("Volver") } }
            )
        },
        floatingActionButton = {
            if (puedeModificar) {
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
            ResumenCard(resumen)
            if (puedeModificar) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = vm::sincronizar, enabled = !sincronizando) {
                        Text(if (sincronizando) "Sincronizando…" else "Sincronizar con servidor")
                    }
                    TextButton(onClick = { mostrarServidor = true }) { Text("Servidor") }
                }
                mensajeSync?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            Text(
                "Movimientos",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(movimientos, key = { it.id }) { movimiento ->
                    MovimientoItem(
                        m = movimiento,
                        puedeModificar = puedeModificar,
                        onEditar = {
                            vm.limpiarError()
                            enEdicion = movimiento
                            mostrarForm = true
                        },
                        onEliminar = { porEliminar = movimiento },
                        onVerComprobante = { verComprobante = movimiento.comprobante }
                    )
                }
            }
        }
    }

    if (mostrarForm) {
        FormMovimiento(
            inicial = enEdicion,
            error = error,
            almacen = vm.almacen,
            onCancelar = { tomadas ->
                // Se descartan las fotos tomadas durante este formulario.
                tomadas.forEach { vm.almacen.borrar(it) }
                mostrarForm = false
            },
            onGuardar = { tipo, concepto, monto, fecha, comprobante, tomadas ->
                val movimiento = enEdicion
                val alTerminar = {
                    // Se borran las fotos tomadas que no quedaron y la foto antigua si fue reemplazada o quitada.
                    Comprobantes.sobrantes(tomadas, comprobante).forEach { vm.almacen.borrar(it) }
                    val original = movimiento?.comprobante
                    if (original != null && original != comprobante) vm.almacen.borrar(original)
                    mostrarForm = false
                }
                if (movimiento == null) {
                    vm.registrar(tipo, concepto, monto, fecha, comprobante, alTerminar)
                } else {
                    vm.editar(movimiento.id, tipo, concepto, monto, fecha, comprobante, alTerminar)
                }
            }
        )
    }

    porEliminar?.let { movimiento ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar movimiento") },
            text = { Text("¿Seguro que quieres eliminar \"${movimiento.concepto}\" por ${movimiento.monto.comoPesos()}?") },
            confirmButton = {
                TextButton(onClick = {
                    vm.eliminar(movimiento)
                    porEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }

    if (mostrarServidor) {
        DialogServidor(
            direccionActual = vm.direccionServidor,
            onGuardar = {
                vm.guardarDireccionServidor(it)
                mostrarServidor = false
            },
            onCancelar = { mostrarServidor = false }
        )
    }

    verComprobante?.let { nombre ->
        DialogComprobante(nombre, vm.almacen, onCerrar = { verComprobante = null })
    }
}

/** Pide la dirección del servidor: en el emulador 10.0.2.2:8080; en un celular, la IP del PC en la red. */
@Composable
private fun DialogServidor(direccionActual: String, onGuardar: (String) -> Unit, onCancelar: () -> Unit) {
    var direccion by remember { mutableStateOf(direccionActual) }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Dirección del servidor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = direccion,
                    onValueChange = { direccion = it },
                    label = { Text("IP:puerto") },
                    singleLine = true
                )
                Text(
                    "Emulador: 10.0.2.2:8080. Celular: la IP de tu PC, por ejemplo 192.168.1.5:8080.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = { TextButton(onClick = { onGuardar(direccion) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

/** Carga la foto fuera del hilo principal; null mientras carga o si el archivo ya no existe. */
@Composable
private fun cargarFoto(nombre: String?, almacen: AlmacenComprobantes): Bitmap? =
    produceState<Bitmap?>(initialValue = null, nombre) {
        value = withContext(Dispatchers.IO) { almacen.cargar(nombre) }
    }.value

@Composable
private fun DialogComprobante(nombre: String, almacen: AlmacenComprobantes, onCerrar: () -> Unit) {
    val foto = cargarFoto(nombre, almacen)
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Comprobante") },
        text = {
            if (foto != null) {
                Image(
                    bitmap = foto.asImageBitmap(),
                    contentDescription = "Foto del comprobante",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text("Cargando o no disponible…")
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cerrar") } }
    )
}

@Composable
private fun ResumenCard(resumen: ResumenFinanciero) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Resumen", style = MaterialTheme.typography.titleMedium)
            Text("Ingresos: ${resumen.ingresos.comoPesos()}")
            Text("Gastos: ${resumen.gastos.comoPesos()}")
            Text("Saldo: ${resumen.saldo.comoPesos()}", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun MovimientoItem(
    m: Movimiento,
    puedeModificar: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onVerComprobante: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(m.concepto, style = MaterialTheme.typography.titleSmall)
                    Text("${m.tipo.etiqueta} · ${m.fecha}", style = MaterialTheme.typography.bodySmall)
                }
                val signo = if (m.tipo == TipoMovimiento.INGRESO) "+" else "-"
                Text("$signo${m.monto.comoPesos()}", style = MaterialTheme.typography.titleMedium)
            }
            if (m.comprobante != null) {
                TextButton(onClick = onVerComprobante) { Text("Ver comprobante") }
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

/** Formulario para registrar un movimiento nuevo ([inicial] es null) o editar uno existente. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormMovimiento(
    inicial: Movimiento?,
    error: String?,
    almacen: AlmacenComprobantes,
    onCancelar: (tomadas: List<String>) -> Unit,
    onGuardar: (
        tipo: TipoMovimiento, concepto: String, monto: String, fecha: String,
        comprobante: String?, tomadas: List<String>
    ) -> Unit
) {
    var tipo by remember { mutableStateOf(inicial?.tipo ?: TipoMovimiento.INGRESO) }
    var concepto by remember { mutableStateOf(inicial?.concepto ?: "") }
    var monto by remember { mutableStateOf(inicial?.monto?.toString() ?: "") }
    var fecha by remember { mutableStateOf(inicial?.fecha ?: "") }

    // Foto elegida, fotos tomadas en este formulario y foto en curso (sobreviven a rotar la pantalla).
    var comprobante by rememberSaveable { mutableStateOf(inicial?.comprobante) }
    var tomadas by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var pendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var errorFoto by remember { mutableStateOf<String?>(null) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        val nombre = pendiente
        pendiente = null
        if (nombre != null) {
            if (exito && almacen.existe(nombre)) {
                comprobante = nombre
                tomadas = tomadas + nombre
            } else {
                almacen.borrar(nombre) // el usuario canceló la cámara
            }
        }
    }
    val tomarFoto = {
        errorFoto = null
        val nombre = almacen.nombreNuevo()
        pendiente = nombre
        try {
            camara.launch(almacen.uriParaCamara(nombre))
        } catch (e: ActivityNotFoundException) {
            pendiente = null
            errorFoto = "No se encontró una app de cámara en este dispositivo"
        }
    }
    val foto = cargarFoto(comprobante, almacen)

    AlertDialog(
        onDismissRequest = { onCancelar(tomadas) },
        title = { Text(if (inicial == null) "Registrar movimiento" else "Editar movimiento") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TipoMovimiento.values().forEach { t ->
                        FilterChip(
                            selected = tipo == t,
                            onClick = { tipo = t },
                            label = { Text(t.etiqueta) }
                        )
                    }
                }
                OutlinedTextField(
                    value = concepto,
                    onValueChange = { concepto = it },
                    label = { Text("Concepto") }
                )
                OutlinedTextField(
                    value = monto,
                    onValueChange = { monto = it },
                    label = { Text("Monto (CLP)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                CampoFecha(valor = fecha, etiqueta = "Fecha", onCambio = { fecha = it })

                Text("Comprobante (opcional)", style = MaterialTheme.typography.titleSmall)
                if (foto != null) {
                    Image(
                        bitmap = foto.asImageBitmap(),
                        contentDescription = "Foto del comprobante",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { tomarFoto() }) {
                        Text(if (comprobante == null) "Tomar foto" else "Cambiar foto")
                    }
                    if (comprobante != null) {
                        TextButton(onClick = { comprobante = null }) { Text("Quitar") }
                    }
                }
                if (errorFoto != null) {
                    Text(errorFoto!!, color = MaterialTheme.colorScheme.error)
                }
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(tipo, concepto, monto.trim(), fecha, comprobante, tomadas) }) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = { onCancelar(tomadas) }) { Text("Cancelar") } }
    )
}
