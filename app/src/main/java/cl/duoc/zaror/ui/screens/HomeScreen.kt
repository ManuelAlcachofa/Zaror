package cl.duoc.zaror.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.ui.components.DialogServidor
import cl.duoc.zaror.util.comoPesosConDecimales
import cl.duoc.zaror.viewmodel.IndicadoresViewModel
import cl.duoc.zaror.viewmodel.SesionViewModel
import cl.duoc.zaror.viewmodel.SincronizacionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    sesion: SesionViewModel,
    indicadores: IndicadoresViewModel,
    sincronizacion: SincronizacionViewModel,
    onReservas: () -> Unit,
    onFinanzas: () -> Unit,
    onInforme: () -> Unit,
    onUsuarios: () -> Unit,
    onSalir: () -> Unit
) {
    val nombre by sesion.nombre.collectAsState()
    val rol by sesion.rol.collectAsState()
    val estadoIndicadores by indicadores.estado.collectAsState()
    val mensajeSync by sincronizacion.mensaje.collectAsState()
    val sincronizando by sincronizacion.sincronizando.collectAsState()
    var mostrarServidor by remember { mutableStateOf(false) }

    // Android 13+ exige pedir permiso para mostrar notificaciones (si ya está concedido no pregunta).
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inicio") },
                actions = { TextButton(onClick = onSalir) { Text("Salir") } }
            )
        }
    ) { inner ->
        Column(Modifier.padding(inner).padding(16.dp).verticalScroll(rememberScrollState())) {
            Text("Hola, $nombre", style = MaterialTheme.typography.headlineSmall)
            Text("Perfil: ${rol?.etiqueta ?: ""}", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Indicadores económicos", style = MaterialTheme.typography.titleMedium)
                    val datos = estadoIndicadores.indicadores
                    when {
                        datos != null -> {
                            Text("UF: ${datos.uf.comoPesosConDecimales()}")
                            Text("Dólar: ${datos.dolar.comoPesosConDecimales()}")
                            Text(
                                if (estadoIndicadores.desdeCache) "Sin conexión: último valor guardado (${datos.fecha})"
                                else "Actualizado: ${datos.fecha}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        estadoIndicadores.cargando -> Text("Cargando…")
                        else -> Text("Sin conexión y sin datos guardados todavía.")
                    }
                    TextButton(onClick = indicadores::actualizar, enabled = !estadoIndicadores.cargando) {
                        Text(if (estadoIndicadores.cargando) "Actualizando…" else "Actualizar")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            Card(onClick = onReservas, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Reservas de la sede", style = MaterialTheme.typography.titleMedium)
                    Text("Solicitudes, disponibilidad y confirmaciones")
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(onClick = onFinanzas, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Finanzas y transparencia", style = MaterialTheme.typography.titleMedium)
                    Text("Ingresos, gastos y saldo de la Junta")
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(onClick = onInforme, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Informe mensual", style = MaterialTheme.typography.titleMedium)
                    Text("Rendición de cuentas mes a mes")
                }
            }
            if (rol == Rol.DIRECTIVA || rol == Rol.TESORERIA) {
                Spacer(Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Servidor", style = MaterialTheme.typography.titleMedium)
                        Text("Sincroniza usuarios, reservas y finanzas con el microservicio")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = sincronizacion::sincronizar, enabled = !sincronizando) {
                                Text(if (sincronizando) "Sincronizando…" else "Sincronizar")
                            }
                            TextButton(onClick = { mostrarServidor = true }) { Text("Dirección") }
                        }
                        mensajeSync?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            if (rol == Rol.DIRECTIVA) {
                Spacer(Modifier.height(12.dp))
                Card(onClick = onUsuarios, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Usuarios", style = MaterialTheme.typography.titleMedium)
                        Text("Crear, editar y eliminar cuentas")
                    }
                }
            }
        }
    }

    if (mostrarServidor) {
        DialogServidor(
            direccionActual = sincronizacion.direccion,
            onGuardar = {
                sincronizacion.guardarDireccion(it)
                mostrarServidor = false
            },
            onCancelar = { mostrarServidor = false }
        )
    }
}
