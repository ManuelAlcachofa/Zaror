package cl.duoc.zaror.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.zaror.data.Repositorio
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Administración de usuarios (solo para la directiva). */
class UsuariosViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repositorio.crear(app)

    val usuarios = repo.usuarios
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun crear(nombre: String, nombreUsuario: String, clave: String, rol: Rol, onExito: () -> Unit) {
        val mensaje = Validaciones.nombre(nombre)
            ?: Validaciones.nombreUsuario(nombreUsuario)
            ?: Validaciones.clave(clave)
        if (mensaje != null) {
            _error.value = mensaje
            return
        }
        viewModelScope.launch {
            val errorRepo = repo.crearUsuario(nombre, nombreUsuario, clave, rol)
            _error.value = errorRepo
            if (errorRepo == null) onExito()
        }
    }

    /** Si [nuevaClave] está vacía se conserva la contraseña actual. */
    fun editar(id: Int, nombre: String, rol: Rol, nuevaClave: String, onExito: () -> Unit) {
        val mensaje = Validaciones.nombre(nombre)
            ?: if (nuevaClave.isNotEmpty()) Validaciones.clave(nuevaClave) else null
        if (mensaje != null) {
            _error.value = mensaje
            return
        }
        viewModelScope.launch {
            val errorRepo = repo.editarUsuario(id, nombre, rol, nuevaClave)
            _error.value = errorRepo
            if (errorRepo == null) onExito()
        }
    }

    fun eliminar(id: Int) {
        viewModelScope.launch { _error.value = repo.eliminarUsuario(id) }
    }

    fun limpiarError() {
        _error.value = null
    }
}
