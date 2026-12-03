package cl.duoc.zaror.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.zaror.data.Repositorio
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.model.Usuario
import cl.duoc.zaror.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Guarda quién tiene la sesión abierta y se encarga del login y del registro de vecinos. */
class SesionViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repositorio.crear(app)

    private val _usuarioId = MutableStateFlow(0)
    val usuarioId: StateFlow<Int> = _usuarioId.asStateFlow()

    private val _rol = MutableStateFlow<Rol?>(null)
    val rol: StateFlow<Rol?> = _rol.asStateFlow()

    private val _nombre = MutableStateFlow("")
    val nombre: StateFlow<String> = _nombre.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private fun abrirSesion(usuario: Usuario) {
        _error.value = null
        _usuarioId.value = usuario.id
        _nombre.value = usuario.nombre
        _rol.value = usuario.rol
    }

    /** Valida las credenciales. Llama a [onExito] solo si son correctas. */
    fun ingresar(usuario: String, clave: String, onExito: () -> Unit) {
        if (usuario.isBlank() || clave.isBlank()) {
            _error.value = "Ingresa usuario y contraseña"
            return
        }
        viewModelScope.launch {
            val encontrado = repo.autenticar(usuario, clave)
            if (encontrado == null) {
                _error.value = "Usuario o contraseña incorrectos"
            } else {
                abrirSesion(encontrado)
                onExito()
            }
        }
    }

    /** Crea una cuenta de vecino/a y abre la sesión. Llama a [onExito] solo si se creó. */
    fun registrar(nombre: String, usuario: String, clave: String, repetirClave: String, onExito: () -> Unit) {
        val mensaje = Validaciones.nombre(nombre)
            ?: Validaciones.nombreUsuario(usuario)
            ?: Validaciones.clave(clave)
            ?: if (clave != repetirClave) "Las contraseñas no coinciden" else null
        if (mensaje != null) {
            _error.value = mensaje
            return
        }
        viewModelScope.launch {
            val errorRepo = repo.crearUsuario(nombre, usuario, clave, Rol.VECINO)
            if (errorRepo != null) {
                _error.value = errorRepo
                return@launch
            }
            val creado = repo.autenticar(usuario, clave)
            if (creado != null) {
                abrirSesion(creado)
                onExito()
            }
        }
    }

    fun salir() {
        _usuarioId.value = 0
        _rol.value = null
        _nombre.value = ""
        _error.value = null
    }

    fun limpiarError() {
        _error.value = null
    }
}
