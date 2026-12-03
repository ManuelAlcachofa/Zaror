package cl.duoc.zaror.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import cl.duoc.zaror.util.aMillisUtcOrNull
import cl.duoc.zaror.util.comoFechaIso
import cl.duoc.zaror.util.horaTexto

/** Campo de solo lectura que al tocarlo ejecuta [onClick] (se usa para abrir los selectores). */
@Composable
private fun CampoTocable(
    valor: String,
    etiqueta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            placeholder = { Text("Toca para elegir") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        // Capa transparente que recibe el toque encima del campo.
        Box(Modifier.matchParentSize().clickable { onClick() })
    }
}

/** Campo de fecha con selector de calendario. [valor] y el resultado usan el formato AAAA-MM-DD. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoFecha(
    valor: String,
    etiqueta: String,
    onCambio: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrar by remember { mutableStateOf(false) }

    CampoTocable(valor, etiqueta, onClick = { mostrar = true }, modifier = modifier)

    if (mostrar) {
        val estado = rememberDatePickerState(initialSelectedDateMillis = valor.aMillisUtcOrNull())
        DatePickerDialog(
            onDismissRequest = { mostrar = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { onCambio(it.comoFechaIso()) }
                    mostrar = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrar = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = estado)
        }
    }
}

/** Campo de hora con reloj de 24 horas. [valor] y el resultado usan el formato HH:mm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoHora(
    valor: String,
    etiqueta: String,
    onCambio: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrar by remember { mutableStateOf(false) }

    CampoTocable(valor, etiqueta, onClick = { mostrar = true }, modifier = modifier)

    if (mostrar) {
        val partes = valor.split(":")
        val estado = rememberTimePickerState(
            initialHour = partes.getOrNull(0)?.toIntOrNull() ?: 12,
            initialMinute = partes.getOrNull(1)?.toIntOrNull() ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { mostrar = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            title = { Text(etiqueta) },
            text = { TimePicker(state = estado) },
            confirmButton = {
                TextButton(onClick = {
                    onCambio(horaTexto(estado.hour, estado.minute))
                    mostrar = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrar = false }) { Text("Cancelar") }
            }
        )
    }
}
