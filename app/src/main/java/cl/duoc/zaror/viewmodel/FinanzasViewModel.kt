package cl.duoc.zaror.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.zaror.data.Repositorio
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.ResumenFinanciero
import cl.duoc.zaror.model.TipoMovimiento
import cl.duoc.zaror.util.AlmacenComprobantes
import cl.duoc.zaror.util.Notificador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FinanzasViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repositorio.crear(app)

    /** Almacén de fotos; la pantalla lo usa para crear, mostrar y descartar comprobantes. */
    val almacen = AlmacenComprobantes(app)
    private val notificador = Notificador(app)

    val movimientos = repo.movimientos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val resumen: StateFlow<ResumenFinanciero> = repo.movimientos
        .map { lista -> ResumenFinanciero.desde(lista) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ResumenFinanciero(0, 0))

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** Devuelve el monto como número si el formulario es válido; si no, deja el mensaje en [error]. */
    private fun validar(concepto: String, montoTexto: String, fecha: String): Int? {
        val monto = montoTexto.toIntOrNull()
        val mensaje = when {
            concepto.isBlank() -> "Indica el concepto"
            monto == null || monto <= 0 -> "El monto debe ser un número mayor a 0"
            fecha.isBlank() -> "Selecciona la fecha"
            else -> null
        }
        _error.value = mensaje
        return if (mensaje == null) monto else null
    }

    /** Valida y guarda el movimiento. Llama a [onExito] solo si se registró correctamente. */
    fun registrar(
        tipo: TipoMovimiento, concepto: String, montoTexto: String, fecha: String,
        comprobante: String?, onExito: () -> Unit
    ) {
        val monto = validar(concepto, montoTexto, fecha) ?: return
        viewModelScope.launch {
            repo.registrarMovimiento(tipo, concepto.trim(), monto, fecha, comprobante)
            if (tipo == TipoMovimiento.INGRESO) {
                notificador.pagoRegistrado(
                    Movimiento(tipo = tipo, concepto = concepto.trim(), monto = monto, fecha = fecha)
                )
            }
            onExito()
        }
    }

    /** Valida y guarda los cambios. Llama a [onExito] solo si se guardó correctamente. */
    fun editar(
        id: Int, tipo: TipoMovimiento, concepto: String, montoTexto: String, fecha: String,
        comprobante: String?, onExito: () -> Unit
    ) {
        val monto = validar(concepto, montoTexto, fecha) ?: return
        viewModelScope.launch {
            repo.editarMovimiento(id, tipo, concepto.trim(), monto, fecha, comprobante)
            onExito()
        }
    }

    /** Elimina el movimiento y también el archivo de su foto. */
    fun eliminar(movimiento: Movimiento) {
        viewModelScope.launch {
            repo.eliminarMovimiento(movimiento.id)
            almacen.borrar(movimiento.comprobante)
        }
    }

    fun limpiarError() {
        _error.value = null
    }
}
