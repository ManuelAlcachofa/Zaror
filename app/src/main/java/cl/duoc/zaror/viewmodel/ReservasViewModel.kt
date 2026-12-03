package cl.duoc.zaror.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.zaror.data.Repositorio
import cl.duoc.zaror.model.EstadoReserva
import cl.duoc.zaror.util.Notificador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReservasViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repositorio.crear(app)
    private val notificador = Notificador(app)

    val reservas = repo.reservas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** Los selectores de fecha y hora garantizan el formato; aquí se exige que estén elegidos. */
    private fun validar(fecha: String, inicio: String, fin: String, motivo: String): String? = when {
        fecha.isBlank() -> "Selecciona la fecha"
        inicio.isBlank() || fin.isBlank() -> "Selecciona la hora de inicio y la de término"
        motivo.isBlank() -> "Indica el motivo del arriendo"
        else -> null
    }

    /** Valida y guarda la solicitud. Llama a [onExito] solo si se registró correctamente. */
    fun solicitar(
        usuarioId: Int, vecino: String, fecha: String, inicio: String, fin: String, motivo: String,
        onExito: () -> Unit
    ) {
        val mensaje = validar(fecha, inicio, fin, motivo)
        if (mensaje != null) {
            _error.value = mensaje
            return
        }
        viewModelScope.launch {
            val errorRepo = repo.solicitarReserva(usuarioId, vecino, fecha, inicio, fin, motivo.trim())
            _error.value = errorRepo
            if (errorRepo == null) onExito()
        }
    }

    /** Valida y guarda los cambios. Llama a [onExito] solo si se guardó correctamente. */
    fun editar(
        id: Int, fecha: String, inicio: String, fin: String, motivo: String,
        onExito: () -> Unit
    ) {
        val mensaje = validar(fecha, inicio, fin, motivo)
        if (mensaje != null) {
            _error.value = mensaje
            return
        }
        viewModelScope.launch {
            val errorRepo = repo.editarReserva(id, fecha, inicio, fin, motivo.trim())
            _error.value = errorRepo
            if (errorRepo == null) {
                notificador.cancelarRecordatorio(id) // al editar vuelve a Pendiente
                onExito()
            }
        }
    }

    fun eliminar(id: Int) {
        viewModelScope.launch {
            repo.eliminarReserva(id)
            notificador.cancelarRecordatorio(id)
            _error.value = null
        }
    }

    fun confirmar(id: Int) {
        viewModelScope.launch {
            val errorRepo = repo.cambiarEstado(id, EstadoReserva.CONFIRMADA)
            _error.value = errorRepo
            if (errorRepo == null) reservas.value.firstOrNull { it.id == id }?.let { notificador.reservaConfirmada(it) }
        }
    }

    fun rechazar(id: Int) {
        viewModelScope.launch {
            val errorRepo = repo.cambiarEstado(id, EstadoReserva.RECHAZADA)
            _error.value = errorRepo
            if (errorRepo == null) reservas.value.firstOrNull { it.id == id }?.let { notificador.reservaRechazada(it) }
        }
    }

    fun limpiarError() {
        _error.value = null
    }
}
