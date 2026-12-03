package cl.duoc.zaror.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cl.duoc.zaror.model.InformeMensual
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.ResumenFinanciero
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.util.GeneradorInforme
import cl.duoc.zaror.util.comoPesos
import cl.duoc.zaror.viewmodel.InformeViewModel
import cl.duoc.zaror.viewmodel.SesionViewModel

/** Informe financiero por mes. Todos lo pueden consultar; tesorería y directiva pueden compartirlo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InformeScreen(
    sesion: SesionViewModel,
    vm: InformeViewModel,
    onVolver: () -> Unit
) {
    val rol by sesion.rol.collectAsState()
    val informe by vm.informe.collectAsState()
    val contexto = LocalContext.current

    val puedeCompartir = rol == Rol.TESORERIA || rol == Rol.DIRECTIVA

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Informe mensual") },
                navigationIcon = { TextButton(onClick = onVolver) { Text("Volver") } }
            )
        }
    ) { inner ->
        Column(Modifier.padding(inner).padding(horizontal = 16.dp)) {
            SelectorMes(
                mes = informe.mes,
                onAnterior = vm::mesAnterior,
                onSiguiente = vm::mesSiguiente,
                onActual = vm::irAlMesActual
            )
            ResumenMesCard(informe.resumen)

            LazyColumn(
                modifier = Modifier.weight(1f).padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Sin claves (key) a propósito: los títulos y los movimientos comparten la misma lista.
                if (informe.estaVacio) {
                    item {
                        Text(
                            "No hay movimientos registrados en este mes.",
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                } else {
                    if (informe.listaIngresos.isNotEmpty()) {
                        item { Text("Ingresos", style = MaterialTheme.typography.titleMedium) }
                        items(informe.listaIngresos) { LineaMovimiento(it) }
                    }
                    if (informe.listaGastos.isNotEmpty()) {
                        item { Text("Gastos", style = MaterialTheme.typography.titleMedium) }
                        items(informe.listaGastos) { LineaMovimiento(it) }
                    }
                }
            }

            if (puedeCompartir) {
                Button(
                    onClick = { compartirInforme(contexto, informe) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                ) {
                    Text("Compartir informe")
                }
            }
        }
    }
}

@Composable
private fun SelectorMes(
    mes: String,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onActual: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onAnterior) { Text("‹") }
            Text(GeneradorInforme.nombreMes(mes), style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = onSiguiente) { Text("›") }
        }
        TextButton(onClick = onActual, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Ir al mes actual")
        }
    }
}

@Composable
private fun ResumenMesCard(resumen: ResumenFinanciero) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Ingresos: ${resumen.ingresos.comoPesos()}")
            Text("Gastos: ${resumen.gastos.comoPesos()}")
            Text("Saldo del mes: ${resumen.saldo.comoPesos()}", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun LineaMovimiento(m: Movimiento) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(m.concepto, style = MaterialTheme.typography.titleSmall)
                Text(m.fecha, style = MaterialTheme.typography.bodySmall)
            }
            Text(m.monto.comoPesos(), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Abre el menú de compartir de Android con el informe en texto plano. */
private fun compartirInforme(contexto: Context, informe: InformeMensual) {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Informe financiero ${GeneradorInforme.nombreMes(informe.mes)}")
        putExtra(Intent.EXTRA_TEXT, GeneradorInforme.comoTexto(informe))
    }
    val selector = Intent.createChooser(envio, "Compartir informe")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    contexto.startActivity(selector)
}
