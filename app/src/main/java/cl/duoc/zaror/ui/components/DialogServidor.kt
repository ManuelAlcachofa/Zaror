package cl.duoc.zaror.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

/** Pide la dirección del servidor: en el emulador 10.0.2.2:8080; en un celular, la IP del PC en la red. */
@Composable
fun DialogServidor(direccionActual: String, onGuardar: (String) -> Unit, onCancelar: () -> Unit) {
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
